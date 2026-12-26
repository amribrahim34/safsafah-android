package com.example.feature.giftbox

import android.content.Context
import androidx.core.content.edit
import com.example.core.Telemetry
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import retrofit2.HttpException
import java.util.UUID

/** The gift boxes in the cart, saved so the cards the shopper wrote survive closing the app. */
class GiftCartStore(context: Context, private val api: BoxApi) {

    private val prefs = context.applicationContext.getSharedPreferences("safsafah_gift_cart", Context.MODE_PRIVATE)
    private val adapter = Moshi.Builder().build()
        .adapter<List<GiftLine>>(Types.newParameterizedType(List::class.java, GiftLine::class.java))

    private val _lines = MutableStateFlow(read())
    val lines: StateFlow<List<GiftLine>> = _lines.asStateFlow()

    fun add(box: GiftBox, card: BoxCard) =
        save { it.oneDestination(card) + GiftLine(UUID.randomUUID().toString(), box, card) }

    fun update(key: String, card: BoxCard) =
        save { lines -> lines.oneDestination(card).map { if (it.key == key) it.copy(card = card) else it } }

    fun remove(key: String) = save { lines -> lines.filterNot { it.key == key } }

    fun clear() = save { emptyList() }

    /** Takes today's price and stock for every box in the cart; a box no longer sold is marked so. */
    suspend fun refresh() {
        _lines.value.map { it.box.slug }.distinct().forEach { slug ->
            val fresh = try {
                api.getBox(slug).data
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                if (e.code() == 404) null else return@forEach
            } catch (e: Exception) {
                Telemetry.captureError(e, "gift_refresh")
                return@forEach
            }
            save { lines ->
                lines.map {
                    if (it.box.slug != slug) it
                    else it.copy(box = fresh ?: it.box.copy(available = false))
                }
            }
        }
    }

    /** All boxes of an order travel to one address, so the newest choice applies to every box. */
    private fun List<GiftLine>.oneDestination(card: BoxCard) = map {
        it.copy(card = it.card.copy(shipsToRecipient = card.shipsToRecipient, recipientPhone = card.recipientPhone))
    }

    private fun save(change: (List<GiftLine>) -> List<GiftLine>) {
        _lines.update(change)
        prefs.edit { putString(KEY, adapter.toJson(_lines.value)) }
    }

    private fun read(): List<GiftLine> =
        runCatching { prefs.getString(KEY, null)?.let(adapter::fromJson) }.getOrNull().orEmpty()

    private companion object {
        const val KEY = "lines"
    }
}
