package com.example.feature.beautyprofile.data.remote

import com.example.core.network.DataEnvelope
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

/** Authenticated beauty-profile endpoints. */
interface BeautyProfileApi {

    @GET("beauty-profile")
    suspend fun getProfile(): DataEnvelope<BeautyProfileDto>

    @POST("beauty-profile")
    suspend fun storeProfile(@Body request: StoreBeautyProfileDto): DataEnvelope<BeautyProfileDto>

    @GET("beauty-questionnaire")
    suspend fun getQuestionnaire(): DataEnvelope<BeautyQuestionnaireDto>
}
