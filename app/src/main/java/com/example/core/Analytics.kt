package com.example.core

import android.content.Context
import android.os.Bundle
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics

/**
 * The one place the app reports shopper actions, using the same GA4 event names as the website's
 * dataLayer (lib/analytics.ts). Events reach Firebase Analytics (and from there Google Tag Manager)
 * only when app/google-services.json is present; without it they are just logged.
 */
object Analytics {
    private const val TAG = "Analytics"
    private var firebase: FirebaseAnalytics? = null

    data class Item(val id: String, val name: String, val brand: String, val price: Double, val quantity: Int = 1)

    fun init(context: Context) {
        firebase = if (FirebaseApp.getApps(context).isEmpty()) null else FirebaseAnalytics.getInstance(context)
    }

    fun viewItem(item: Item) = ecommerce("view_item", listOf(item))
    fun addToCart(item: Item) = ecommerce("add_to_cart", listOf(item))
    fun addToWishlist(item: Item) = ecommerce("add_to_wishlist", listOf(item))
    fun beginCheckout(items: List<Item>) = ecommerce("begin_checkout", items)
    fun addPaymentInfo(paymentType: String, items: List<Item>) =
        ecommerce("add_payment_info", items) { putString("payment_type", paymentType) }

    fun purchase(orderId: Int, value: Double, shipping: Double, items: List<Item>) =
        ecommerce("purchase", items, value) {
            putString("transaction_id", orderId.toString())
            putDouble("shipping", shipping)
        }

    fun signUp(method: String) = log("sign_up", Bundle().apply { putString("method", method) })
    fun login(method: String) = log("login", Bundle().apply { putString("method", method) })

    fun search(term: String) {
        if (term.isBlank()) return
        log("search", Bundle().apply { putString("search_term", term.trim()) })
    }

    fun screen(name: String) = log("screen_view", Bundle().apply { putString("screen_name", name) })

    private fun ecommerce(
        event: String,
        items: List<Item>,
        value: Double = items.sumOf { it.price * it.quantity },
        extra: Bundle.() -> Unit = {}
    ) {
        if (items.isEmpty()) return
        val bundle = Bundle().apply {
            putString("currency", "EGP")
            putDouble("value", value)
            putParcelableArray("items", items.map { item ->
                Bundle().apply {
                    putString("item_id", item.id)
                    putString("item_name", item.name)
                    putString("item_brand", item.brand)
                    putDouble("price", item.price)
                    putLong("quantity", item.quantity.toLong())
                }
            }.toTypedArray())
            extra()
        }
        log(event, bundle)
    }

    private fun log(event: String, params: Bundle) {
        Log.d(TAG, event)
        firebase?.logEvent(event, params)
    }
}
