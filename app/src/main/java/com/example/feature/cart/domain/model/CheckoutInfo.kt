package com.example.feature.cart.domain.model

data class CheckoutInfo(
    val name: String,
    val mobile: String,
    val address: String,
    val notes: String? = null,
    val paymentType: String = "CASH_ON_DELIVERY"
)
