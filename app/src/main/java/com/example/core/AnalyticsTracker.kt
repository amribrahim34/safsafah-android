package com.example.core

import kotlin.math.roundToLong

/** One analytics service. [AnalyticsTracker] sends everything to all of them. */
interface AnalyticsSink {
    fun event(name: String, params: Map<String, Any>)
    fun screen(name: String)

    /** The signed-in shopper's account id, or null when signed out. Never anything personal. */
    fun user(id: String?)
}

/**
 * The one place the app reports shopper actions, with the standard GA4 event names. Screens and
 * view models call this, never an analytics SDK.
 *
 * Nothing here may carry a name, phone number, email or address.
 */
object AnalyticsTracker {

    data class Item(val id: String, val name: String, val brand: String, val price: Double, val quantity: Int = 1)

    private var sinks: List<AnalyticsSink> = emptyList()
    private var claimOrder: (String) -> Boolean = { true }
    private var currentScreen: String? = null
    private var lastSearch: String? = null
    private val seenInLists = mutableSetOf<String>()

    /** @param claimOrder marks an order as reported; false when it already was, on any earlier run. */
    fun start(sinks: List<AnalyticsSink>, claimOrder: (String) -> Boolean) {
        this.sinks = sinks
        this.claimOrder = claimOrder
        currentScreen = null
        lastSearch = null
        seenInLists.clear()
    }

    /** The website's item_id (the Merchant feed id): the SKU, else "P" and the product id. */
    fun itemId(productId: String, sku: String): String = sku.trim().ifEmpty { "P$productId" }

    fun setUser(id: String?) = sinks.forEach { it.user(id) }

    /** [key] tells apart pages that share a name, such as two products. */
    fun screen(name: String, key: String = "") {
        val screen = "$name/$key"
        if (screen == currentScreen) return
        currentScreen = screen
        seenInLists.clear()
        lastSearch = null
        sinks.forEach { it.screen(name) }
    }

    fun login(method: String) = send("login", mapOf("method" to method))
    fun signUp(method: String) = send("sign_up", mapOf("method" to method))

    fun search(term: String) {
        val clean = term.trim()
        if (clean.isEmpty() || clean == lastSearch || looksPersonal(clean)) return
        lastSearch = clean
        send("search", mapOf("search_term" to clean))
    }

    /** Lists recompose as they scroll, so each item is reported once per screen visit. */
    fun viewItemList(listId: String, listName: String, items: List<Item>) {
        val fresh = items.filter { seenInLists.add("$listId/${it.id}") }
        if (fresh.isEmpty()) return
        send(
            "view_item_list",
            mapOf("item_list_id" to listId, "item_list_name" to listName, "items" to fresh.map { it.toParams() })
        )
    }

    fun viewItem(item: Item) = ecommerce("view_item", listOf(item))
    /** A gift box: several products seen as one page. */
    fun viewItems(items: List<Item>) = ecommerce("view_item", items)
    fun addToCart(items: List<Item>) = ecommerce("add_to_cart", items)
    fun removeFromCart(items: List<Item>) = ecommerce("remove_from_cart", items)
    fun addToWishlist(item: Item) = ecommerce("add_to_wishlist", listOf(item))
    fun viewCart(items: List<Item>) = ecommerce("view_cart", items)
    fun beginCheckout(items: List<Item>) = ecommerce("begin_checkout", items)
    fun addShippingInfo(items: List<Item>) = ecommerce("add_shipping_info", items)
    fun addPaymentInfo(paymentType: String, items: List<Item>) =
        ecommerce("add_payment_info", items, extra = mapOf("payment_type" to paymentType))

    /** A placed order, after the server confirmed it. [value] includes shipping, as on the website. */
    fun purchase(orderId: Int, value: Double, shipping: Double, items: List<Item>) {
        if (orderId > 0 && !claimOrder(orderId.toString())) return
        val extra = buildMap<String, Any> {
            if (orderId > 0) put("transaction_id", orderId.toString())
            put("shipping", money(shipping))
        }
        ecommerce("purchase", items, value, extra)
    }

    fun whatsappClick(pagePath: String) =
        send("whatsapp_click", mapOf("chat_channel" to "whatsapp", "page_path" to pagePath))

    private fun ecommerce(
        event: String,
        items: List<Item>,
        value: Double = items.sumOf { it.price * it.quantity },
        extra: Map<String, Any> = emptyMap()
    ) {
        if (items.isEmpty()) return
        send(event, mapOf("currency" to "EGP", "value" to money(value), "items" to items.map { it.toParams() }) + extra)
    }

    private fun send(event: String, params: Map<String, Any>) = sinks.forEach { it.event(event, params) }

    private fun Item.toParams(): Map<String, Any> = mapOf(
        "item_id" to id,
        "item_name" to name,
        "item_brand" to brand,
        "price" to money(price),
        "quantity" to quantity
    )

    private fun money(value: Double): Double = (value * 100).roundToLong() / 100.0

    /** An email address, or digits long enough to be a phone number (Latin or Arabic). */
    private fun looksPersonal(text: String): Boolean =
        '@' in text || text.filterNot { it.isWhitespace() || it in "-+()." }
            .let { packed -> Regex("\\p{Nd}{8,}").containsMatchIn(packed) }
}
