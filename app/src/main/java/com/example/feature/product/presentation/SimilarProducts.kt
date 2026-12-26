package com.example.feature.product.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.feature.product.domain.model.Product
import com.example.ui.components.CardActions
import com.example.ui.components.ProductCard
import com.example.ui.theme.Primary

/** The row of related products under a product. Shows nothing until, and unless, some arrive. */
@Composable
fun SimilarProducts(
    productId: String,
    load: suspend (String) -> List<Product>,
    favoriteIds: Set<String>,
    actions: CardActions
) {
    val products by produceState(emptyList<Product>(), productId) { value = load(productId) }
    if (products.isEmpty()) return
    Spacer(Modifier.height(20.dp))
    Text(
        AppLanguage.text("منتجات مشابهة", "Similar products"),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = Primary
    )
    Spacer(Modifier.height(8.dp))
    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(products, key = { it.id }) { product ->
            ProductCard(product, product.id in favoriteIds, actions, Modifier.width(168.dp))
        }
    }
}
