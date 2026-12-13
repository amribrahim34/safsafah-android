package com.example.feature.giftwheel

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

/** Gift wheel endpoints. They live in the website namespace (/api/...), next to /api/app/. */
interface GiftWheelApi {
    @GET("../gift-wheel/prizes")
    suspend fun prizes(): WheelPrizesDto

    @POST("../gift-wheel/spin")
    suspend fun spin(@Body request: SpinRequestDto): SpinResponseDto
}

@JsonClass(generateAdapter = true)
data class WheelPrizesDto(val data: List<WheelPrizeDto> = emptyList(), val meta: WheelMetaDto? = null)

@JsonClass(generateAdapter = true)
data class WheelMetaDto(val enabled: Boolean = false)

@JsonClass(generateAdapter = true)
data class WheelPrizeDto(
    val id: Int = 0,
    @Json(name = "label_ar") val labelAr: String? = null,
    @Json(name = "label_en") val labelEn: String? = null,
    val color: String? = null
)

@JsonClass(generateAdapter = true)
data class SpinRequestDto(val email: String? = null, val mobile: String? = null)

@JsonClass(generateAdapter = true)
data class SpinResponseDto(val message: String = "", val data: SpinResultDto)

@JsonClass(generateAdapter = true)
data class SpinResultDto(
    @Json(name = "already_spun") val alreadySpun: Boolean = false,
    val won: Boolean = false,
    @Json(name = "slice_index") val sliceIndex: Int? = null,
    val code: String? = null,
    /** "used" or "expired" when a won code can no longer be used. */
    @Json(name = "code_status") val codeStatus: String? = null,
    @Json(name = "expires_at") val expiresAt: String? = null
)
