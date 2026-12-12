package com.example.core.push

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

/**
 * Registers this device's FCM token with the backend. The bearer token (when signed in) ties the
 * device to the customer; the backend then subscribes it to the right topics by itself.
 */
interface DeviceApi {
    @POST("devices")
    suspend fun register(@Body request: RegisterDeviceDto): Response<Unit>
}

@JsonClass(generateAdapter = true)
data class RegisterDeviceDto(
    val token: String,
    val platform: String = "android",
    val locale: String,
    @Json(name = "app_version") val appVersion: String
)
