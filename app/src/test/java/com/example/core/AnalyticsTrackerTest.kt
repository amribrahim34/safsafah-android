package com.example.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class AnalyticsTrackerTest {

    private class FakeSink : AnalyticsSink {
        val events = mutableListOf<Pair<String, Map<String, Any>>>()
        val screens = mutableListOf<String>()
        val users = mutableListOf<String?>()
        override fun event(name: String, params: Map<String, Any>) { events += name to params }
        override fun screen(name: String) { screens += name }
        override fun user(id: String?) { users += id }
        fun names() = events.map { it.first }
    }

    private val first = FakeSink()
    private val second = FakeSink()
    private val sentOrders = mutableSetOf<String>()

    @Before
    fun setUp() = AnalyticsTracker.start(listOf(first, second), claimOrder = { sentOrders.add(it) })

    private fun item(id: String = "SKU1", price: Double = 100.0, quantity: Int = 2) =
        AnalyticsTracker.Item(id, "Serum", "Anua", price, quantity)

    @Test
    fun itemIdIsTheSkuElsePPlusProductId() {
        assertEquals("AN-77", AnalyticsTracker.itemId("12", " AN-77 "))
        assertEquals("P12", AnalyticsTracker.itemId("12", ""))
    }

    @Test
    fun ecommerceEventCarriesCurrencyValueAndItemsToEverySink() {
        AnalyticsTracker.addToCart(listOf(item()))

        assertEquals(first.events, second.events)
        val (name, params) = first.events.single()
        assertEquals("add_to_cart", name)
        assertEquals("EGP", params["currency"])
        assertEquals(200.0, params["value"])
        assertEquals(
            listOf(mapOf("item_id" to "SKU1", "item_name" to "Serum", "item_brand" to "Anua", "price" to 100.0, "quantity" to 2)),
            params["items"]
        )
    }

    @Test
    fun purchaseIsSentOncePerOrder() {
        repeat(2) { AnalyticsTracker.purchase(orderId = 55, value = 250.0, shipping = 50.0, items = listOf(item())) }

        val (name, params) = first.events.single()
        assertEquals("purchase", name)
        assertEquals("55", params["transaction_id"])
        assertEquals(250.0, params["value"])
        assertEquals(50.0, params["shipping"])
    }

    @Test
    fun searchThatLooksLikePersonalDataIsNotSent() {
        listOf("sara@example.com", "01012345678", "010 1234 5678", "٠١٠١٢٣٤٥٦٧٨").forEach(AnalyticsTracker::search)
        assertEquals(emptyList<String>(), first.names())
    }

    @Test
    fun repeatedSearchTermIsSentOnce() {
        AnalyticsTracker.search("serum")
        AnalyticsTracker.search(" serum ")
        assertEquals(listOf("search"), first.names())
        assertEquals("serum", first.events.single().second["search_term"])
    }

    @Test
    fun sameScreenIsReportedOnce() {
        AnalyticsTracker.screen("Home")
        AnalyticsTracker.screen("Home")
        AnalyticsTracker.screen("Product", "1")
        AnalyticsTracker.screen("Product", "2")
        assertEquals(listOf("Home", "Product", "Product"), first.screens)
    }

    @Test
    fun listReportsEachItemOncePerScreenVisit() {
        AnalyticsTracker.screen("Home")
        AnalyticsTracker.viewItemList("new", "New arrivals", listOf(item("A"), item("B")))
        AnalyticsTracker.viewItemList("new", "New arrivals", listOf(item("A"), item("B")))
        AnalyticsTracker.viewItemList("new", "New arrivals", listOf(item("A"), item("B"), item("C")))
        AnalyticsTracker.screen("Favorites")
        AnalyticsTracker.screen("Home")
        AnalyticsTracker.viewItemList("new", "New arrivals", listOf(item("A")))

        val ids = first.events.map { (_, p) -> (p["items"] as List<*>).map { (it as Map<*, *>)["item_id"] } }
        assertEquals(listOf(listOf("A", "B"), listOf("C"), listOf("A")), ids)
        assertEquals("new", first.events.first().second["item_list_id"])
    }

    @Test
    fun userIdIsSetAndCleared() {
        AnalyticsTracker.setUser("7")
        AnalyticsTracker.setUser(null)
        assertEquals(listOf("7", null), first.users)
        assertNull(first.users.last())
    }
}
