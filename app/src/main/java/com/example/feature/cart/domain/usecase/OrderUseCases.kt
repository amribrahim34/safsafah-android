package com.example.feature.cart.domain.usecase

import com.example.feature.cart.domain.model.CartItem
import com.example.feature.cart.domain.model.CheckoutInfo
import com.example.feature.cart.domain.model.Order
import com.example.feature.cart.domain.repository.OrderRepository

class PlaceOrderUseCase(private val repository: OrderRepository) {
    suspend operator fun invoke(info: CheckoutInfo, items: List<CartItem>): Result<Order> =
        repository.placeOrder(info, items)

    suspend fun applyPromo(code: String, items: List<CartItem>) = repository.applyPromo(code, items)

    suspend fun appliedPromo() = repository.getAppliedPromo()

    suspend fun removePromo() = repository.removePromo()

    suspend fun points() = repository.getPoints()
}

class GetOrdersUseCase(private val repository: OrderRepository) {
    suspend operator fun invoke(): Result<List<Order>> = repository.getOrders()
}
