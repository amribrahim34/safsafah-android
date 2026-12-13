package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.core.network.DataEnvelope
import com.example.core.network.PaginatedEnvelope
import com.example.core.session.AuthUser
import com.example.core.session.SessionManager
import com.example.feature.cart.data.remote.AddCartItemDto
import com.example.feature.cart.data.remote.CartDto
import com.example.feature.cart.data.remote.CartLineDto
import com.example.feature.cart.data.remote.GuestOrderRequestDto
import com.example.feature.cart.data.remote.GuestOrderResponseDto
import com.example.feature.cart.data.remote.OrderApi
import com.example.feature.cart.data.remote.OrderDto
import com.example.feature.cart.data.remote.PointsSummaryDto
import com.example.feature.cart.data.remote.PromoCodeRequestDto
import com.example.feature.cart.data.remote.StoreOrderRequestDto
import com.example.feature.cart.data.repository.OrderRepositoryImpl
import com.example.feature.cart.domain.model.CartItem
import com.example.feature.cart.domain.model.CheckoutInfo
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class OrderRepositoryTest {

    private val calls = mutableListOf<String>()
    private var lastOrder: StoreOrderRequestDto? = null

    private val api = object : OrderApi {
        override suspend fun getCart() =
            DataEnvelope(CartDto(items = listOf(CartLineDto(id = 7, productId = 4, quantity = 2))))

        override suspend fun removeCartItem(id: Int): DataEnvelope<CartDto> {
            calls += "remove $id"
            return DataEnvelope(CartDto())
        }

        override suspend fun addCartItem(request: AddCartItemDto): DataEnvelope<CartDto> {
            calls += "add ${request.productId}x${request.quantity}"
            return DataEnvelope(CartDto())
        }

        override suspend fun applyPromoCode(request: PromoCodeRequestDto): DataEnvelope<CartDto> {
            calls += "promo ${request.code}"
            return DataEnvelope(CartDto(subtotal = 1200.0, discountAmount = 120.0, promoCode = request.code))
        }

        override suspend fun placeOrder(request: StoreOrderRequestDto): DataEnvelope<OrderDto> {
            calls += "order"
            lastOrder = request
            return DataEnvelope(OrderDto(id = 1, total = 1130.0))
        }

        override suspend fun placeGuestOrder(request: GuestOrderRequestDto): GuestOrderResponseDto {
            calls += "guest order"
            return GuestOrderResponseDto(order = OrderDto(id = 2))
        }

        override suspend fun removePromoCode(): DataEnvelope<CartDto> {
            calls += "promo removed"
            return DataEnvelope(CartDto())
        }

        override suspend fun getOrders() = PaginatedEnvelope<OrderDto>()

        override suspend fun getPoints() = DataEnvelope(
            PointsSummaryDto(balance = 1500, balanceValue = 150.0, pointValue = 0.1, pointsPerEgp = 1.0, minPointsToRedeem = 100)
        )
    }

    private val session = SessionManager(ApplicationProvider.getApplicationContext())
    private val repository = OrderRepositoryImpl(api, session)
    private val items = listOf(
        CartItem(productId = "4", productNameAr = "", productNameEn = "", price = 1200.0, qty = 1,
            imageUrl = "", brandAr = "", brandEn = "")
    )
    private val info = CheckoutInfo(name = "Mona", mobile = "01000000000", address = "Cairo")

    @Test
    fun `signed-in order replaces the server cart instead of adding to it`() = runBlocking {
        session.saveSession("token", AuthUser(1, "Mona", "m@gmail.com", ""))

        repository.applyPromo(" WHEEL-ABC234 ", items).getOrThrow()
        repository.placeOrder(info, items).getOrThrow()

        assertEquals(
            listOf("remove 7", "add 4x1", "promo WHEEL-ABC234", "remove 7", "add 4x1", "order"),
            calls
        )
    }

    @Test
    fun `a promo code can be taken off the server cart`() = runBlocking {
        session.saveSession("token", AuthUser(1, "Mona", "m@gmail.com", ""))

        repository.removePromo().getOrThrow()

        assertEquals(listOf("promo removed"), calls)
    }

    @Test
    fun `guest order sends the items inline`() = runBlocking {
        session.clear()

        repository.placeOrder(info, items).getOrThrow()

        assertEquals(listOf("guest order"), calls)
    }

    @Test
    fun `usePoints is sent only when the shopper asks for it`() = runBlocking {
        session.saveSession("token", AuthUser(1, "Mona", "m@gmail.com", ""))

        repository.placeOrder(info, items).getOrThrow()
        assertNull(lastOrder?.usePoints)

        repository.placeOrder(info.copy(usePoints = true), items).getOrThrow()
        assertEquals(true, lastOrder?.usePoints)
    }

    @Test
    fun `points are read for signed-in users only`() = runBlocking {
        session.clear()
        assertNull(repository.getPoints().getOrThrow())

        session.saveSession("token", AuthUser(1, "Mona", "m@gmail.com", ""))
        assertEquals(1500, repository.getPoints().getOrThrow()?.balance)
    }
}
