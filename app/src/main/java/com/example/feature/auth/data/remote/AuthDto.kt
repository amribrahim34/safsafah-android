package com.example.feature.auth.data.remote

import com.example.core.session.AuthUser
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class LoginRequestDto(
    val email: String? = null,
    val mobile: String? = null,
    val password: String
)

@JsonClass(generateAdapter = true)
data class GoogleLoginRequestDto(val credential: String)

@JsonClass(generateAdapter = true)
data class RegisterRequestDto(
    val name: String,
    val email: String,
    val phone: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class AuthResponseDto(
    val token: String,
    val user: AuthUserDto,
    @Json(name = "is_new_user") val isNewUser: Boolean = false
)

@JsonClass(generateAdapter = true)
data class AuthUserDto(
    val id: Int = 0,
    val name: String? = null,
    val email: String? = null,
    val mobile: String? = null,
    val points: Int = 0
) {
    fun toDomain(): AuthUser = AuthUser(
        id = id,
        name = name.orEmpty(),
        email = email.orEmpty(),
        mobile = mobile.orEmpty(),
        points = points
    )
}
