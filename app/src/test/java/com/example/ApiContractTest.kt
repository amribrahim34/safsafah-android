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
import org.junit.Assert.assertNull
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

    @Test
    fun `hair product keeps hair types apart from skin types`() = runBlocking {
        val json = """{"data":{"id":9,"nameEn":"Shampoo","price":300,"productType":"hair",
            "skinTypes":[],"skinConcerns":[],
            "hairTypes":[{"id":31,"nameAr":"شعر مجعد","nameEn":"Curly hair","target":"hair"}],
            "hairConcerns":[{"id":41,"nameAr":"تساقط الشعر","nameEn":"Hair Loss","target":"hair"}]}}"""

        val product = api(ProductApi::class.java, json).getProductDetails("9").data.toDomain()

        assertEquals("hair", product.productType)
        assertEquals("", product.skinType(isArabic = false))
        assertEquals("Curly hair", product.hairType(isArabic = false))
        assertEquals("تساقط الشعر", product.hairConcern(isArabic = true))
    }

    @Test
    fun `product from an api without the hair split still reads`() = runBlocking {
        val json = """{"data":{"id":5,"nameEn":"Toner","price":250,
            "skinTypes":[{"id":1,"nameAr":"دهنية","nameEn":"Oily"}]}}"""

        val product = api(ProductApi::class.java, json).getProductDetails("5").data.toDomain()

        assertNull(product.productType)
        assertEquals("Oily", product.skinType(isArabic = false))
        assertEquals("", product.hairType(isArabic = false))
    }

    @Test
    fun `skin filters ask for skin values and hair filters use their own routes`() = runBlocking {
        val json = """{"data":[{"id":31,"name_ar":"شعر مجعد","name_en":"Curly hair","target":"hair"}]}"""
        val productApi = api(ProductApi::class.java, json)

        productApi.getSkinTypes(target = "skin")
        productApi.getSkinConcerns(target = "skin")
        val hairType = productApi.getHairTypes().data.single().toFilterOption()
        productApi.getHairConcerns()

        assertEquals("Curly hair", hairType.nameEn)
        assertEquals(
            listOf(
                "https://api.safsafah.com/api/app/filters/skin-types?target=skin",
                "https://api.safsafah.com/api/app/filters/skin-concerns?target=skin",
                "https://api.safsafah.com/api/app/filters/hair-types",
                "https://api.safsafah.com/api/app/filters/hair-concerns"
            ),
            requested
        )
    }

    @Test
    fun `home sections are read from the app namespace with their filters and products`() = runBlocking {
        val json = """{"data":[
            {"key":"sunscreen","kind":"category","id":19,"titleAr":"واقي الشمس","titleEn":"Sunscreen",
             "categoryIds":[19,20],"brandIds":[],
             "products":[{"id":4,"nameEn":"Gel","price":300,"finalPrice":300,"inStock":true}]},
            {"key":"anua","kind":"brand","id":7,"titleAr":"أنوا","titleEn":"Anua",
             "categoryIds":[],"brandIds":[7],"products":[]}]}"""

        val sections = api(ProductApi::class.java, json).getHomeSections().data.map { it.toDomain() }

        assertEquals("https://api.safsafah.com/api/app/home/sections", requested.last())
        assertEquals(listOf("sunscreen", "anua"), sections.map { it.key })
        assertEquals("Sunscreen", sections[0].title(isArabic = false))
        assertEquals(setOf(19, 20), sections[0].filters.categoryIds)
        assertEquals(setOf(7), sections[1].filters.brandIds)
        assertEquals("4", sections[0].products.single().id)
    }
}
