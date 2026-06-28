package com.example.feature.cart.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.SafsafahApplication
import com.example.feature.cart.domain.model.CartItem
import com.example.feature.cart.domain.usecase.GetCartUseCase
import com.example.feature.cart.domain.usecase.AddToCartUseCase
import com.example.feature.cart.domain.usecase.UpdateCartQtyUseCase
import com.example.feature.cart.domain.usecase.RemoveFromCartUseCase
import com.example.feature.cart.domain.usecase.ClearCartUseCase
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
    val checkoutSuccess: Boolean = false
)

class CartViewModel(
    private val getCartUseCase: GetCartUseCase,
    private val addToCartUseCase: AddToCartUseCase,
    private val updateCartQtyUseCase: UpdateCartQtyUseCase,
    private val removeFromCartUseCase: RemoveFromCartUseCase,
    private val clearCartUseCase: ClearCartUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(CartUiState())
    val uiState: StateFlow<CartUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            getCartUseCase().collectLatest { items ->
                val subtotal = items.sumOf { it.totalCost() }
                // Cart subtotal >= 2000 EGP -> free delivery, else 50 EGP
                val isFree = subtotal >= 2000.0 && subtotal > 0
                val deliveryFee = if (isFree || subtotal == 0.0) 0.0 else 50.0
                val total = subtotal + deliveryFee

                _uiState.value = _uiState.value.copy(
                    cartItems = items,
                    subtotal = subtotal,
                    deliveryFee = deliveryFee,
                    total = total,
                    isFreeDelivery = isFree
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

    fun checkout() {
        viewModelScope.launch {
            // Cash on Delivery simulation
            clearCartUseCase()
            _uiState.value = _uiState.value.copy(checkoutSuccess = true)
        }
    }

    fun resetCheckout() {
        _uiState.value = _uiState.value.copy(checkoutSuccess = false)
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
                    clearCartUseCase = application.container.clearCartUseCase
                )
            }
        }
    }
}
