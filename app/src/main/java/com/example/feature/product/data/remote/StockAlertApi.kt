package com.example.feature.product.data.remote

import com.squareup.moshi.JsonClass
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Path

/** "Notify me when available". The bearer token, when signed in, decides whose request it is. */
interface StockAlertApi {
    @POST("products/{id}/stock-alert")
    suspend fun request(@Path("id") id: String, @Body body: StockAlertDto): Response<Unit>
}

@JsonClass(generateAdapter = true)
data class StockAlertDto(
    val email: String? = null,
    val mobile: String? = null,
    val deviceToken: String? = null
)

/** Trims what was typed and leaves empty fields out of the request. */
fun stockAlertDto(email: String?, mobile: String?, deviceToken: String?) = StockAlertDto(
    email = email?.trim()?.lowercase()?.ifEmpty { null },
    mobile = mobile?.trim()?.ifEmpty { null },
    deviceToken = deviceToken
)
