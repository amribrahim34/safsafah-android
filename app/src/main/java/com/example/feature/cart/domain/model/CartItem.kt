package com.example.feature.cart.domain.model

import com.example.core.AnalyticsTracker
import kotlinx.serialization.Serializable

@Serializable
data class CartItem(
    val id: Int = 0,
    val productId: String,
    val productNameAr: String,
    val productNameEn: String,
    val price: Double,
    val qty: Int,
    val imageUrl: String,
    val brandAr: String,
    val brandEn: String,
    val sku: String = ""
) {
    fun toAnalyticsItem(quantity: Int = qty) = AnalyticsTracker.Item(
        AnalyticsTracker.itemId(productId, sku),
        productNameEn.ifBlank { productNameAr },
        brandEn.ifBlank { brandAr },
        price,
        quantity
    )

    fun productName(isArabic: Boolean): String = if (isArabic) productNameAr else productNameEn
    fun brand(isArabic: Boolean): String = if (isArabic) brandAr else brandEn
    fun totalCost(): Double = price * qty
}
