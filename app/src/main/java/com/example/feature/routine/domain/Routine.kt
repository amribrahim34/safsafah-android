package com.example.feature.routine.domain

import com.example.feature.product.domain.model.Product

enum class RoutinePeriod { AM, PM, BOTH }

enum class RoutineFrequency { DAILY, EVERY_OTHER_DAY, TIMES_PER_WEEK, WEEKLY, AS_NEEDED }

/** A skin type or concern a routine is made for. */
data class RoutineAttribute(val id: Int, val nameAr: String, val nameEn: String) {
    fun name(isArabic: Boolean): String = pickText(isArabic, nameAr, nameEn)
}

/** A routine as a card in a list. */
data class RoutineSummary(
    val id: Int,
    val nameAr: String,
    val nameEn: String,
    val slugAr: String,
    val slugEn: String,
    /** "skin" or "hair". */
    val target: String,
    val introAr: String,
    val introEn: String,
    val resultsAr: String,
    val resultsEn: String,
    val stepsCount: Int,
    val totalPrice: Double,
    val previewImages: List<String>,
    val skinTypes: List<RoutineAttribute>,
    val skinConcerns: List<RoutineAttribute>
) {
    fun name(isArabic: Boolean) = pickText(isArabic, nameAr, nameEn)
    fun intro(isArabic: Boolean) = pickText(isArabic, introAr, introEn)
    fun results(isArabic: Boolean) = pickText(isArabic, resultsAr, resultsEn)

    /** The slug in the shopper's language, or the other one; empty when the routine has no page. */
    fun slug(isArabic: Boolean) = pickText(isArabic, slugAr, slugEn)

    val isHair: Boolean get() = target == TARGET_HAIR

    companion object {
        const val TARGET_SKIN = "skin"
        const val TARGET_HAIR = "hair"
    }
}

data class RoutineFaq(val question: String, val answer: String)

/** One step: a product and how to use it. */
data class RoutineStep(
    val position: Int,
    val labelAr: String,
    val labelEn: String,
    val period: RoutinePeriod,
    val frequency: RoutineFrequency,
    val timesPerWeek: Int?,
    val amountAr: String,
    val amountEn: String,
    val instructionsAr: String,
    val instructionsEn: String,
    val waitMinutes: Int?,
    val warningAr: String,
    val warningEn: String,
    val isOptional: Boolean,
    val product: Product
) {
    fun label(isArabic: Boolean) = pickText(isArabic, labelAr, labelEn)
    fun amount(isArabic: Boolean) = pickText(isArabic, amountAr, amountEn)
    fun instructions(isArabic: Boolean) = pickText(isArabic, instructionsAr, instructionsEn)
    fun warning(isArabic: Boolean) = pickText(isArabic, warningAr, warningEn)
}

/** A whole routine with every step and the editorial text. */
data class RoutineDetail(
    val summary: RoutineSummary,
    val dosAr: List<String>,
    val dosEn: List<String>,
    val dontsAr: List<String>,
    val dontsEn: List<String>,
    val faqsAr: List<RoutineFaq>,
    val faqsEn: List<RoutineFaq>,
    val steps: List<RoutineStep>
) {
    fun dos(isArabic: Boolean) = (if (isArabic) dosAr else dosEn).ifEmpty { if (isArabic) dosEn else dosAr }
    fun donts(isArabic: Boolean) = (if (isArabic) dontsAr else dontsEn).ifEmpty { if (isArabic) dontsEn else dontsAr }
    fun faqs(isArabic: Boolean) = (if (isArabic) faqsAr else faqsEn).ifEmpty { if (isArabic) faqsEn else faqsAr }

    /** What the routine costs today: each product once. */
    val total: Double get() = routineTotal(steps)
    val schedule: RoutineSchedule get() = groupSteps(steps)
}

/** The text in the shopper's language, or the other language when that one is empty. */
fun pickText(isArabic: Boolean, ar: String?, en: String?): String {
    val primary = (if (isArabic) ar else en)?.trim().orEmpty()
    val secondary = (if (isArabic) en else ar)?.trim().orEmpty()
    return primary.ifEmpty { secondary }
}

data class RoutineSchedule(
    /** Daily steps for the morning ("am" and "both"). */
    val morning: List<RoutineStep>,
    /** Daily steps for the evening ("pm" and "both"). */
    val evening: List<RoutineStep>,
    /** Everything that is not daily: weekly, a few times a week, every other day, as needed. */
    val extras: List<RoutineStep>
)

/**
 * Splits the steps into what to do every morning, every evening, and the occasional extras.
 * A step used morning and evening appears in both lists.
 */
fun groupSteps(steps: List<RoutineStep>): RoutineSchedule {
    val sorted = steps.sortedBy { it.position }
    return RoutineSchedule(
        morning = sorted.filter { it.frequency == RoutineFrequency.DAILY && it.period != RoutinePeriod.PM },
        evening = sorted.filter { it.frequency == RoutineFrequency.DAILY && it.period != RoutinePeriod.AM },
        extras = sorted.filter { it.frequency != RoutineFrequency.DAILY }
    )
}

/** One step per distinct product, in order; the first use wins. */
fun uniqueProductSteps(steps: List<RoutineStep>): List<RoutineStep> = steps.distinctBy { it.product.id }

fun routineTotal(steps: List<RoutineStep>): Double = uniqueProductSteps(steps).sumOf { it.product.price }

/** What "add the whole routine" buys: each distinct product that is in stock, and the ones left out. */
fun purchasableProducts(steps: List<RoutineStep>): Pair<List<Product>, List<Product>> =
    uniqueProductSteps(steps).map { it.product }.partition { it.inStock }
