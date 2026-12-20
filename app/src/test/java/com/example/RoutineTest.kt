package com.example

import com.example.feature.routine.data.RoutineApi
import com.example.feature.routine.domain.RoutineFrequency
import com.example.feature.routine.domain.RoutinePeriod
import com.example.feature.routine.domain.groupSteps
import com.example.feature.routine.domain.purchasableProducts
import com.example.feature.routine.domain.routineTotal
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

/** Checks the routine URLs, how the Laravel JSON is read, and how steps are grouped. */
class RoutineTest {

    private val requested = mutableListOf<String>()

    private fun api(json: String): RoutineApi {
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            requested += chain.request().url.toString()
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                .body(json.toResponseBody("application/json".toMediaType())).build()
        }.build()
        return Retrofit.Builder()
            .baseUrl("https://api.safsafah.com/api/app/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()))
            .build()
            .create(RoutineApi::class.java)
    }

    private fun step(position: Int, productId: Int, period: String, frequency: String, inStock: Boolean = true, price: Int = 100) =
        """{"position":$position,"stepLabelEn":"Step $position","period":"$period","frequency":"$frequency",
        "timesPerWeek":null,"waitMinutes":0,"isOptional":false,
        "product":{"id":$productId,"nameEn":"P$productId","price":$price,"finalPrice":$price,"inStock":$inStock}}"""

    private val detailJson = """{"data":{"id":5,"nameEn":"Acne routine","nameAr":"روتين الحبوب","slugEn":"acne","slugAr":"الحبوب",
        "target":"skin","heroIntroEn":"Calm breakouts","stepsCount":5,"totalPrice":400,"previewImages":["a.jpg",null],
        "skinTypes":[{"id":2,"nameEn":"Oily","nameAr":"دهنية","target":"skin"}],
        "skinConcerns":[{"id":1,"nameEn":"Acne","nameAr":"حبوب","target":"skin"}],
        "dosEn":["Use SPF"],"dontsEn":[" "],"faqsEn":[{"question":"How long?","answer":"4 weeks"},{"question":"","answer":"x"}],
        "steps":[${step(1, 10, "both", "daily")},${step(2, 11, "pm", "daily")},${step(3, 12, "am", "daily", inStock = false)},
        ${step(4, 10, "pm", "daily")},${step(5, 13, "pm", "weekly")}]}}"""

    @Test
    fun `list asks for the target, types and concerns as arrays`() = runBlocking {
        api("""{"data":[]}""").getRoutines(target = "skin", skinTypeIds = listOf(2), skinConcernIds = listOf(1, 4), limit = 3)

        val url = requested.single()
        assertTrue(url, url.startsWith("https://api.safsafah.com/api/app/routines?"))
        assertTrue(url, "target=skin" in url)
        assertTrue(url, "skinTypeIds%5B%5D=2" in url)
        assertTrue(url, "skinConcernIds%5B%5D=1" in url && "skinConcernIds%5B%5D=4" in url)
        assertTrue(url, "limit=3" in url)
    }

    @Test
    fun `an arabic slug is sent as a path segment`() = runBlocking {
        api(detailJson).getRoutine("روتين-الحبوب")
        assertTrue(requested.single(), requested.single().contains("/routines/%D8%B1"))
    }

    @Test
    fun `a routine is read with its attributes, do lists and faqs`() = runBlocking {
        val routine = api(detailJson).getRoutine("acne").data.toDetail()

        assertEquals("Acne routine", routine.summary.nameEn)
        assertEquals("acne", routine.summary.slug(false))
        // The Arabic slug is preferred in Arabic, the English one when it is missing.
        assertEquals("الحبوب", routine.summary.slug(true))
        assertEquals(listOf("a.jpg"), routine.summary.previewImages)
        assertEquals("دهنية", routine.summary.skinTypes.single().nameAr)
        assertEquals(listOf("Use SPF"), routine.dos(false))
        // A blank line is dropped; with no Arabic text the English one shows in Arabic too.
        assertTrue(routine.donts(false).isEmpty())
        assertEquals(listOf("Use SPF"), routine.dos(true))
        assertEquals(1, routine.faqs(false).size)
        assertEquals("How long?", routine.faqs(false).single().question)
        assertEquals(5, routine.steps.size)
    }

    @Test
    fun `steps are grouped into morning, evening and extras`() = runBlocking {
        val steps = api(detailJson).getRoutine("acne").data.toDetail().steps
        val schedule = groupSteps(steps)

        // Product 10 is used morning and evening ("both") and again in the evening.
        assertEquals(listOf(1, 3), schedule.morning.map { it.position })
        assertEquals(listOf(1, 2, 4), schedule.evening.map { it.position })
        assertEquals(listOf(5), schedule.extras.map { it.position })
        assertEquals(RoutineFrequency.WEEKLY, schedule.extras.single().frequency)
        assertEquals(RoutinePeriod.AM, schedule.morning.last().period)
    }

    @Test
    fun `the total and the cart list count each product once and skip sold out ones`() = runBlocking {
        val steps = api(detailJson).getRoutine("acne").data.toDetail().steps

        // Products 10, 11, 12, 13 once each at 100.
        assertEquals(400.0, routineTotal(steps), 0.0)
        val (buy, soldOut) = purchasableProducts(steps)
        assertEquals(listOf("10", "11", "13"), buy.map { it.id })
        assertEquals(listOf("12"), soldOut.map { it.id })
    }

    @Test
    fun `a step without a product is dropped`() = runBlocking {
        val json = """{"data":{"id":1,"steps":[{"position":1,"period":"am","frequency":"daily","product":null}]}}"""
        assertTrue(api(json).getRoutine("x").data.toDetail().steps.isEmpty())
    }
}
