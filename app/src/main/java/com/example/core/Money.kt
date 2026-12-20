package com.example.core

import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

/** Prices the way the website writes them: whole pounds. Digits are always 0-9, in Arabic too. */
fun formatPrice(amount: Double): String {
    // "-u-nu-latn" keeps the Arabic wording and symbol but writes the digits 0-9.
    val locale = Locale.forLanguageTag(if (AppLanguage.isArabic) "ar-EG-u-nu-latn" else "en-EG-u-nu-latn")
    return NumberFormat.getCurrencyInstance(locale).apply {
        currency = Currency.getInstance("EGP")
        minimumFractionDigits = 0
        maximumFractionDigits = 0
    }.format(amount)
}
