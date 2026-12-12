package com.example.feature.product.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class Product(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val brandAr: String,
    val brandEn: String,
    val categoryAr: String,
    val categoryEn: String,
    val price: Double,
    val rating: Double,
    val reviewsCount: Int,
    val skinTypeAr: String,
    val skinTypeEn: String,
    val skinConcernAr: String,
    val skinConcernEn: String,
    val imageUrl: String,
    val descriptionAr: String,
    val descriptionEn: String,
    val ingredients: List<String> = emptyList(),
    // --- Backend-backed catalog fields ---
    val brandId: Int? = null,
    val categoryIds: List<Int> = emptyList(),
    val originalPrice: Double = price,
    val discountPercentage: Int? = null,
    val isRecommended: Boolean = false,
    val isInWishlist: Boolean = false,
    val inStock: Boolean = true,
    // --- Hair/skin split ("skin" | "hair" | "body"; null on older API responses) ---
    val productType: String? = null,
    val hairTypeAr: String = "",
    val hairTypeEn: String = "",
    val hairConcernAr: String = "",
    val hairConcernEn: String = ""
) {
    fun name(isArabic: Boolean): String = if (isArabic) nameAr else nameEn
    fun brand(isArabic: Boolean): String = if (isArabic) brandAr else brandEn
    fun category(isArabic: Boolean): String = if (isArabic) categoryAr else categoryEn
    fun skinType(isArabic: Boolean): String = if (isArabic) skinTypeAr else skinTypeEn
    fun skinConcern(isArabic: Boolean): String = if (isArabic) skinConcernAr else skinConcernEn
    fun hairType(isArabic: Boolean): String = if (isArabic) hairTypeAr else hairTypeEn
    fun hairConcern(isArabic: Boolean): String = if (isArabic) hairConcernAr else hairConcernEn
    fun description(isArabic: Boolean): String = if (isArabic) descriptionAr else descriptionEn

    /** True when the effective price is below the original (a discount is active). */
    val hasDiscount: Boolean get() = originalPrice > price

    fun toAnalyticsItem(quantity: Int = 1) =
        com.example.core.Analytics.Item(id, nameEn.ifBlank { nameAr }, brandEn.ifBlank { brandAr }, price, quantity)
}

@Serializable
data class Brand(
    val id: Int = 0,
    val nameAr: String,
    val nameEn: String,
    val logoUrl: String
) {
    fun name(isArabic: Boolean): String = if (isArabic) nameAr else nameEn
}

@Serializable
data class Category(
    val id: Int = 0,
    val nameAr: String,
    val nameEn: String,
    val imageUrl: String
) {
    fun name(isArabic: Boolean): String = if (isArabic) nameAr else nameEn
}

/**
 * Generic id + bilingual-name option used by the filter sheet and beauty profile
 * (skin types, skin concerns, hair types, hair concerns, active ingredients).
 */
@Serializable
data class FilterOption(
    val id: Int,
    val nameAr: String,
    val nameEn: String
) {
    fun name(isArabic: Boolean): String = if (isArabic) nameAr else nameEn
}
