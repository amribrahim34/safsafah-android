package com.example

import com.example.feature.product.data.remote.StockAlertDto
import com.example.feature.product.data.remote.stockAlertDto
import com.squareup.moshi.Moshi
import org.junit.Assert.assertEquals
import org.junit.Test

class StockAlertTest {
    private val adapter = Moshi.Builder().build().adapter(StockAlertDto::class.java)

    @Test
    fun emptyFieldsAreNotSent() {
        assertEquals(
            """{"email":"a@b.com","deviceToken":"tok"}""",
            adapter.toJson(stockAlertDto(" A@B.com ", "  ", "tok"))
        )
        assertEquals("{}", adapter.toJson(stockAlertDto(null, null, null)))
    }
}
