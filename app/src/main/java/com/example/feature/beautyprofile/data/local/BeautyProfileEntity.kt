package com.example.feature.beautyprofile.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.feature.beautyprofile.domain.model.BeautyProfile

@Entity(tableName = "beauty_profile")
data class BeautyProfileEntity(
    @PrimaryKey val id: Int = 1, // Single profile record
    val skinType: String,
    val concerns: List<String>,
    val favoriteIngredients: List<String>
) {
    fun toDomain(): BeautyProfile = BeautyProfile(
        skinType = skinType,
        concerns = concerns,
        favoriteIngredients = favoriteIngredients
    )

    companion object {
        fun fromDomain(profile: BeautyProfile): BeautyProfileEntity = BeautyProfileEntity(
            skinType = profile.skinType,
            concerns = profile.concerns,
            favoriteIngredients = profile.favoriteIngredients
        )
    }
}
