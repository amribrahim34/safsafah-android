package com.example.feature.cart.domain.repository

import com.example.feature.cart.domain.model.CartItem
import kotlinx.coroutines.flow.Flow

interface CartRepository {
    fun getCartItems(): Flow<List<CartItem>>
    suspend fun addToCart(item: CartItem)
    suspend fun updateCartQty(productId: String, qty: Int)
    suspend fun removeFromCart(productId: String)
    suspend fun clearCart()
}
