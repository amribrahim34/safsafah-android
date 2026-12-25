package com.example.feature.cart.data.repository

import com.example.core.Telemetry
import com.example.core.session.SessionManager
import com.example.feature.cart.data.remote.AddCartItemDto
import com.example.feature.cart.data.remote.GuestOrderRequestDto
import com.example.feature.cart.data.remote.OrderApi
import com.example.feature.cart.data.remote.OrderItemRequestDto
import com.example.feature.cart.data.remote.PromoCodeRequestDto
import com.example.feature.cart.data.remote.StoreOrderRequestDto
import com.example.feature.cart.domain.model.CartItem
import com.example.feature.cart.domain.model.CheckoutInfo
import com.example.feature.cart.domain.model.Order
import com.example.feature.cart.domain.model.PointsInfo
import com.example.feature.cart.domain.model.PromoQuote
import com.example.feature.cart.domain.repository.OrderRepository

class OrderRepositoryImpl(
    private val orderApi: OrderApi,
    private val sessionManager: SessionManager
) : OrderRepository {

    override suspend fun placeOrder(info: CheckoutInfo, items: List<CartItem>): Result<Order> =
        runCatching {
            val lines = items.toLines()

            if (sessionManager.isLoggedIn) {
                syncServerCart(lines)
                orderApi.placeOrder(
                    StoreOrderRequestDto(
                        customerName = info.name,
                        customerMobile = info.mobile,
                        customerAddress = info.address,
                        deliveryNotes = info.notes,
                        paymentType = info.paymentType,
                        usePoints = if (info.usePoints) true else null
                    )
                ).data.toDomain()
            } else {
                val response = orderApi.placeGuestOrder(
                    GuestOrderRequestDto(
                        customerName = info.name,
                        customerMobile = info.mobile,
                        customerAddress = info.address,
                        deliveryNotes = info.notes,
                        paymentType = info.paymentType,
                        items = lines.map { (productId, qty) ->
                            OrderItemRequestDto(productId = productId, quantity = qty)
                        }
                    )
                )
                response.order?.toDomain()
                    ?: throw IllegalStateException("Order could not be created.")
            }
        }.onFailure { Telemetry.captureError(it, "checkout") }

    override suspend fun applyPromo(code: String, items: List<CartItem>): Result<PromoQuote> = runCatching {
        syncServerCart(items.toLines())
        val cart = orderApi.applyPromoCode(PromoCodeRequestDto(code.trim())).data
        PromoQuote(code = cart.promoCode ?: code.trim(), subtotal = cart.subtotal, discount = cart.discountAmount)
    }.onFailure { Telemetry.captureError(it, "promo_apply") }

    override suspend fun getAppliedPromo(): Result<String?> = runCatching {
        if (!sessionManager.isLoggedIn) return@runCatching null
        orderApi.getCart().data.promoCode
    }.onFailure { Telemetry.captureError(it, "promo_read") }

    override suspend fun removePromo(): Result<Unit> = runCatching {
        orderApi.removePromoCode()
        Unit
    }.onFailure { Telemetry.captureError(it, "promo_remove") }

    private fun List<CartItem>.toLines(): List<Pair<Int, Int>> {
        val lines = mapNotNull { item -> item.productId.toIntOrNull()?.let { it to item.qty } }
        require(lines.isNotEmpty()) { "Your cart is empty." }
        return lines
    }

    /** Makes the server cart equal the local one. Adding on top would double quantities on a retry. */
    private suspend fun syncServerCart(lines: List<Pair<Int, Int>>) {
        orderApi.getCart().data.items.forEach { orderApi.removeCartItem(it.id) }
        lines.forEach { (productId, qty) ->
            orderApi.addCartItem(AddCartItemDto(productId = productId, quantity = qty))
        }
    }

    override suspend fun getPoints(): Result<PointsInfo?> = runCatching {
        if (!sessionManager.isLoggedIn) return@runCatching null
        orderApi.getPoints().data.toDomain()
    }.onFailure { Telemetry.captureError(it, "points") }

    override suspend fun getOrders(): Result<List<Order>> = runCatching {
        if (!sessionManager.isLoggedIn) return@runCatching emptyList()
        orderApi.getOrders().data.map { it.toDomain() }
    }.onFailure { Telemetry.captureError(it, "orders") }
}
