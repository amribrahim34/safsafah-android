package com.example.feature.cart.domain.usecase

import com.example.feature.cart.domain.model.CartItem
import com.example.feature.cart.domain.repository.CartRepository
import kotlinx.coroutines.flow.Flow

class GetCartUseCase(private val repository: CartRepository) {
    operator fun invoke(): Flow<List<CartItem>> = repository.getCartItems()
}

class AddToCartUseCase(private val repository: CartRepository) {
    suspend operator fun invoke(item: CartItem) = repository.addToCart(item)
}

class UpdateCartQtyUseCase(private val repository: CartRepository) {
    suspend operator fun invoke(productId: String, qty: Int) = repository.updateCartQty(productId, qty)
}

class RemoveFromCartUseCase(private val repository: CartRepository) {
    suspend operator fun invoke(productId: String) = repository.removeFromCart(productId)
}

class ClearCartUseCase(private val repository: CartRepository) {
    suspend operator fun invoke() = repository.clearCart()
}
