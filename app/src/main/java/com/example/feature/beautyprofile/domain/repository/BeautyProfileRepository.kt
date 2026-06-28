package com.example.feature.beautyprofile.domain.repository

import com.example.feature.beautyprofile.domain.model.BeautyProfile
import kotlinx.coroutines.flow.Flow

interface BeautyProfileRepository {
    fun getBeautyProfile(): Flow<BeautyProfile>
    suspend fun saveBeautyProfile(profile: BeautyProfile)
}
