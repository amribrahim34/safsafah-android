package com.example.feature.giftbox

import com.example.core.AnalyticsTracker
import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Path
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

// Gift boxes as GET boxes sends them. Prices are the server's; the app only adds them up for display.

@JsonClass(generateAdapter = true)
data class BoxNamed(val id: Int = 0, val nameAr: String? = null, val nameEn: String? = null, val logo: String? = null) {
    fun name(isArabic: Boolean): String = pick(isArabic, nameAr, nameEn)
}

@JsonClass(generateAdapter = true)
data class BoxProduct(
    val id: Int = 0,
    val sku: String? = null,
    val nameAr: String? = null,
    val nameEn: String? = null,
    val price: Double = 0.0,
    val finalPrice: Double? = null,
    val image: String? = null
) {
    fun name(isArabic: Boolean): String = pick(isArabic, nameAr, nameEn)
}

@JsonClass(generateAdapter = true)
data class BoxItem(val quantity: Int = 1, val product: BoxProduct = BoxProduct())

@JsonClass(generateAdapter = true)
data class GiftBox(
    val id: Int = 0,
    val slug: String = "",
    val nameAr: String? = null,
    val nameEn: String? = null,
    val descriptionAr: String? = null,
    val descriptionEn: String? = null,
    val brand: BoxNamed? = null,
    val skinType: BoxNamed? = null,
    val image: String? = null,
    val productsTotal: Double = 0.0,
    val packagingPrice: Double = 0.0,
    val price: Double = 0.0,
    val available: Boolean = true,
    val items: List<BoxItem> = emptyList()
) {
    fun name(isArabic: Boolean): String = pick(isArabic, nameAr, nameEn)
    fun description(isArabic: Boolean): String = pick(isArabic, descriptionAr, descriptionEn)

    /** The box's products as analytics items. Packaging is not a product and is never sent. */
    fun analyticsItems(): List<AnalyticsTracker.Item> = items.map { (quantity, product) ->
        AnalyticsTracker.Item(
            AnalyticsTracker.itemId(product.id.toString(), product.sku.orEmpty()),
            product.name(isArabic = false),
            brand?.name(isArabic = false).orEmpty(),
            product.finalPrice ?: product.price,
            quantity
        )
    }
}

private fun pick(isArabic: Boolean, ar: String?, en: String?): String =
    (if (isArabic) ar ?: en else en?.ifBlank { null } ?: ar).orEmpty()

@JsonClass(generateAdapter = true)
data class BoxMeta(
    val minLeadDays: Int = 10,
    /** Y-m-d, the soonest day a gift can be asked for. */
    val earliestDate: String = "",
    /** Where to send the transfer for an order shipped to the recipient; null hides that choice. */
    val prepayDetails: String? = null
)

@JsonClass(generateAdapter = true)
data class BoxListResponse(val data: List<GiftBox> = emptyList(), val meta: BoxMeta = BoxMeta())

@JsonClass(generateAdapter = true)
data class BoxResponse(val data: GiftBox, val meta: BoxMeta = BoxMeta())

interface BoxApi {
    @GET("boxes")
    suspend fun getBoxes(): BoxListResponse

    @GET("boxes/{slug}")
    suspend fun getBox(@Path("slug") slug: String): BoxResponse
}

/** The card and delivery choice of one box. */
@JsonClass(generateAdapter = true)
data class BoxCard(
    val cardFrom: String = "",
    val cardTo: String = "",
    val cardMessage: String = "",
    /** Y-m-d */
    val neededBy: String = "",
    val shipsToRecipient: Boolean = false,
    val recipientPhone: String? = null
)

/** A box waiting in the cart. It is kept on the phone and sent with the order. */
@JsonClass(generateAdapter = true)
data class GiftLine(val key: String, val box: GiftBox, val card: BoxCard)

const val CARD_NAME_MAX = 40
const val CARD_MESSAGE_MAX = 150

/** From November to 7 January the soonest delivery still makes Christmas, and the art says so. */
fun isChristmasSeason(soonest: String): Boolean {
    val monthDay = soonest.drop(5)
    return monthDay.isNotEmpty() && (monthDay >= "11-01" || monthDay <= "01-07")
}

private fun utcDayFormat() = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }

/** Y-m-d to UTC midnight millis, the unit Material's date picker speaks; null if unreadable. */
fun dayToMillis(day: String): Long? = runCatching { utcDayFormat().parse(day)?.time }.getOrNull()

fun millisToDay(millis: Long): String = utcDayFormat().format(java.util.Date(millis))
