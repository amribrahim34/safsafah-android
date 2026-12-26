package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppLanguage
import com.example.ui.theme.*

private data class Trust(val icon: Int, val title: String, val description: String)

// The website's copy (locales/*/trust.json). 3-7 days is its delivery promise.
private fun trustItems() = listOf(
    Trust(
        R.drawable.ic_check_circle,
        AppLanguage.text("من تجار موثوقين", "From trusted merchants"),
        AppLanguage.text(
            "تجار جرّبناهم كثيرًا ونعرف أن منتجاتهم أصلية.",
            "Merchants we have bought from many times and know sell original products."
        )
    ),
    Trust(
        R.drawable.ic_cash,
        AppLanguage.text("الدفع عند الاستلام", "Cash on delivery"),
        AppLanguage.text("ادفعي نقدًا للمندوب عند وصول طلبكِ.", "Pay the courier in cash when your order arrives.")
    ),
    Trust(
        R.drawable.ic_return,
        AppLanguage.text("إرجاع خلال 14 يومًا", "14-day returns"),
        AppLanguage.text("للمنتجات غير المفتوحة في عبوتها الأصلية المختومة.", "For unopened products in sealed packaging.")
    ),
    Trust(
        R.drawable.ic_truck,
        AppLanguage.text("توصيل لكل أنحاء مصر", "Delivery across Egypt"),
        AppLanguage.text("يصلكِ خلال 3 إلى 7 أيام.", "Arrives in 3 to 7 days.")
    )
)

/** Four reassurances, two by two, each a large icon over its promise. [compact] leaves out the small print. */
@Composable
fun TrustStrip(modifier: Modifier = Modifier, compact: Boolean = false) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        trustItems().chunked(2).forEach { pair ->
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { item ->
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(16.dp))
                            .background(PrimaryLight)
                            .padding(horizontal = 10.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(Modifier.size(56.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                            Icon(painterResource(item.icon), null, tint = Primary, modifier = Modifier.size(30.dp))
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            item.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Ink,
                            textAlign = TextAlign.Center
                        )
                        if (!compact) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                item.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}
