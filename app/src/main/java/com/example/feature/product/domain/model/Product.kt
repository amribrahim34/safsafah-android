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
    val ingredients: List<String> = emptyList()
) {
    fun name(isArabic: Boolean): String = if (isArabic) nameAr else nameEn
    fun brand(isArabic: Boolean): String = if (isArabic) brandAr else brandEn
    fun category(isArabic: Boolean): String = if (isArabic) categoryAr else categoryEn
    fun skinType(isArabic: Boolean): String = if (isArabic) skinTypeAr else skinTypeEn
    fun skinConcern(isArabic: Boolean): String = if (isArabic) skinConcernAr else skinConcernEn
    fun description(isArabic: Boolean): String = if (isArabic) descriptionAr else descriptionEn
}

@Serializable
data class Brand(
    val nameAr: String,
    val nameEn: String,
    val logoUrl: String
) {
    fun name(isArabic: Boolean): String = if (isArabic) nameAr else nameEn
}

@Serializable
data class Category(
    val nameAr: String,
    val nameEn: String,
    val imageUrl: String
) {
    fun name(isArabic: Boolean): String = if (isArabic) nameAr else nameEn
}
