package com.example.feature.cart.domain.model

import kotlin.math.floor
import kotlin.math.min

/** The signed-in customer's loyalty points, from GET /api/app/points. */
data class PointsInfo(
    val balance: Int,
    /** What the balance is worth in EGP at checkout. */
    val balanceValue: Double,
    /** EGP one point is worth; 0 means points cannot be spent right now. */
    val pointValue: Double,
    /** Points earned per EGP paid for products, once an order is delivered. */
    val pointsPerEgp: Double,
    val minPointsToRedeem: Int
) {
    /**
     * Points that can go towards [eligibleAmount] EGP of products (after any promo code).
     * Same rule as the server, which checks it again when the order is placed.
     */
    fun redeemableFor(eligibleAmount: Double): Int {
        if (pointValue <= 0.0 || eligibleAmount <= 0.0) return 0
        val byAmount = floor(Math.round(eligibleAmount / pointValue * 1_000_000.0) / 1_000_000.0).toInt()
        val max = min(balance, byAmount)
        return if (max < minPointsToRedeem) 0 else max
    }

    fun discountFor(points: Int): Double = Math.round(points * pointValue * 100.0) / 100.0
}
