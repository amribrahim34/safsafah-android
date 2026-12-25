package com.example.feature.product.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val productId: String,
    val nameAr: String,
    val nameEn: String,
    val brandAr: String,
    val brandEn: String,
    val price: Double,
    val imageUrl: String,
    val rating: Double,
    @ColumnInfo(defaultValue = "") val sku: String = ""
)
