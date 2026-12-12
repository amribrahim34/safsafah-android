package com.example.feature.collaborator

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

/** The collaboration programme lives in the website namespace (/api/...) and needs a signed-in user. */
interface CollaboratorApi {
    /** `data` is null when the user has not applied. */
    @GET("../collaborator")
    suspend fun profile(): CollaboratorResponseDto

    @POST("../collaborator/apply")
    suspend fun apply(@Body request: CollaboratorApplicationDto): CollaboratorResponseDto
}

@JsonClass(generateAdapter = true)
data class CollaboratorResponseDto(val data: CollaboratorDto? = null, val stats: CollaboratorStatsDto? = null)

@JsonClass(generateAdapter = true)
data class CollaboratorDto(
    val id: Int = 0,
    val status: String = "PENDING",
    val commissionRate: Double? = null,
    val promoCodes: List<CollaboratorCodeDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class CollaboratorCodeDto(
    val code: String = "",
    val discount: Double? = null,
    val isPercent: Boolean = false,
    val active: Boolean = false,
    val timesUsed: Int? = null
)

@JsonClass(generateAdapter = true)
data class CollaboratorStatsDto(
    val monthDeliveredOrders: Int = 0,
    val monthEarned: Double = 0.0,
    val balanceOwed: Double = 0.0,
    val totalPaid: Double = 0.0,
    val pendingOrders: Int = 0
)

/** Empty fields are left null so they are not sent. */
@JsonClass(generateAdapter = true)
data class CollaboratorApplicationDto(
    @Json(name = "instagram_url") val instagram: String? = null,
    @Json(name = "tiktok_url") val tiktok: String? = null,
    @Json(name = "facebook_url") val facebook: String? = null,
    @Json(name = "youtube_url") val youtube: String? = null,
    @Json(name = "requested_code") val requestedCode: String? = null,
    @Json(name = "payout_method") val payoutMethod: String? = null,
    @Json(name = "payout_details") val payoutDetails: String? = null
)
