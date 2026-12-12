package com.example.feature.cart.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.SafsafahApplication
import com.example.core.Analytics
import com.example.core.AppLanguage
import com.example.feature.cart.domain.model.Order
import com.example.feature.cart.domain.model.PointsInfo
import com.example.feature.cart.domain.model.PromoQuote
import com.example.feature.giftwheel.WonCodeStore
import com.example.core.network.toUserMessage
import com.example.core.session.SessionManager
import com.example.feature.cart.domain.model.CartItem
import com.example.feature.cart.domain.model.CheckoutInfo
import com.example.feature.cart.domain.usecase.GetCartUseCase
import com.example.feature.cart.domain.usecase.AddToCartUseCase
import com.example.feature.cart.domain.usecase.UpdateCartQtyUseCase
import com.example.feature.cart.domain.usecase.RemoveFromCartUseCase
import com.example.feature.cart.domain.usecase.ClearCartUseCase
import com.example.feature.cart.domain.usecase.PlaceOrderUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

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
    /** The customer's loyalty points (signed-in only). */
    val points: PointsInfo? = null,
    val usePoints: Boolean = false
)

class CartViewModel(
    private val getCartUseCase: GetCartUseCase,
    private val addToCartUseCase: AddToCartUseCase,
    private val updateCartQtyUseCase: UpdateCartQtyUseCase,
    private val removeFromCartUseCase: RemoveFromCartUseCase,
    private val clearCartUseCase: ClearCartUseCase,
    private val placeOrderUseCase: PlaceOrderUseCase,
    private val sessionManager: SessionManager,
    private val wonCodeStore: WonCodeStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(CartUiState())
    val uiState: StateFlow<CartUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            getCartUseCase().collectLatest { items ->
                val subtotal = items.sumOf { it.totalCost() }
                // Same rule as the server: over 2000 EGP ships free, else 50 EGP
                val isFree = subtotal > 2000.0
                val deliveryFee = if (isFree || subtotal == 0.0) 0.0 else 50.0
                val total = subtotal + deliveryFee

                _uiState.value = _uiState.value.copy(
                    cartItems = items,
                    subtotal = subtotal,
                    deliveryFee = deliveryFee,
                    total = total,
                    isFreeDelivery = isFree,
                    // A quote is only valid for the cart it was computed on.
                    promo = null,
                    promoError = null
                )
            }
        }
    }

    fun addToCart(productId: String, nameAr: String, nameEn: String, price: Double, imageUrl: String, brandAr: String, brandEn: String, qty: Int = 1) {
        viewModelScope.launch {
            addToCartUseCase(
                CartItem(
                    productId = productId,
                    productNameAr = nameAr,
                    productNameEn = nameEn,
                    price = price,
                    qty = qty,
                    imageUrl = imageUrl,
                    brandAr = brandAr,
                    brandEn = brandEn
                )
            )
        }
    }

    fun incrementQty(productId: String, currentQty: Int) {
        viewModelScope.launch {
            updateCartQtyUseCase(productId, currentQty + 1)
        }
    }

    fun decrementQty(productId: String, currentQty: Int) {
        viewModelScope.launch {
            updateCartQtyUseCase(productId, currentQty - 1)
        }
    }

    fun removeFromCart(productId: String) {
        viewModelScope.launch {
            removeFromCartUseCase(productId)
        }
    }

    /** The last gift wheel code won on this device, to prefill the promo field. */
    fun savedCode(): String = wonCodeStore.code.orEmpty()

    private fun analyticsItems() = _uiState.value.cartItems.map {
        Analytics.Item(it.productId, it.productNameEn, it.brandEn, it.price, it.qty)
    }

    fun beginCheckout() {
        resetCheckout()
        loadPoints()
        Analytics.beginCheckout(analyticsItems())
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

    fun applyPromo(code: String) {
        val items = _uiState.value.cartItems
        if (items.isEmpty() || code.isBlank() || _uiState.value.isApplyingPromo) return
        _uiState.value = _uiState.value.copy(isApplyingPromo = true, promoError = null)
        viewModelScope.launch {
            placeOrderUseCase.applyPromo(code, items)
                .onSuccess { quote ->
                    _uiState.value = _uiState.value.copy(isApplyingPromo = false, promo = quote)
                }
                .onFailure { err ->
                    _uiState.value = _uiState.value.copy(
                        isApplyingPromo = false,
                        promo = null,
                        promoError = err.toUserMessage(
                            AppLanguage.text("الكود غير صالح أو منتهي.", "This code is invalid or expired.")
                        )
                    )
                }
        }
    }

    fun checkout(name: String, address: String, phone: String, notes: String? = null) {
        val items = _uiState.value.cartItems
        if (items.isEmpty() || _uiState.value.isPlacingOrder) return

        val analyticsItems = analyticsItems()
        Analytics.addPaymentInfo("cod", analyticsItems)
        _uiState.value = _uiState.value.copy(isPlacingOrder = true, checkoutError = null)
        viewModelScope.launch {
            val usePoints = _uiState.value.usePoints && sessionManager.isLoggedIn
            placeOrderUseCase(
                CheckoutInfo(name = name, mobile = phone, address = address, notes = notes, usePoints = usePoints),
                items
            ).onSuccess { order ->
                Analytics.purchase(order.id, order.total, order.shipping, analyticsItems)
                if (_uiState.value.promo?.code.equals(wonCodeStore.code, ignoreCase = true)) wonCodeStore.code = null
                clearCartUseCase()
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
                    wonCodeStore = application.container.wonCodeStore
                )
            }
        }
    }
}
