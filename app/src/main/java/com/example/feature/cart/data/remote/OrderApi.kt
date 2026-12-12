package com.example.feature.cart.data.remote

import com.example.core.network.DataEnvelope
import com.example.core.network.PaginatedEnvelope
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

/**
 * Cart sync + order placement endpoints. Order/cart writes (except the guest
 * order) require an authenticated session; the [com.example.core.network.AuthInterceptor]
 * attaches the bearer token automatically.
 */
interface OrderApi {

    /** Guest checkout — items are passed inline, no session required. */
    @POST("orders/guest")
    suspend fun placeGuestOrder(@Body request: GuestOrderRequestDto): GuestOrderResponseDto

    /** Authenticated checkout — builds the order from the user's server cart. */
    @POST("orders")
    suspend fun placeOrder(@Body request: StoreOrderRequestDto): DataEnvelope<OrderDto>

    @GET("orders/paginated")
    suspend fun getOrders(): PaginatedEnvelope<OrderDto>

    /** Adds an item to the authenticated user's server cart. */
    @POST("cart/items")
    suspend fun addCartItem(@Body request: AddCartItemDto): DataEnvelope<CartDto>
}
