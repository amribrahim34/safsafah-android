package com.example.feature.product.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.feature.product.domain.model.Faq
import com.example.ui.theme.Divider
import com.example.ui.theme.Ink
import com.example.ui.theme.Primary
import com.example.ui.theme.TextSecondary

/** Common questions; a tap on one opens its answer. */
@Composable
internal fun ProductFaqs(faqs: List<Faq>, isArabic: Boolean) {
    if (faqs.isEmpty()) return
    Column(Modifier.padding(top = 20.dp).testTag("product_faqs"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            if (isArabic) "الأسئلة الشائعة" else "FAQs",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Primary
        )
        faqs.forEach { faq ->
            var open by rememberSaveable(faq.question) { mutableStateOf(false) }
            Surface(shape = RoundedCornerShape(14.dp), color = Color.White, border = BorderStroke(1.dp, Divider)) {
                Column(Modifier.fillMaxWidth().clickable { open = !open }.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            faq.question,
                            Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Ink
                        )
                        Icon(Icons.Default.KeyboardArrowDown, null, Modifier.rotate(if (open) 180f else 0f), tint = Primary)
                    }
                    AnimatedVisibility(open) {
                        Text(
                            faq.answer,
                            Modifier.padding(top = 8.dp),
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}
