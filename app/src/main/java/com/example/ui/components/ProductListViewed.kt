package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.example.core.AnalyticsTracker
import com.example.feature.product.domain.model.Product

/** Reports the products a list is showing. The tracker drops the ones already reported. */
@Composable
fun ProductListViewed(listId: String, products: List<Product>, listName: String = listId) {
    LaunchedEffect(listId, products) {
        AnalyticsTracker.viewItemList(listId, listName, products.map { it.toAnalyticsItem() })
    }
}
