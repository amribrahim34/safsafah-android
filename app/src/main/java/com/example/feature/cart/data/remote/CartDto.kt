package com.example.feature.cart.data.remote

import com.squareup.moshi.JsonClass

/**
 * Minimal projection of the server `CartResource`. We only consume the summary
 * fields; unknown keys are ignored by Moshi.
 */
@JsonClass(generateAdapter = true)
data class CartDto(
    val cartId: Int = 0,
    val items: List<CartLineDto> = emptyList(),
    val totalItems: Int = 0,
    val subtotal: Double = 0.0,
    val promoCode: String? = null,
    val discountAmount: Double = 0.0,
    val finalPrice: Double = 0.0
)

@JsonClass(generateAdapter = true)
data class CartLineDto(val id: Int = 0, val productId: Int = 0, val quantity: Int = 0)
