package com.example.feature.product.data.remote

import com.example.feature.product.domain.model.Brand
import com.example.feature.product.domain.model.Category
import com.example.feature.product.domain.model.Faq
import com.example.feature.product.domain.model.FilterOption
import com.example.feature.product.domain.model.Product
import com.example.feature.product.domain.model.ProductMedia
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import kotlin.math.roundToInt

@JsonClass(generateAdapter = true)
data class ProductDto(
    val id: Int,
    val nameAr: String? = null,
    val nameEn: String? = null,
    val slugAr: String? = null,
    val slugEn: String? = null,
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
    val ratingCount: Int = 0,
    // Gallery: ordered media (details only), plain image list (lists + details) and an optional video.
    val images: List<String?> = emptyList(),
    val media: List<ProductMediaDto> = emptyList(),
    @Json(name = "video_url") val videoUrl: String? = null,
    val faqsAr: List<FaqDto>? = null,
    val faqsEn: List<FaqDto>? = null
) {
    /** Same order of preference as the website's getProductMedia: media, then images, then image. */
    private fun toMedia(): List<ProductMedia> {
        val fromMedia = media.mapNotNull { item ->
            val url = item.url?.trim().orEmpty()
            if (url.isEmpty()) null
            else ProductMedia(
                type = if (item.type == "video") ProductMedia.VIDEO else ProductMedia.IMAGE,
                url = url,
                thumbnail = item.thumbnail?.trim()?.ifEmpty { null }
            )
        }
        val base = fromMedia.ifEmpty {
            images.mapNotNull { it?.trim()?.ifEmpty { null } }.map { ProductMedia(ProductMedia.IMAGE, it) }
        }.ifEmpty {
            listOfNotNull(image?.trim()?.ifEmpty { null }).map { ProductMedia(ProductMedia.IMAGE, it) }
        }
        val video = videoUrl?.trim()?.ifEmpty { null }
        if (video == null || base.any { it.url == video }) return base
        val isYouTube = Regex("^(https?:)?//(www\\.|m\\.)?(youtube\\.com|youtu\\.be|youtube-nocookie\\.com)/", RegexOption.IGNORE_CASE)
            .containsMatchIn(video)
        return base + ProductMedia(if (isYouTube) ProductMedia.YOUTUBE else ProductMedia.VIDEO, video)
    }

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
            descriptionAr = descriptionAr.orEmpty(),
            descriptionEn = descriptionEn.orEmpty(),
            faqsAr = faqsAr.orEmpty().mapNotNull { it.toDomain() },
            faqsEn = faqsEn.orEmpty().mapNotNull { it.toDomain() },
            ingredients = activeIngredients.mapNotNull { it.nameEn ?: it.nameAr },
            ingredientsAr = activeIngredients.mapNotNull { it.nameAr ?: it.nameEn },
            brandId = brandId ?: brand?.id,
            categoryIds = categories.map { it.id },
            originalPrice = originalPrice ?: effectivePrice,
            discountPercentage = discountPercentage?.roundToInt(),
            inStock = inStock,
            isRecommended = isRecommended,
            isInWishlist = isInWishlist,
            media = toMedia(),
            slugAr = slugAr.orEmpty(),
            slugEn = slugEn.orEmpty(),
            sku = sku.orEmpty()
        )
    }
}

@JsonClass(generateAdapter = true)
data class ProductMediaDto(
    val type: String? = null,
    val url: String? = null,
    val thumbnail: String? = null
)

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
        imageUrl = image.orEmpty(),
        children = children.map { it.toDomain() }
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

@JsonClass(generateAdapter = true)
data class FaqDto(val question: String? = null, val answer: String? = null) {
    /** Null unless both halves were filled in. */
    fun toDomain(): Faq? =
        if (question.isNullOrBlank() || answer.isNullOrBlank()) null else Faq(question.trim(), answer.trim())
}
