package com.example.feature.beautyprofile.domain.repository

import com.example.feature.beautyprofile.domain.model.BeautyProfile
import kotlinx.coroutines.flow.Flow

interface BeautyProfileRepository {
    fun getBeautyProfile(): Flow<BeautyProfile>

    /** Persists locally and, when authenticated, mirrors the profile to the server. */
    suspend fun saveBeautyProfile(profile: BeautyProfile)

    /** Pulls the server profile into the local cache (no-op when signed out). */
    suspend fun syncFromServer()
}
