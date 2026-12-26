package com.example.feature.cart.domain.usecase

import com.example.feature.cart.domain.model.CartItem
import com.example.feature.cart.domain.model.CheckoutInfo
import com.example.feature.cart.domain.model.Order
import com.example.feature.cart.domain.repository.OrderRepository
import com.example.feature.giftbox.GiftLine

class PlaceOrderUseCase(private val repository: OrderRepository) {
    suspend operator fun invoke(info: CheckoutInfo, items: List<CartItem>, gifts: List<GiftLine> = emptyList()): Result<Order> =
        repository.placeOrder(info, items, gifts)

    suspend fun applyPromo(code: String, items: List<CartItem>, gifts: List<GiftLine> = emptyList()) =
        repository.applyPromo(code, items, gifts)

    suspend fun appliedPromo() = repository.getAppliedPromo()

    suspend fun removePromo() = repository.removePromo()

    suspend fun points() = repository.getPoints()
}

class GetOrdersUseCase(private val repository: OrderRepository) {
    suspend operator fun invoke(): Result<List<Order>> = repository.getOrders()
}
