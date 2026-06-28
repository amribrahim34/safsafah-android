package com.example.feature.beautyprofile.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BeautyProfileDao {
    @Query("SELECT * FROM beauty_profile WHERE id = 1 LIMIT 1")
    fun getBeautyProfile(): Flow<BeautyProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveBeautyProfile(profile: BeautyProfileEntity)
}
