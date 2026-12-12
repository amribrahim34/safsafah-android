package com.example.feature.product.domain.model

/** Server-side product query parameters. */
data class ProductQuery(
    val page: Int = 1,
    val limit: Int = 12,
    val searchQuery: String? = null,
    val categoryIds: List<Int> = emptyList(),
    val brandIds: List<Int> = emptyList(),
    val skinTypeIds: List<Int> = emptyList(),
    val skinConcernIds: List<Int> = emptyList(),
    val activeIngredientIds: List<Int> = emptyList(),
    val minPrice: Double? = null,
    val maxPrice: Double? = null,
    val recommended: Boolean = false,
    val onSale: Boolean = false
)

/** A single page of products plus pagination metadata. */
data class ProductPage(
    val products: List<Product>,
    val currentPage: Int,
    val hasNextPage: Boolean,
    val total: Int = 0
)
