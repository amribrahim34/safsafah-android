package com.example.ui

import com.posthog.android.replay.PostHogMaskModifier.postHogMask
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.AppLanguage
import com.example.core.formatPrice
import com.example.feature.cart.domain.model.Order
import com.example.ui.theme.*

private fun statusLabel(status: String): String = when (status.uppercase()) {
    "PENDING" -> AppLanguage.text("في انتظار التأكيد", "Waiting for confirmation")
    "CONFIRMED" -> AppLanguage.text("تم التأكيد", "Confirmed")
    "PROCESSING" -> AppLanguage.text("بيتجهّز", "Being prepared")
    "SHIPPED" -> AppLanguage.text("في الطريق ليكي", "On its way")
    "COMPLETED" -> AppLanguage.text("تم التوصيل", "Delivered")
    "CANCELED" -> AppLanguage.text("ملغي", "Canceled")
    "REFUNDED" -> AppLanguage.text("تم رد المبلغ", "Refunded")
    "FAILED" -> AppLanguage.text("لم يكتمل", "Failed")
    "ON_HOLD" -> AppLanguage.text("متوقف مؤقتاً", "On hold")
    else -> status
}

/** The signed-in shopper's orders, newest first. A card opens to show what was in it. */
@Composable
fun OrdersScreen(load: suspend () -> Result<List<Order>>, onShop: () -> Unit, modifier: Modifier = Modifier) {
    var attempt by remember { mutableIntStateOf(0) }
    val result by produceState<Result<List<Order>>?>(null, attempt) {
        value = null
        value = load()
    }
    var openId by remember { mutableStateOf<Int?>(null) }
    val current = result
    val orders = current?.getOrNull()

    Box(modifier.fillMaxSize().background(SectionBg).testTag("orders_screen")) {
        when {
            current == null -> CircularProgressIndicator(Modifier.align(Alignment.Center))
            orders == null -> Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(AppLanguage.text("معرفناش نحمّل طلباتك.", "We couldn't load your orders."), color = TextSecondary)
                Spacer(Modifier.height(12.dp))
                Button(onClick = { attempt++ }) { Text(AppLanguage.text("إعادة المحاولة", "Retry")) }
            }
            orders.isEmpty() -> Column(Modifier.align(Alignment.Center).padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(AppLanguage.text("لسه ما عملتيش طلبات.", "You haven't ordered yet."), color = TextSecondary, textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                Button(onClick = onShop) { Text(AppLanguage.text("ابدئي التسوق", "Start shopping")) }
            }
            else -> LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(orders, key = { it.id }) { order ->
                    Surface(
                        onClick = { openId = if (openId == order.id) null else order.id },
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        shadowElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth().testTag("order_${order.id}")
                    ) {
                        Column(Modifier.animateContentSize().padding(16.dp).postHogMask()) {
                            Row {
                                Text(
                                    AppLanguage.text("طلب رقم ${order.id}", "Order #${order.id}"),
                                    Modifier.weight(1f), fontWeight = FontWeight.ExtraBold, color = Ink
                                )
                                Text(formatPrice(order.total), fontWeight = FontWeight.Bold, color = Primary)
                            }
                            Text(statusLabel(order.status), fontWeight = FontWeight.SemiBold)
                            Text(order.createdAt.take(10), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            if (openId == order.id) order.lines.forEach { line ->
                                Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    AsyncImage(line.imageUrl, null, Modifier.size(48.dp), contentScale = ContentScale.Fit)
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        line.productName(AppLanguage.isArabic),
                                        Modifier.weight(1f), style = MaterialTheme.typography.bodySmall
                                    )
                                    Text("×${line.quantity}", color = TextSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
