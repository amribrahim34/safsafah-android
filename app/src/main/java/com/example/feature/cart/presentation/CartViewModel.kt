package com.example.feature.cart.presentation

import com.example.core.Tracing
import com.example.core.Telemetry
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.SafsafahApplication
import com.example.core.AnalyticsTracker
import com.example.core.AppLanguage
import com.example.feature.cart.domain.model.Order
import com.example.feature.cart.domain.model.PointsInfo
import com.example.feature.cart.domain.model.PromoQuote
import com.example.feature.giftwheel.WonCodeStore
import com.example.feature.giftbox.BoxCard
import com.example.feature.giftbox.GiftBox
import com.example.feature.giftbox.GiftCartStore
import com.example.feature.giftbox.GiftLine
import kotlinx.coroutines.flow.combine
import com.example.core.network.toUserMessage
import com.example.core.session.SessionManager
import com.example.feature.cart.domain.model.CartItem
import com.example.feature.product.domain.model.Product
import com.example.feature.cart.domain.model.CheckoutInfo
import com.example.feature.cart.domain.usecase.GetCartUseCase
import com.example.feature.cart.domain.usecase.AddToCartUseCase
import com.example.feature.cart.domain.usecase.UpdateCartQtyUseCase
import com.example.feature.cart.domain.usecase.RemoveFromCartUseCase
import com.example.feature.cart.domain.usecase.ClearCartUseCase
import com.example.feature.cart.domain.usecase.PlaceOrderUseCase
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import retrofit2.HttpException

data class CartUiState(
    val cartItems: List<CartItem> = emptyList(),
    val subtotal: Double = 0.0,
    val deliveryFee: Double = 50.0,
    val total: Double = 0.0,
    val isFreeDelivery: Boolean = false,
    val isPlacingOrder: Boolean = false,
    val checkoutSuccess: Boolean = false,
    val checkoutError: String? = null,
    val promo: PromoQuote? = null,
    val isApplyingPromo: Boolean = false,
    val promoError: String? = null,
    val placedOrder: Order? = null,
    /** productId -> quantity in the cart, so product cards/buttons can show their cart state. */
    val quantities: Map<String, Int> = emptyMap(),
    /** Products whose add-to-cart request is still running (buttons show a spinner). */
    val addingIds: Set<String> = emptySet(),
    /** A guest tried a promo code: it is saved and applied automatically after sign-in. */
    val promoNeedsLogin: Boolean = false,
    /** The customer's loyalty points (signed-in only). */
    val points: PointsInfo? = null,
    val usePoints: Boolean = false,
    /** Gift boxes in the cart; [subtotal] includes their products, [packaging] their wrapping. */
    val gifts: List<GiftLine> = emptyList(),
    val packaging: Double = 0.0
) {
    val isEmpty: Boolean get() = cartItems.isEmpty() && gifts.isEmpty()
    val hasUnavailableGift: Boolean get() = gifts.any { !it.box.available }
    /** The order goes to the person being given the gift, so it is paid by transfer in advance. */
    val shipsToRecipient: Boolean get() = gifts.firstOrNull()?.card?.shipsToRecipient == true
}

/** One-off results of cart actions, shown as a toast by the screen. */
sealed interface CartEvent {
    data class Added(val nameAr: String, val nameEn: String) : CartEvent
    data object AddFailed : CartEvent

    /** A whole routine went into the cart: [added] new products, [alreadyThere] it already had, [soldOut] left out. */
    data class RoutineAdded(val added: Int, val alreadyThere: Int, val soldOut: Int) : CartEvent
}

