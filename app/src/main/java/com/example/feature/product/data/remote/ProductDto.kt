package com.example.feature.product.data.remote

import com.example.feature.product.domain.model.Product
import kotlinx.serialization.Serializable

@Serializable
data class ProductDto(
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
    fun toDomain(): Product = Product(
        id = id,
        nameAr = nameAr,
        nameEn = nameEn,
        brandAr = brandAr,
        brandEn = brandEn,
        categoryAr = categoryAr,
        categoryEn = categoryEn,
        price = price,
        rating = rating,
        reviewsCount = reviewsCount,
        skinTypeAr = skinTypeAr,
        skinTypeEn = skinTypeEn,
        skinConcernAr = skinConcernAr,
        skinConcernEn = skinConcernEn,
        imageUrl = imageUrl,
        descriptionAr = descriptionAr,
        descriptionEn = descriptionEn,
        ingredients = ingredients
    )
}

@Serializable
data class BrandDto(
    val nameAr: String,
    val nameEn: String,
    val logoUrl: String
)

@Serializable
data class CategoryDto(
    val nameAr: String,
    val nameEn: String,
    val imageUrl: String
)
