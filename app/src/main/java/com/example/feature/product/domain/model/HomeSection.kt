package com.example.feature.product.domain.model

/**
 * One of the home page's curated product rows, as the backend serves it (`GET home/sections`).
 * The backend owns which sections exist, their order, titles and the category or brand behind them.
 */
data class HomeSection(
    val key: String,
    val titleAr: String,
    val titleEn: String,
    val categoryIds: Set<Int>,
    val brandIds: Set<Int>,
    val products: List<Product>
) {
    fun title(isArabic: Boolean): String = if (isArabic) titleAr else titleEn

    /** The catalog filters that list everything in this section ("View all"). */
    val filters: CatalogFilters get() = CatalogFilters(categoryIds = categoryIds, brandIds = brandIds)
}
