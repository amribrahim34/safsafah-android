package com.example.feature.beautyprofile.data.remote

import com.example.feature.product.data.remote.NamedRefDto
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class StoreBeautyProfileDto(
    val skinTypeId: Int,
    val skinConcernIds: List<Int> = emptyList(),
    // Hair half of the profile. Null fields are omitted from the JSON, and the backend only
    // replaces the groups that are sent, so leaving these null keeps the saved hair answers.
    val hairTypeId: Int? = null,
    val hairConcernIds: List<Int>? = null,
    val allergies: String? = null,
    val preferredIngredientIds: List<Int> = emptyList(),
    val avoidedIngredientIds: List<Int> = emptyList()
)

@JsonClass(generateAdapter = true)
data class BeautyProfileDto(
    val id: Int = 0,
    val userId: Int = 0,
    val skinType: NamedRefDto? = null,
    val skinConcerns: List<NamedRefDto> = emptyList(),
    val hairType: NamedRefDto? = null,
    val hairConcerns: List<NamedRefDto> = emptyList(),
    val allergies: String? = null,
    val preferredIngredients: List<NamedRefDto> = emptyList(),
    val avoidedIngredients: List<NamedRefDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class BeautyQuestionnaireDto(
    val skinTypes: List<NamedRefDto> = emptyList(), // skin values only since the hair split
    val skinConcerns: List<NamedRefDto> = emptyList(),
    val hairTypes: List<NamedRefDto> = emptyList(),
    val hairConcerns: List<NamedRefDto> = emptyList(),
    val activeIngredients: List<NamedRefDto> = emptyList()
)
