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
    val onSale: Boolean = false,
    val inStock: Boolean = false
)

/** What the shopper picked in the filter sheet; ids are the backend's. */
data class CatalogFilters(
    val categoryIds: Set<Int> = emptySet(),
    val brandIds: Set<Int> = emptySet(),
    val skinTypeIds: Set<Int> = emptySet(),
    val concernIds: Set<Int> = emptySet(),
    val minPrice: Int? = null,
    val maxPrice: Int? = null,
    val onSale: Boolean = false,
    val recommended: Boolean = false,
    val inStock: Boolean = false
) {
    val count: Int
        get() = categoryIds.size + brandIds.size + skinTypeIds.size + concernIds.size +
            listOf(minPrice != null || maxPrice != null, onSale, recommended, inStock).count { it }

    fun toQuery(page: Int, limit: Int, search: String?) = ProductQuery(
        page = page,
        limit = limit,
        searchQuery = search,
        categoryIds = categoryIds.toList(),
        brandIds = brandIds.toList(),
        skinTypeIds = skinTypeIds.toList(),
        skinConcernIds = concernIds.toList(),
        minPrice = minPrice?.toDouble(),
        maxPrice = maxPrice?.toDouble(),
        recommended = recommended,
        onSale = onSale,
        inStock = inStock
    )
}

/** A single page of products plus pagination metadata. */
data class ProductPage(
    val products: List<Product>,
    val currentPage: Int,
    val hasNextPage: Boolean,
    val total: Int = 0
)
