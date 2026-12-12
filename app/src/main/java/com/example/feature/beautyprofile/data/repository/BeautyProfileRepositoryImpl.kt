package com.example.feature.beautyprofile.data.repository

import com.example.core.session.SessionManager
import com.example.feature.beautyprofile.data.local.BeautyProfileDao
import com.example.feature.beautyprofile.data.local.BeautyProfileEntity
import com.example.feature.beautyprofile.data.remote.BeautyProfileApi
import com.example.feature.beautyprofile.data.remote.BeautyQuestionnaireDto
import com.example.feature.beautyprofile.data.remote.StoreBeautyProfileDto
import com.example.feature.beautyprofile.domain.model.BeautyProfile
import com.example.feature.beautyprofile.domain.repository.BeautyProfileRepository
import com.example.feature.product.data.remote.NamedRefDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class BeautyProfileRepositoryImpl(
    private val beautyProfileDao: BeautyProfileDao,
    private val beautyProfileApi: BeautyProfileApi,
    private val sessionManager: SessionManager
) : BeautyProfileRepository {

    override fun getBeautyProfile(): Flow<BeautyProfile> =
        beautyProfileDao.getBeautyProfile().map { it?.toDomain() ?: BeautyProfile() }

    override suspend fun saveBeautyProfile(profile: BeautyProfile) {
        beautyProfileDao.saveBeautyProfile(BeautyProfileEntity.fromDomain(profile))
        if (sessionManager.isLoggedIn) {
            runCatching { pushToServer(profile) }
        }
    }

    override suspend fun syncFromServer() {
        if (!sessionManager.isLoggedIn) return
        runCatching { beautyProfileApi.getProfile().data }
            .onSuccess { dto ->
                val profile = BeautyProfile(
                    skinType = dto.skinType?.displayName().orEmpty(),
                    concerns = dto.skinConcerns.mapNotNull { it.displayName() },
                    favoriteIngredients = dto.preferredIngredients.mapNotNull { it.displayName() }
                )
                if (profile.isComplete()) {
                    beautyProfileDao.saveBeautyProfile(BeautyProfileEntity.fromDomain(profile))
                }
            }
    }

    /** Maps the locally-held names to backend IDs (via the questionnaire) and stores them. */
    private suspend fun pushToServer(profile: BeautyProfile) {
        val questionnaire = beautyProfileApi.getQuestionnaire().data
        val skinTypeId = matchId(profile.skinType, questionnaire.skinTypes) ?: return
        beautyProfileApi.storeProfile(
            StoreBeautyProfileDto(
                skinTypeId = skinTypeId,
                skinConcernIds = matchIds(profile.concerns, questionnaire.skinConcerns),
                preferredIngredientIds = matchIds(profile.favoriteIngredients, questionnaire.activeIngredients)
            )
        )
    }

    private fun matchId(name: String, options: List<NamedRefDto>): Int? =
        options.firstOrNull { it.matches(name) }?.id

    private fun matchIds(names: List<String>, options: List<NamedRefDto>): List<Int> =
        names.mapNotNull { name -> options.firstOrNull { it.matches(name) }?.id }

    private fun NamedRefDto.matches(name: String): Boolean {
        if (name.isBlank()) return false
        return listOfNotNull(nameEn, nameAr)
            .filter { it.isNotBlank() }
            .any { it.equals(name, true) || it.contains(name, true) || name.contains(it, true) }
    }

    private fun NamedRefDto.displayName(): String? = nameEn ?: nameAr
}
