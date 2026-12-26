package com.example.feature.cart.data.remote

import com.example.feature.cart.domain.model.Order
import com.example.feature.cart.domain.model.OrderLine
import com.example.feature.cart.domain.model.PointsInfo
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

// ---- Requests ----

@JsonClass(generateAdapter = true)
data class OrderItemRequestDto(
    @Json(name = "product_id") val productId: Int,
    val quantity: Int
)

@JsonClass(generateAdapter = true)
data class GuestOrderRequestDto(
    val customerName: String,
    val customerMobile: String,
    val customerAddress: String,
    val deliveryNotes: String? = null,
    val paymentType: String = "CASH_ON_DELIVERY",
    /** Left out (null) when the order is gift boxes only. */
    val items: List<OrderItemRequestDto>? = null,
    val boxes: List<OrderBoxDto>? = null
)

/** A gift box in an order: which one, and what its card says. The server prices it. */
@JsonClass(generateAdapter = true)
data class OrderBoxDto(
    val boxId: Int,
    val cardFrom: String,
    val cardTo: String,
    val cardMessage: String,
    val neededBy: String,
    val shipsToRecipient: Boolean = false,
    val recipientPhone: String? = null
)

@JsonClass(generateAdapter = true)
data class PromoBoxDto(val boxId: Int)

@JsonClass(generateAdapter = true)
data class StoreOrderRequestDto(
    val customerName: String,
    val customerMobile: String,
    val customerAddress: String,
    val deliveryNotes: String? = null,
    val paymentType: String = "CASH_ON_DELIVERY",
    /** Spend as many loyalty points as the order allows. Left out (null) when not used. */
    val usePoints: Boolean? = null,
    val boxes: List<OrderBoxDto>? = null
)

@JsonClass(generateAdapter = true)
data class PromoCodeRequestDto(val code: String, val boxes: List<PromoBoxDto>? = null)

@JsonClass(generateAdapter = true)
data class AddCartItemDto(
    val productId: Int,
    val quantity: Int
)

// ---- Responses ----

@JsonClass(generateAdapter = true)
data class GuestOrderResponseDto(
    val order: OrderDto? = null,
    val token: String? = null
)

@JsonClass(generateAdapter = true)
data class OrderDto(
    val id: Int = 0,
    val total: Double = 0.0,
    val subtotal: Double = 0.0,
    val shipping: Double = 0.0,
    val discount: Double = 0.0,
    val pointsRedeemed: Int = 0,
    val pointsDiscount: Double = 0.0,
    val status: String? = null,
    val createdAt: String? = null,
    val items: List<OrderItemDto> = emptyList()
) {
    fun toDomain(): Order = Order(
        id = id,
        total = total,
        subtotal = subtotal,
        shipping = shipping,
        discount = discount,
        pointsRedeemed = pointsRedeemed,
        pointsDiscount = pointsDiscount,
        status = status.orEmpty(),
        createdAt = createdAt.orEmpty(),
        lines = items.map { it.toDomain() }
    )
}

@JsonClass(generateAdapter = true)
data class OrderItemDto(
    val id: Int = 0,
    val quantity: Int = 0,
    val unitPrice: Double = 0.0,
    val total: Double = 0.0,
    val product: ProductSummaryDto? = null
) {
    fun toDomain(): OrderLine = OrderLine(
        quantity = quantity,
        unitPrice = unitPrice,
        total = total,
        productNameAr = product?.nameAr.orEmpty(),
        productNameEn = product?.nameEn.orEmpty(),
        imageUrl = product?.image.orEmpty()
    )
}

@JsonClass(generateAdapter = true)
data class ProductSummaryDto(
    val id: Int = 0,
    val nameAr: String? = null,
    val nameEn: String? = null,
    val image: String? = null
)

@JsonClass(generateAdapter = true)
data class PointsSummaryDto(
    val balance: Int = 0,
    val balanceValue: Double = 0.0,
    val pointValue: Double = 0.0,
    val pointsPerEgp: Double = 0.0,
    val minPointsToRedeem: Int = 0
) {
    fun toDomain(): PointsInfo = PointsInfo(
        balance = balance,
        balanceValue = balanceValue,
        pointValue = pointValue,
        pointsPerEgp = pointsPerEgp,
        minPointsToRedeem = minPointsToRedeem
    )
}
