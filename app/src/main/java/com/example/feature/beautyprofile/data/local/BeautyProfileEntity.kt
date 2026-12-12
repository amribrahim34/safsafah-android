package com.example.feature.beautyprofile.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * No longer read or written: the quiz keeps the profile on the server. The table stays so the
 * database schema, and with it the shopper's local cart, survives the app update.
 */
@Entity(tableName = "beauty_profile")
data class BeautyProfileEntity(
    @PrimaryKey val id: Int = 1,
    val skinType: String,
    val concerns: List<String>,
    val favoriteIngredients: List<String>
)
