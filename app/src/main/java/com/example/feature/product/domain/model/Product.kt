package com.example.feature.product.domain.model

import com.example.core.AnalyticsTracker
import kotlinx.serialization.Serializable

@Serializable
data class Faq(val question: String, val answer: String)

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
    val ingredientsAr: List<String> = emptyList(),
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
    val hairConcernEn: String = "",
    /** All gallery items (images and videos) in display order; may be empty on old responses. */
    val media: List<ProductMedia> = emptyList(),
    /** The website's address for the product page, per language; empty on older API responses. */
    val slugAr: String = "",
    val slugEn: String = "",
    val sku: String = "",
    /** Questions shoppers ask about this product; only the product page's response carries them. */
    val faqsAr: List<Faq> = emptyList(),
    val faqsEn: List<Faq> = emptyList()
) {
    /** The gallery to show: [media], or the main image when the API sent none. */
    fun gallery(): List<ProductMedia> =
        media.ifEmpty { listOfNotNull(imageUrl.ifBlank { null }).map { ProductMedia(ProductMedia.IMAGE, it) } }

    fun name(isArabic: Boolean): String = if (isArabic) nameAr else nameEn
    fun brand(isArabic: Boolean): String = if (isArabic) brandAr else brandEn
    fun category(isArabic: Boolean): String = if (isArabic) categoryAr else categoryEn
    fun skinType(isArabic: Boolean): String = if (isArabic) skinTypeAr else skinTypeEn
    fun skinConcern(isArabic: Boolean): String = if (isArabic) skinConcernAr else skinConcernEn
    fun hairType(isArabic: Boolean): String = if (isArabic) hairTypeAr else hairTypeEn
    fun hairConcern(isArabic: Boolean): String = if (isArabic) hairConcernAr else hairConcernEn
    /** The slug in the shopper's language, or the other one, or the id when the API sent none. */
    fun slug(isArabic: Boolean): String =
        (if (isArabic) slugAr.ifBlank { slugEn } else slugEn.ifBlank { slugAr }).ifBlank { id }
    fun description(isArabic: Boolean): String = if (isArabic) descriptionAr else descriptionEn

    fun ingredients(isArabic: Boolean): List<String> = if (isArabic) ingredientsAr.ifEmpty { ingredients } else ingredients
    fun faqs(isArabic: Boolean): List<Faq> = if (isArabic) faqsAr else faqsEn

    /** True when the effective price is below the original (a discount is active). */
    val hasDiscount: Boolean get() = originalPrice > price

    fun toAnalyticsItem(quantity: Int = 1) =
        AnalyticsTracker.Item(
            AnalyticsTracker.itemId(id, sku), nameEn.ifBlank { nameAr }, brandEn.ifBlank { brandAr }, price, quantity
        )
}

/** One product gallery item: an image, a direct video file, or a YouTube link. */
@Serializable
data class ProductMedia(
    val type: String,
    val url: String,
    val thumbnail: String? = null
) {
    val isImage: Boolean get() = type == IMAGE
    val isVideo: Boolean get() = type == VIDEO
    val isYouTube: Boolean get() = type == YOUTUBE

    companion object {
        const val IMAGE = "image"
        const val VIDEO = "video"
        const val YOUTUBE = "youtube"
    }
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
    val imageUrl: String,
    val children: List<Category> = emptyList()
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
