package com.example.feature.product.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.feature.product.domain.model.Product
import com.example.ui.theme.Ink
import com.example.ui.theme.PrimaryDark
import com.example.ui.theme.PrimaryLight

/** A heading for each thing the product is for or made of, over a row of pills that swipes sideways. */
@Composable
internal fun ProductTraits(product: Product, isArabic: Boolean) {
    fun text(ar: String, en: String) = if (isArabic) ar else en
    // Several values arrive as one "a · b" line.
    fun split(line: String) = line.split(" · ").filter { it.isNotBlank() }

    val rows = listOf(
        text("أنواع البشرة", "Skin types") to split(product.skinType(isArabic)),
        text("مشاكل البشرة", "Skin concerns") to split(product.skinConcern(isArabic)),
        text("أنواع الشعر", "Hair types") to split(product.hairType(isArabic)),
        text("مشاكل الشعر", "Hair concerns") to split(product.hairConcern(isArabic)),
        text("المواد الفعالة", "Active ingredients") to product.ingredients(isArabic)
    ).filter { it.second.isNotEmpty() }

    Column(Modifier.fillMaxWidth().testTag("product_traits"), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        rows.forEach { (title, values) ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Ink)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(values) { value ->
                        Surface(shape = CircleShape, color = PrimaryLight) {
                            Text(
                                value,
                                Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                style = MaterialTheme.typography.labelLarge,
                                color = PrimaryDark
                            )
                        }
                    }
                }
            }
        }
    }
}
