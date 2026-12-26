package com.example.feature.cart.domain.repository

import com.example.feature.cart.domain.model.CartItem
import com.example.feature.cart.domain.model.CheckoutInfo
import com.example.feature.cart.domain.model.Order
import com.example.feature.cart.domain.model.PointsInfo
import com.example.feature.cart.domain.model.PromoQuote
import com.example.feature.giftbox.GiftLine

interface OrderRepository {
    /**
     * Places an order. When the user is authenticated the local cart is pushed to
     * the server cart and a regular order is created; otherwise a guest order with
     * inline items is submitted.
     */
    suspend fun placeOrder(info: CheckoutInfo, items: List<CartItem>, gifts: List<GiftLine> = emptyList()): Result<Order>

    /** Checks a promo code against the cart and keeps it for the next order. Signed-in users only. */
    suspend fun applyPromo(code: String, items: List<CartItem>, gifts: List<GiftLine> = emptyList()): Result<PromoQuote>

    /** The code still on the server cart (applied here earlier or on the website); null if none. */
    suspend fun getAppliedPromo(): Result<String?>

    /** Takes the promo code off the server cart. */
    suspend fun removePromo(): Result<Unit>

    /** The signed-in customer's loyalty points; null for guests. */
    suspend fun getPoints(): Result<PointsInfo?>

    /** The authenticated user's order history (empty for guests). */
    suspend fun getOrders(): Result<List<Order>>
}
