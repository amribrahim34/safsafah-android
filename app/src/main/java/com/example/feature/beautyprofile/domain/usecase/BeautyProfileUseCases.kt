package com.example.feature.beautyprofile.domain.usecase

import com.example.feature.beautyprofile.domain.model.BeautyProfile
import com.example.feature.beautyprofile.domain.repository.BeautyProfileRepository
import kotlinx.coroutines.flow.Flow

class GetBeautyProfileUseCase(private val repository: BeautyProfileRepository) {
    operator fun invoke(): Flow<BeautyProfile> = repository.getBeautyProfile()
}

class SaveBeautyProfileUseCase(private val repository: BeautyProfileRepository) {
    suspend operator fun invoke(profile: BeautyProfile) = repository.saveBeautyProfile(profile)
}

class SyncBeautyProfileUseCase(private val repository: BeautyProfileRepository) {
    suspend operator fun invoke() = repository.syncFromServer()
}
