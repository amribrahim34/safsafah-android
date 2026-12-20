package com.example.feature.product.data.remote

import com.example.feature.product.domain.model.AppSettings
import com.example.feature.product.domain.model.FilterOption
import com.example.feature.product.domain.model.HomeSection
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class SettingsDto(
    val facebook: String? = null,
    val instagram: String? = null,
    val tiktok: String? = null,
    val whatsApp: String? = null,
    val email: String? = null,
    val mobile: String? = null
) {
    fun toDomain(): AppSettings = AppSettings(
        facebook = facebook,
        instagram = instagram,
        tiktok = tiktok,
        whatsApp = whatsApp,
        email = email,
        mobile = mobile
    )
}

/**
 * Skin-type / skin-concern filter options. These come from the Admin-namespace
 * resources, which serialize names as snake_case.
 */
@JsonClass(generateAdapter = true)
data class SkinAttributeDto(
    val id: Int = 0,
    @Json(name = "name_ar") val nameAr: String? = null,
    @Json(name = "name_en") val nameEn: String? = null
) {
    fun toFilterOption(): FilterOption = FilterOption(id, nameAr.orEmpty(), nameEn.orEmpty())
}

/** A curated home section: its filters and its first products. */
@JsonClass(generateAdapter = true)
data class HomeSectionDto(
    val key: String = "",
    val titleAr: String? = null,
    val titleEn: String? = null,
    val categoryIds: List<Int> = emptyList(),
    val brandIds: List<Int> = emptyList(),
    val products: List<ProductDto> = emptyList()
) {
    fun toDomain(): HomeSection = HomeSection(
        key = key,
        titleAr = titleAr.orEmpty(),
        titleEn = titleEn.orEmpty(),
        categoryIds = categoryIds.toSet(),
        brandIds = brandIds.toSet(),
        products = products.map { it.toDomain() }
    )
}
