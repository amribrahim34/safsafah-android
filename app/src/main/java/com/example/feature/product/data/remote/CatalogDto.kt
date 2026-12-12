package com.example.feature.product.data.remote

import com.example.feature.product.domain.model.AppSettings
import com.example.feature.product.domain.model.FilterOption
import com.example.feature.product.domain.model.HomeContent
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class HomeDto(
    val categories: List<CategoryDto> = emptyList(),
    val brands: List<BrandDto> = emptyList(),
    val featuredProducts: List<ProductDto> = emptyList(),
    val newArrivals: List<ProductDto> = emptyList()
) {
    fun toDomain(): HomeContent = HomeContent(
        categories = categories.map { it.toDomain() },
        brands = brands.map { it.toDomain() },
        featuredProducts = featuredProducts.map { it.toDomain() },
        newArrivals = newArrivals.map { it.toDomain() }
    )
}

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
