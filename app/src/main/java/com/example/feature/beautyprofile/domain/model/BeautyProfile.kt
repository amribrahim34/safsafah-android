package com.example.feature.beautyprofile.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class BeautyProfile(
    val skinType: String = "", // Dry, Oily, Combination, Sensitive, Normal
    val concerns: List<String> = emptyList(), // Acne, Redness, Aging, Pigmentation, Dryness, etc.
    val favoriteIngredients: List<String> = emptyList() // Centella, Hyaluronic Acid, Retinol, Niacinamide, etc.
) {
    fun isComplete(): Boolean = skinType.isNotEmpty()
}
