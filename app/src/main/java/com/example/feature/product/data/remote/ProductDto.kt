package com.example.feature.product.data.remote

import com.example.feature.product.domain.model.Brand
import com.example.feature.product.domain.model.Category
import com.example.feature.product.domain.model.FilterOption
import com.example.feature.product.domain.model.Product
import com.squareup.moshi.JsonClass
import kotlin.math.roundToInt

@JsonClass(generateAdapter = true)
data class ProductDto(
    val id: Int,
    val nameAr: String? = null,
    val nameEn: String? = null,
    val descriptionAr: String? = null,
    val descriptionEn: String? = null,
    val categories: List<CategoryDto> = emptyList(),
    val brand: BrandDto? = null,
    val activeIngredients: List<NamedRefDto> = emptyList(),
    val skinTypes: List<NamedRefDto> = emptyList(),
    val skinConcerns: List<NamedRefDto> = emptyList(),
    // Hair/skin split: "skin" | "hair" | "body". skinTypes/skinConcerns hold skin values only;
    // hair products carry theirs in hairTypes/hairConcerns. Absent on older API responses.
    val productType: String? = null,
    val hairTypes: List<NamedRefDto> = emptyList(),
    val hairConcerns: List<NamedRefDto> = emptyList(),
    val brandId: Int? = null,
    val price: Double = 0.0,
    val originalPrice: Double? = null,
    val discountPercentage: Double? = null,
    val inStock: Boolean = true,
    val finalPrice: Double? = null,
    val image: String? = null,
    val sku: String? = null,
    val rating: Double = 0.0,
    val isInWishlist: Boolean = false,
    val isRecommended: Boolean = false,
    val ratingCount: Int = 0
) {
    fun toDomain(): Product {
        val effectivePrice = finalPrice ?: price
        return Product(
            id = id.toString(),
            nameAr = nameAr.orEmpty(),
            nameEn = nameEn.orEmpty(),
            brandAr = brand?.nameAr.orEmpty(),
            brandEn = brand?.nameEn.orEmpty(),
            categoryAr = categories.firstOrNull()?.nameAr.orEmpty(),
            categoryEn = categories.firstOrNull()?.nameEn.orEmpty(),
            price = effectivePrice,
            rating = rating,
            reviewsCount = ratingCount,
            skinTypeAr = skinTypes.joinToString(" · ") { it.nameAr.orEmpty() },
            skinTypeEn = skinTypes.joinToString(" · ") { it.nameEn.orEmpty() },
            skinConcernAr = skinConcerns.joinToString(" · ") { it.nameAr.orEmpty() },
            skinConcernEn = skinConcerns.joinToString(" · ") { it.nameEn.orEmpty() },
            productType = productType,
            hairTypeAr = hairTypes.joinToString(" · ") { it.nameAr.orEmpty() },
            hairTypeEn = hairTypes.joinToString(" · ") { it.nameEn.orEmpty() },
            hairConcernAr = hairConcerns.joinToString(" · ") { it.nameAr.orEmpty() },
            hairConcernEn = hairConcerns.joinToString(" · ") { it.nameEn.orEmpty() },
            imageUrl = image.orEmpty(),
            descriptionAr = descriptionAr.stripHtml(),
            descriptionEn = descriptionEn.stripHtml(),
            ingredients = activeIngredients.mapNotNull { it.nameEn ?: it.nameAr },
            brandId = brandId ?: brand?.id,
            categoryIds = categories.map { it.id },
            originalPrice = originalPrice ?: effectivePrice,
            discountPercentage = discountPercentage?.roundToInt(),
            inStock = inStock,
            isRecommended = isRecommended,
            isInWishlist = isInWishlist
        )
    }
}

@JsonClass(generateAdapter = true)
data class CategoryDto(
    val id: Int = 0,
    val nameAr: String? = null,
    val nameEn: String? = null,
    val image: String? = null,
    val children: List<CategoryDto> = emptyList()
) {
    fun toDomain(): Category = Category(
        id = id,
        nameAr = nameAr.orEmpty(),
        nameEn = nameEn.orEmpty(),
        imageUrl = image.orEmpty()
    )
}

@JsonClass(generateAdapter = true)
data class BrandDto(
    val id: Int = 0,
    val nameAr: String? = null,
    val nameEn: String? = null,
    val logo: String? = null
) {
    fun toDomain(): Brand = Brand(
        id = id,
        nameAr = nameAr.orEmpty(),
        nameEn = nameEn.orEmpty(),
        logoUrl = logo.orEmpty()
    )
}

/** Bilingual id + name reference (App-namespace resources use camelCase keys). */
@JsonClass(generateAdapter = true)
data class NamedRefDto(
    val id: Int = 0,
    val nameAr: String? = null,
    val nameEn: String? = null
) {
    fun toFilterOption(): FilterOption = FilterOption(id, nameAr.orEmpty(), nameEn.orEmpty())
}

/** Strips HTML tags / common entities from rich-text descriptions for plain display. */
internal fun String?.stripHtml(): String {
    if (this.isNullOrBlank()) return ""
    return this
        .replace(Regex("<[^>]*>"), " ")
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace(Regex("\\s+"), " ")
        .trim()
}