class CartViewModel(
    private val getCartUseCase: GetCartUseCase,
    private val addToCartUseCase: AddToCartUseCase,
    private val updateCartQtyUseCase: UpdateCartQtyUseCase,
    private val removeFromCartUseCase: RemoveFromCartUseCase,
    private val clearCartUseCase: ClearCartUseCase,
    private val placeOrderUseCase: PlaceOrderUseCase,
    private val sessionManager: SessionManager,
    private val wonCodeStore: WonCodeStore,
    private val giftStore: GiftCartStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(CartUiState())
    val uiState: StateFlow<CartUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<CartEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<CartEvent> = _events.asSharedFlow()

    /** Set when a guest entered a promo code, so it is applied once they sign in. */
    private var applyAfterLogin = false

    init {
        viewModelScope.launch {
            sessionManager.authState.collect { auth ->
                if (auth.isLoggedIn && applyAfterLogin) {
                    applyAfterLogin = false
                    wonCodeStore.code?.let(::applyPromo)
                } else if (!auth.isLoggedIn) {
                    _uiState.update { it.copy(promo = null) }
                }
            }
        }
        viewModelScope.launch {
            getCartUseCase().combine(giftStore.lines) { items, gifts -> items to gifts }.collectLatest { (items, gifts) ->
                val sellable = gifts.filter { it.box.available }
                val subtotal = items.sumOf { it.totalCost() } + sellable.sumOf { it.box.productsTotal }
                val packaging = sellable.sumOf { it.box.packagingPrice }
                // Same rule as the server: over 2000 EGP ships free, else 50 EGP
                val isFree = subtotal > 2000.0
                val deliveryFee = if (isFree || subtotal == 0.0) 0.0 else 50.0
                val total = subtotal + packaging + deliveryFee

                _uiState.update { state -> state.copy(
                    cartItems = items,
                    gifts = gifts,
                    packaging = packaging,
                    quantities = items.associate { item -> item.productId to item.qty },
                    subtotal = subtotal,
                    deliveryFee = deliveryFee,
                    total = total,
                    isFreeDelivery = isFree,
                    // A quote is only valid for the cart it was computed on.
                    promo = null,
                    promoError = null
                ) }
            }
        }
    }

    fun addToCart(productId: String, nameAr: String, nameEn: String, price: Double, imageUrl: String, brandAr: String, brandEn: String, qty: Int = 1, sku: String = "") {
        // Ignore double taps while the same product is still being added.
        if (productId in _uiState.value.addingIds) return
        _uiState.update { it.copy(addingIds = it.addingIds + productId) }
        viewModelScope.launch {
            val item = CartItem(
                productId = productId,
                productNameAr = nameAr,
                productNameEn = nameEn,
                price = price,
                qty = qty,
                imageUrl = imageUrl,
                brandAr = brandAr,
                brandEn = brandEn,
                sku = sku
            )
            val result = runCatching { addToCartUseCase(item) }
            if (result.isSuccess) {
                AnalyticsTracker.addToCart(listOf(item.toAnalyticsItem()))
                // Keep the spinner until the cart flow reflects the new item, so the button goes
                // straight from "adding" to "in cart" without flashing the old state.
                withTimeoutOrNull(2_000) { _uiState.first { productId in it.quantities } }
            }
            _uiState.update { it.copy(addingIds = it.addingIds - productId) }
            result.exceptionOrNull()?.let {
                if (it is kotlin.coroutines.cancellation.CancellationException) throw it
                Telemetry.captureError(it, "cart_add")
            }
            _events.tryEmit(if (result.isSuccess) CartEvent.Added(nameAr, nameEn) else CartEvent.AddFailed)
        }
    }

    /**
     * Puts every product of a routine in the cart once. Products already in the cart keep their
     * quantity, and [soldOut] (counted by the caller) only shapes the message.
     */
    fun addProducts(products: List<Product>, soldOut: Int = 0) {
        val inCart = _uiState.value.quantities.keys
        val (already, fresh) = products.partition { it.id in inCart }
        viewModelScope.launch {
            val added = mutableListOf<Product>()
            val failed = fresh.count { product ->
                runCatching {
                    addToCartUseCase(
                        CartItem(
                            productId = product.id,
                            productNameAr = product.nameAr,
                            productNameEn = product.nameEn,
                            price = product.price,
                            qty = 1,
                            imageUrl = product.imageUrl,
                            brandAr = product.brandAr,
                            brandEn = product.brandEn,
                            sku = product.sku
                        )
                    )
                }.onSuccess { added += product }.onFailure {
                    if (it is kotlin.coroutines.cancellation.CancellationException) throw it
                    Telemetry.captureError(it, "cart_add_routine")
                }.isFailure
            }
            AnalyticsTracker.addToCart(added.map { it.toAnalyticsItem() })
            _events.tryEmit(
                if (failed > 0 && failed == fresh.size) CartEvent.AddFailed
                else CartEvent.RoutineAdded(added = fresh.size - failed, alreadyThere = already.size, soldOut = soldOut)
            )
        }
    }

    /** Sets a product's cart quantity directly (0 removes it); used by the card steppers. */
    fun setQty(productId: String, qty: Int) {
        val item = cartItem(productId) ?: return
        viewModelScope.launch {
            if (qty <= 0) removeFromCartUseCase(productId) else updateCartQtyUseCase(productId, qty)
            reportQtyChange(item, qty.coerceAtLeast(0) - item.qty)
        }
    }

    fun incrementQty(productId: String, currentQty: Int) = setQty(productId, currentQty + 1)

    fun decrementQty(productId: String, currentQty: Int) = setQty(productId, currentQty - 1)

    fun removeFromCart(productId: String) = setQty(productId, 0)

    private fun cartItem(productId: String) = _uiState.value.cartItems.firstOrNull { it.productId == productId }

    private fun reportQtyChange(item: CartItem, change: Int) {
        if (change > 0) AnalyticsTracker.addToCart(listOf(item.toAnalyticsItem(change)))
        if (change < 0) AnalyticsTracker.removeFromCart(listOf(item.toAnalyticsItem(-change)))
    }

    /** The cart was opened. */
    fun viewCart() {
        refreshGifts()
        AnalyticsTracker.viewCart(analyticsItems())
    }

    fun addGift(box: GiftBox, card: BoxCard) {
        giftStore.add(box, card)
        AnalyticsTracker.addToCart(box.analyticsItems())
    }

    fun updateGift(key: String, card: BoxCard) = giftStore.update(key, card)

    fun removeGift(key: String) {
        _uiState.value.gifts.firstOrNull { it.key == key }?.let { AnalyticsTracker.removeFromCart(it.box.analyticsItems()) }
        giftStore.remove(key)
    }

    private fun refreshGifts() {
        viewModelScope.launch { giftStore.refresh() }
    }

    /** The last gift wheel code won on this device, to prefill the promo field. */
    fun savedCode(): String = wonCodeStore.code.orEmpty()

    private fun analyticsItems() = _uiState.value.cartItems.map { it.toAnalyticsItem() } +
        _uiState.value.gifts.flatMap { it.box.analyticsItems() }

    fun beginCheckout() {
        resetCheckout()
        refreshGifts()
        loadPoints()
        restorePromo()
        viewModelScope.launch {
            // "Order now" opens checkout while the product is still being added.
            withTimeoutOrNull(2_000) { _uiState.first { it.addingIds.isEmpty() && !it.isEmpty } }
            AnalyticsTracker.beginCheckout(analyticsItems())
        }
    }

    /** Reloads the points balance from the server (no-op for guests). */
    fun loadPoints() {
        if (!sessionManager.isLoggedIn) {
            _uiState.value = _uiState.value.copy(points = null, usePoints = false)
            return
        }
        viewModelScope.launch {
            placeOrderUseCase.points().onSuccess { info ->
                _uiState.value = _uiState.value.copy(points = info)
            }
        }
    }

    fun setUsePoints(use: Boolean) {
        _uiState.value = _uiState.value.copy(usePoints = use)
    }

    fun applyPromo(rawCode: String) {
        val code = rawCode.trim().uppercase()
        val items = _uiState.value.cartItems
        if (_uiState.value.isEmpty || code.isBlank() || _uiState.value.isApplyingPromo) return
        if (!sessionManager.isLoggedIn) {
            // Same as the website: promo codes need an account (POST cart/promo-code is
            // authenticated). Keep the code and apply it as soon as the shopper signs in.
            wonCodeStore.code = code
            applyAfterLogin = true
            _uiState.update { it.copy(promoNeedsLogin = true, promoError = null) }
            return
        }
        _uiState.value = _uiState.value.copy(isApplyingPromo = true, promoError = null, promoNeedsLogin = false)
        viewModelScope.launch { quotePromo(code, items) }
    }

    private suspend fun quotePromo(code: String, items: List<CartItem>, dropIfRejected: Boolean = false) {
        placeOrderUseCase.applyPromo(code, items, _uiState.value.gifts)
            .onSuccess { quote ->
                _uiState.update { it.copy(isApplyingPromo = false, promo = quote) }
            }
            .onFailure { err ->
                // A dead code left on the server cart would make the order itself fail.
                if (dropIfRejected && err is HttpException && err.code() == 422) placeOrderUseCase.removePromo()
                // A rejected new code leaves the earlier one on the server, so it stays shown.
                _uiState.update {
                    it.copy(
                        isApplyingPromo = false,
                        promoError = err.toUserMessage(
                            AppLanguage.text("الكود غير صالح أو منتهي.", "This code is invalid or expired.")
                        )
                    )
                }
            }
    }

    /** Shows a code already on the server cart, so it is not applied unseen and can be removed. */
    private fun restorePromo() {
        val state = _uiState.value
        if (!sessionManager.isLoggedIn || state.promo != null || state.isApplyingPromo || state.isEmpty) return
        _uiState.update { it.copy(isApplyingPromo = true, promoError = null) }
        viewModelScope.launch {
            val code = placeOrderUseCase.appliedPromo().getOrNull()
            if (code == null) _uiState.update { it.copy(isApplyingPromo = false) }
            else quotePromo(code, state.cartItems, dropIfRejected = true)
        }
    }

    fun removePromo() {
        if (_uiState.value.isApplyingPromo || _uiState.value.isPlacingOrder) return
        _uiState.update { it.copy(isApplyingPromo = true, promoError = null) }
        viewModelScope.launch {
            placeOrderUseCase.removePromo()
                .onSuccess { _uiState.update { it.copy(isApplyingPromo = false, promo = null) } }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isApplyingPromo = false,
                            promoError = err.toUserMessage(
                                AppLanguage.text("ما قدرناش نشيل الكود، حاولي تاني.", "Could not remove the code. Try again.")
                            )
                        )
                    }
                }
        }
    }

    fun checkout(name: String, address: String, phone: String, notes: String? = null) {
        val items = _uiState.value.cartItems
        // A running promo request is rebuilding the server cart; ordering now would double it.
        val gifts = _uiState.value.gifts
        if (_uiState.value.isEmpty || _uiState.value.isPlacingOrder || _uiState.value.isApplyingPromo) return
        if (_uiState.value.hasUnavailableGift) {
            _uiState.update {
                it.copy(
                    checkoutError = AppLanguage.text(
                        "فيه بوكس هدية في السلة خلص. شيليه عشان تكملي الطلب.",
                        "A gift box in your cart has sold out. Remove it to place your order."
                    )
                )
            }
            return
        }
        val paymentType = if (_uiState.value.shipsToRecipient) "ONLINE" else "CASH_ON_DELIVERY"

        val analyticsItems = analyticsItems()
        AnalyticsTracker.addShippingInfo(analyticsItems)
        AnalyticsTracker.addPaymentInfo(if (paymentType == "ONLINE") "transfer" else "cod", analyticsItems)
        _uiState.value = _uiState.value.copy(isPlacingOrder = true, checkoutError = null)
        viewModelScope.launch {
            val usePoints = _uiState.value.usePoints && sessionManager.isLoggedIn
            Tracing.trace(Tracing.CHECKOUT_SUBMIT, succeeded = { it.isSuccess }) {
                placeOrderUseCase(
                    CheckoutInfo(name = name, mobile = phone, address = address, notes = notes, paymentType = paymentType, usePoints = usePoints),
                    items,
                    gifts
                )
            }.onSuccess { order ->
                AnalyticsTracker.purchase(order.id, order.total, order.shipping, analyticsItems)
                if (_uiState.value.promo?.code.equals(wonCodeStore.code, ignoreCase = true)) wonCodeStore.code = null
                clearCartUseCase()
                giftStore.clear()
                _uiState.value = _uiState.value.copy(
                    isPlacingOrder = false, checkoutSuccess = true, placedOrder = order, usePoints = false
                )
                // The balance changes when points are spent.
                if (order.pointsRedeemed > 0) loadPoints()
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isPlacingOrder = false,
                    checkoutError = err.toUserMessage(
                        AppLanguage.text("تعذّر إرسال الطلب، حاولي مرة أخرى.", "Could not place your order. Please try again.")
                    )
                )
            }
        }
    }

    fun resetCheckout() {
        _uiState.value = _uiState.value.copy(checkoutSuccess = false, checkoutError = null, placedOrder = null)
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as SafsafahApplication
                CartViewModel(
                    getCartUseCase = application.container.getCartUseCase,
                    addToCartUseCase = application.container.addToCartUseCase,
                    updateCartQtyUseCase = application.container.updateCartQtyUseCase,
                    removeFromCartUseCase = application.container.removeFromCartUseCase,
                    clearCartUseCase = application.container.clearCartUseCase,
                    placeOrderUseCase = application.container.placeOrderUseCase,
                    sessionManager = application.container.sessionManager,
                    wonCodeStore = application.container.wonCodeStore,
                    giftStore = application.container.giftCartStore
                )
            }
        }
    }
}
