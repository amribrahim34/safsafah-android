package com.example.core

import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

/** Prices the way the website writes them: whole pounds, Arabic digits in Arabic. */
fun formatPrice(amount: Double): String {
    val locale = if (AppLanguage.isArabic) Locale("ar", "EG") else Locale("en", "EG")
    return NumberFormat.getCurrencyInstance(locale).apply {
        currency = Currency.getInstance("EGP")
        minimumFractionDigits = 0
        maximumFractionDigits = 0
    }.format(amount)
}
