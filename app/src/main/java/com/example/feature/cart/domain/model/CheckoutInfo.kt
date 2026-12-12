package com.example.feature.cart.domain.model

data class CheckoutInfo(
    val name: String,
    val mobile: String,
    val address: String,
    val notes: String? = null,
    val paymentType: String = "CASH_ON_DELIVERY",
    /** Spend the customer's loyalty points on this order (signed-in only). */
    val usePoints: Boolean = false
)
