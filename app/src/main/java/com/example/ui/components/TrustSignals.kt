package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.AppLanguage
import com.example.ui.theme.*

private data class Trust(val icon: Int, val title: String, val description: String)

// The website's copy (locales/*/trust.json). 3-7 days is its delivery promise.
private fun trustItems() = listOf(
    Trust(
        R.drawable.ic_check_circle,
        AppLanguage.text("من الوكيل المعتمد في مصر فقط", "Official Egyptian distributors only"),
        AppLanguage.text(
            "نشتري كل ماركة من الوكيل الذي يعلنه موقعها الرسمي لمصر.",
            "We buy each brand from the distributor it lists for Egypt."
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

/** The home page's 2x2 reassurance cards. */
@Composable
fun TrustStrip(modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        trustItems().chunked(2).forEachIndexed { row, pair ->
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEachIndexed { column, item ->
                    val first = row == 0 && column == 0
                    Surface(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        shape = RoundedCornerShape(16.dp),
                        color = if (first) PrimaryLight else Color.White,
                        border = BorderStroke(1.dp, if (first) Primary.copy(alpha = 0.25f) else Divider),
                        shadowElevation = 1.dp
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Icon(painterResource(item.icon), null, tint = Primary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.height(6.dp))
                            Text(item.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text(
                                item.description,
                                style = MaterialTheme.typography.labelSmall.copy(lineHeight = 17.sp),
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

/** The compact list shown on the product page. */
@Composable
fun TrustList(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Divider)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            trustItems().take(3).forEach { item ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.CheckCircle, null, tint = Primary, modifier = Modifier.size(18.dp))
                    Text(item.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
