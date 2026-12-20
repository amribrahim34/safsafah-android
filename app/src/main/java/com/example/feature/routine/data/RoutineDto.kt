package com.example.feature.routine.data

import com.example.feature.product.data.remote.ProductDto
import com.example.feature.routine.domain.RoutineAttribute
import com.example.feature.routine.domain.RoutineDetail
import com.example.feature.routine.domain.RoutineFaq
import com.example.feature.routine.domain.RoutineFrequency
import com.example.feature.routine.domain.RoutinePeriod
import com.example.feature.routine.domain.RoutineStep
import com.example.feature.routine.domain.RoutineSummary
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class RoutineAttributeDto(
    val id: Int = 0,
    val nameAr: String? = null,
    val nameEn: String? = null
) {
    fun toDomain() = RoutineAttribute(id, nameAr.orEmpty(), nameEn.orEmpty())
}

@JsonClass(generateAdapter = true)
data class RoutineFaqDto(val question: String? = null, val answer: String? = null)

@JsonClass(generateAdapter = true)
data class RoutineStepDto(
    val position: Int = 0,
    val stepLabelEn: String? = null,
    val stepLabelAr: String? = null,
    val period: String? = null,
    val frequency: String? = null,
    val timesPerWeek: Int? = null,
    val amountEn: String? = null,
    val amountAr: String? = null,
    val instructionsEn: String? = null,
    val instructionsAr: String? = null,
    val waitMinutes: Int? = null,
    val warningEn: String? = null,
    val warningAr: String? = null,
    val isOptional: Boolean = false,
    val product: ProductDto? = null
) {
    fun toDomain(): RoutineStep? {
        val product = product?.toDomain() ?: return null
        return RoutineStep(
            position = position,
            labelAr = stepLabelAr.orEmpty(),
            labelEn = stepLabelEn.orEmpty(),
            period = when (period) {
                "am" -> RoutinePeriod.AM
                "pm" -> RoutinePeriod.PM
                else -> RoutinePeriod.BOTH
            },
            frequency = when (frequency) {
                "every_other_day" -> RoutineFrequency.EVERY_OTHER_DAY
                "times_per_week" -> RoutineFrequency.TIMES_PER_WEEK
                "weekly" -> RoutineFrequency.WEEKLY
                "as_needed" -> RoutineFrequency.AS_NEEDED
                else -> RoutineFrequency.DAILY
            },
            timesPerWeek = timesPerWeek,
            amountAr = amountAr.orEmpty(),
            amountEn = amountEn.orEmpty(),
            instructionsAr = instructionsAr.orEmpty(),
            instructionsEn = instructionsEn.orEmpty(),
            waitMinutes = waitMinutes?.takeIf { it > 0 },
            warningAr = warningAr.orEmpty(),
            warningEn = warningEn.orEmpty(),
            isOptional = isOptional,
            product = product
        )
    }
}

/** `GET routines` items, and the head of `GET routines/{slug}`. */
@JsonClass(generateAdapter = true)
data class RoutineDto(
    val id: Int = 0,
    val nameEn: String? = null,
    val nameAr: String? = null,
    val slugEn: String? = null,
    val slugAr: String? = null,
    val target: String? = null,
    val heroIntroEn: String? = null,
    val heroIntroAr: String? = null,
    val expectedResultsEn: String? = null,
    val expectedResultsAr: String? = null,
    val stepsCount: Int = 0,
    val totalPrice: Double = 0.0,
    val previewImages: List<String?> = emptyList(),
    val skinTypes: List<RoutineAttributeDto> = emptyList(),
    val skinConcerns: List<RoutineAttributeDto> = emptyList(),
    // Only on the detail response.
    val dosEn: List<String?> = emptyList(),
    val dosAr: List<String?> = emptyList(),
    val dontsEn: List<String?> = emptyList(),
    val dontsAr: List<String?> = emptyList(),
    val faqsEn: List<RoutineFaqDto> = emptyList(),
    val faqsAr: List<RoutineFaqDto> = emptyList(),
    val steps: List<RoutineStepDto> = emptyList()
) {
    fun toSummary() = RoutineSummary(
        id = id,
        nameAr = nameAr.orEmpty(),
        nameEn = nameEn.orEmpty(),
        slugAr = slugAr.orEmpty(),
        slugEn = slugEn.orEmpty(),
        target = if (target == RoutineSummary.TARGET_HAIR) RoutineSummary.TARGET_HAIR else RoutineSummary.TARGET_SKIN,
        introAr = heroIntroAr.orEmpty(),
        introEn = heroIntroEn.orEmpty(),
        resultsAr = expectedResultsAr.orEmpty(),
        resultsEn = expectedResultsEn.orEmpty(),
        stepsCount = stepsCount,
        totalPrice = totalPrice,
        previewImages = previewImages.mapNotNull { it?.takeIf(String::isNotBlank) },
        skinTypes = skinTypes.map { it.toDomain() },
        skinConcerns = skinConcerns.map { it.toDomain() }
    )

    fun toDetail(): RoutineDetail {
        val domainSteps = steps.mapNotNull { it.toDomain() }
        return RoutineDetail(
            summary = toSummary().copy(stepsCount = domainSteps.size),
            dosAr = dosAr.clean(),
            dosEn = dosEn.clean(),
            dontsAr = dontsAr.clean(),
            dontsEn = dontsEn.clean(),
            faqsAr = faqsAr.toFaqs(),
            faqsEn = faqsEn.toFaqs(),
            steps = domainSteps
        )
    }

    private fun List<String?>.clean() = mapNotNull { it?.trim()?.takeIf(String::isNotEmpty) }

    private fun List<RoutineFaqDto>.toFaqs() = mapNotNull {
        val q = it.question?.trim().orEmpty()
        val a = it.answer?.trim().orEmpty()
        if (q.isEmpty() || a.isEmpty()) null else RoutineFaq(q, a)
    }
}
