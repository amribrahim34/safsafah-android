package com.example.feature.beautyprofile.data.repository

import com.example.feature.beautyprofile.data.local.BeautyProfileDao
import com.example.feature.beautyprofile.data.local.BeautyProfileEntity
import com.example.feature.beautyprofile.domain.model.BeautyProfile
import com.example.feature.beautyprofile.domain.repository.BeautyProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class BeautyProfileRepositoryImpl(
    private val beautyProfileDao: BeautyProfileDao
) : BeautyProfileRepository {

    override fun getBeautyProfile(): Flow<BeautyProfile> {
        return beautyProfileDao.getBeautyProfile().map { entity ->
            entity?.toDomain() ?: BeautyProfile()
        }
    }

    override suspend fun saveBeautyProfile(profile: BeautyProfile) {
        beautyProfileDao.saveBeautyProfile(BeautyProfileEntity.fromDomain(profile))
    }
}
