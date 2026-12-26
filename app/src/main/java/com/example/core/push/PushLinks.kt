package com.example.core.push

import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Where a tapped notification should take the shopper. */
sealed class PushDestination {
    data class Product(val selector: String) : PushDestination()
    data object Products : PushDestination()
    data object Routines : PushDestination()
    data class Routine(val slug: String) : PushDestination()
    data object GiftBoxes : PushDestination()
    data class GiftBox(val slug: String) : PushDestination()
    data object Cart : PushDestination()
    data object Quiz : PushDestination()
    data object Account : PushDestination()
    data object Favorites : PushDestination()
    data object Home : PushDestination()
    data class External(val url: String) : PushDestination()
}

/** Hands the link from a tapped notification (MainActivity) to the UI (MainScreen). */
object PushLinks {
    private val _pending = MutableStateFlow<PushDestination?>(null)
    val pending: StateFlow<PushDestination?> = _pending.asStateFlow()

    fun offer(link: String?) {
        parse(link)?.let { _pending.value = it }
    }

    fun consume() {
        _pending.value = null
    }

    private val SITE_HOSTS = setOf("safsafah.com", "www.safsafah.com")
    private val LOCALES = setOf("ar", "en")

    /**
     * Accepts the paths the admin can type ("/products/slug", "/cart") and the same pages as full
     * website links (https://safsafah.com/ar/products/slug). Any other https link opens in the browser.
     */
    fun parse(link: String?): PushDestination? {
        val raw = link?.trim().orEmpty()
        if (raw.isEmpty()) return null
        val path = when {
            raw.startsWith("/") -> raw
            raw.startsWith("https://") -> {
                val uri = Uri.parse(raw)
                if (uri.host?.lowercase() !in SITE_HOSTS) return PushDestination.External(raw)
                uri.path ?: "/"
            }
            else -> return null
        }
        val segments = path.substringBefore('?').substringBefore('#')
            .split('/').filter { it.isNotBlank() }
            .let { if (it.firstOrNull() in LOCALES) it.drop(1) else it }

        return when (segments.firstOrNull()) {
            null -> PushDestination.Home
            "products", "product" -> segments.getOrNull(1)?.let { PushDestination.Product(Uri.decode(it)) }
                ?: PushDestination.Products
            "routines" -> PushDestination.Routines
            "routine" -> segments.getOrNull(1)?.let { PushDestination.Routine(Uri.decode(it)) }
                ?: PushDestination.Routines
            "boxes" -> segments.getOrNull(1)?.let { PushDestination.GiftBox(Uri.decode(it)) }
                ?: PushDestination.GiftBoxes
            "cart" -> PushDestination.Cart
            "quiz", "beauty-profile", "skin-quiz" -> PushDestination.Quiz
            "account", "profile", "orders" -> PushDestination.Account
            "favorites", "wishlist" -> PushDestination.Favorites
            else -> if (raw.startsWith("https://")) PushDestination.External(raw) else PushDestination.Home
        }
    }
}
