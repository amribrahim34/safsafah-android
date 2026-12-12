package com.example.feature.cart.domain.repository

import com.example.feature.cart.domain.model.CartItem
import com.example.feature.cart.domain.model.CheckoutInfo
import com.example.feature.cart.domain.model.Order

interface OrderRepository {
    /**
     * Places an order. When the user is authenticated the local cart is pushed to
     * the server cart and a regular order is created; otherwise a guest order with
     * inline items is submitted.
     */
    suspend fun placeOrder(info: CheckoutInfo, items: List<CartItem>): Result<Order>

    /** The authenticated user's order history (empty for guests). */
    suspend fun getOrders(): Result<List<Order>>
}
