package com.example.feature.cart.data.repository

import com.example.feature.cart.data.local.CartDao
import com.example.feature.cart.data.local.CartItemEntity
import com.example.feature.cart.domain.model.CartItem
import com.example.feature.cart.domain.repository.CartRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class CartRepositoryImpl(private val cartDao: CartDao) : CartRepository {

    override fun getCartItems(): Flow<List<CartItem>> {
        return cartDao.getCartItems().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun addToCart(item: CartItem) {
        val currentItems = cartDao.getCartItems().first()
        val existing = currentItems.firstOrNull { it.productId == item.productId }
        if (existing != null) {
            // Update quantity
            cartDao.updateCartItem(existing.copy(qty = existing.qty + item.qty))
        } else {
            // Insert new item
            cartDao.insertCartItem(CartItemEntity.fromDomain(item))
        }
    }

    override suspend fun updateCartQty(productId: String, qty: Int) {
        val currentItems = cartDao.getCartItems().first()
        val existing = currentItems.firstOrNull { it.productId == productId }
        if (existing != null) {
            if (qty <= 0) {
                cartDao.deleteCartItem(productId)
            } else {
                cartDao.updateCartItem(existing.copy(qty = qty))
            }
        }
    }

    override suspend fun removeFromCart(productId: String) {
        cartDao.deleteCartItem(productId)
    }

    override suspend fun clearCart() {
        cartDao.clearCart()
    }
}
