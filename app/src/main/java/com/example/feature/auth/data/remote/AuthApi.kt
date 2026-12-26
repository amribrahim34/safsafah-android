package com.example.feature.auth.data.remote

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.POST

interface AuthApi {

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequestDto): AuthResponseDto

    /** Deletes the signed-in account and its personal data, as the website's My Account does. */
    @DELETE("profile")
    suspend fun deleteAccount(): Response<Unit>

    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequestDto): AuthResponseDto

    /** Website-namespace endpoint: takes the Google ID token, answers like login. */
    @POST("../auth/google")
    suspend fun google(@Body request: GoogleLoginRequestDto): AuthResponseDto

    /** Sent with no credential only to learn whether the server has Google sign-in (422) or not (404). */
    @POST("../auth/google")
    suspend fun probeGoogle(@Body request: Map<String, String>): Response<ResponseBody>
}
