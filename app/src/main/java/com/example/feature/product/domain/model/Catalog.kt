package com.example.feature.product.domain.model

import kotlinx.serialization.Serializable

/** Aggregated content for the Home screen returned by `GET /home`. */
@Serializable
data class HomeContent(
    val categories: List<Category> = emptyList(),
    val brands: List<Brand> = emptyList(),
    val featuredProducts: List<Product> = emptyList(),
    val newArrivals: List<Product> = emptyList()
)

/** The full set of selectable filter options (loaded once from the backend). */
@Serializable
data class FilterOptions(
    val categories: List<Category> = emptyList(),
    val brands: List<Brand> = emptyList(),
    val skinTypes: List<FilterOption> = emptyList(),
    val skinConcerns: List<FilterOption> = emptyList(),
    /** Empty until the backend's hair migration has run (or on an older backend). */
    val hairTypes: List<FilterOption> = emptyList(),
    val hairConcerns: List<FilterOption> = emptyList(),
    val activeIngredients: List<FilterOption> = emptyList()
)

/** Store contact / social settings from `GET /settings`. */
@Serializable
data class AppSettings(
    val facebook: String? = null,
    val instagram: String? = null,
    val tiktok: String? = null,
    val whatsApp: String? = null,
    val email: String? = null,
    val mobile: String? = null
)
