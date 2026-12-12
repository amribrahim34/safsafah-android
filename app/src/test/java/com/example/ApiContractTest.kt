package com.example

import com.example.feature.auth.data.remote.AuthApi
import com.example.feature.auth.data.remote.GoogleLoginRequestDto
import com.example.feature.giftwheel.GiftWheelApi
import com.example.feature.giftwheel.SpinRequestDto
import com.example.feature.product.data.remote.ProductApi
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

/** Checks the URLs the app calls and how it reads the Laravel JSON, without a network. */
class ApiContractTest {

    private val requested = mutableListOf<String>()

    private fun <T> api(type: Class<T>, json: String): T {
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            requested += chain.request().url.toString()
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                .body(json.toResponseBody("application/json".toMediaType())).build()
        }.build()
        return Retrofit.Builder()
            .baseUrl("https://api.safsafah.com/api/app/")
            .client(client)
            .addConverterFactory(
                MoshiConverterFactory.create(Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build())
            )
            .build()
            .create(type)
    }

    @Test
    fun `product with a fractional discount and no stock is read`() = runBlocking {
        val json = """{"data":[{"id":4,"nameEn":"Serum","price":1200,"originalPrice":1200,"finalPrice":1050,
            "discount":"150.00","discountPercentage":12.5,"inStock":false,"rating":0,"ratingCount":0}],
            "meta":{"current_page":1,"last_page":2,"total":21}}"""

        val product = api(ProductApi::class.java, json).getProducts().data.single().toDomain()

        assertEquals(1050.0, product.price, 0.0)
        assertEquals(1200.0, product.originalPrice, 0.0)
        assertEquals(13, product.discountPercentage)
        assertFalse(product.inStock)
    }

    @Test
    fun `gift wheel and google sign-in are called outside the app namespace`() = runBlocking {
        val spin = """{"message":"won","data":{"already_spun":false,"won":true,"slice_index":2,
            "code":"WHEEL-ABC234","expires_at":"2026-12-19T10:00:00+02:00"}}"""
        val result = api(GiftWheelApi::class.java, spin).spin(SpinRequestDto(email = "a@b.co")).data
        val login = """{"token":"t","user":{"id":1,"name":"Mona","email":"m@gmail.com","mobile":null,
            "points":0,"addresses":[]},"is_new_user":true}"""
        val auth = api(AuthApi::class.java, login).google(GoogleLoginRequestDto("id-token"))

        assertEquals(2, result.sliceIndex)
        assertEquals("WHEEL-ABC234", result.code)
        assertEquals(true, auth.isNewUser)
        assertEquals("", auth.user.toDomain().mobile)
        assertEquals(
            listOf(
                "https://api.safsafah.com/api/gift-wheel/spin",
                "https://api.safsafah.com/api/auth/google"
            ),
            requested
        )
    }
}
