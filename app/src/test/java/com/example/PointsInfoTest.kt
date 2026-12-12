package com.example

import com.example.feature.cart.domain.model.PointsInfo
import org.junit.Assert.assertEquals
import org.junit.Test

/** Mirrors the server rules in safsafah-laravel PointsService::quote. */
class PointsInfoTest {

    private val info = PointsInfo(balance = 1500, balanceValue = 150.0, pointValue = 0.1, pointsPerEgp = 1.0, minPointsToRedeem = 100)

    @Test
    fun `balance is the limit when the order is bigger`() {
        assertEquals(1500, info.redeemableFor(300.0))
        assertEquals(150.0, info.discountFor(1500), 0.0)
    }

    @Test
    fun `products total is the limit when the balance is bigger`() {
        assertEquals(1200, info.redeemableFor(120.0))
    }

    @Test
    fun `below the minimum nothing can be used`() {
        assertEquals(0, info.copy(balance = 99).redeemableFor(300.0))
        assertEquals(0, info.redeemableFor(9.99))
    }

    @Test
    fun `switched off when a point is worth nothing`() {
        assertEquals(0, info.copy(pointValue = 0.0).redeemableFor(300.0))
    }
}
