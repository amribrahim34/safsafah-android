package com.example.feature.cart.domain.model

import kotlinx.serialization.Serializable

/** The server's totals for the cart with a promo code applied (subtotal is before product discounts). */
data class PromoQuote(val code: String, val subtotal: Double, val discount: Double)

@Serializable
data class Order(
    val id: Int,
    val total: Double,
    val subtotal: Double,
    val shipping: Double,
    val discount: Double,
    val pointsRedeemed: Int = 0,
    val pointsDiscount: Double = 0.0,
    val status: String,
    val createdAt: String,
    val lines: List<OrderLine> = emptyList()
)

@Serializable
data class OrderLine(
    val quantity: Int,
    val unitPrice: Double,
    val total: Double,
    val productNameAr: String,
    val productNameEn: String,
    val imageUrl: String
) {
    fun productName(isArabic: Boolean): String = if (isArabic) productNameAr else productNameEn
}
