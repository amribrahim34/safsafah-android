package com.example.feature.quiz

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/** A quiz in progress, or finished by a shopper who has not signed in yet. */
data class QuizDraft(
    val answers: QuizAnswers,
    val step: Int,
    /** The shopper reached the results, so these answers are waiting to be saved to an account. */
    val finished: Boolean
)

/**
 * Keeps the quiz answers on the phone, so a guest can take the whole quiz and the answers are
 * still there after the app is closed. They are sent to the account once the shopper signs in
 * or registers, and the draft is then cleared.
 */
class QuizDraftStore(private val prefs: SharedPreferences) {

    constructor(context: Context) : this(
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    )

    fun read(): QuizDraft? {
        if (!prefs.contains(KEY_SKIN) && !prefs.contains(KEY_CONCERNS)) return null
        val answers = QuizAnswers(
            skinTypeId = prefs.getInt(KEY_SKIN, NONE).takeIf { it != NONE },
            concernIds = parseIds(prefs.getString(KEY_CONCERNS, null)),
            preferredIds = parseIds(prefs.getString(KEY_PREFERRED, null)),
            avoidedIds = parseIds(prefs.getString(KEY_AVOIDED, null)),
            allergies = prefs.getString(KEY_ALLERGIES, "").orEmpty().take(ALLERGIES_MAX)
        )
        return QuizDraft(
            answers = answers,
            step = prefs.getInt(KEY_STEP, 0).coerceIn(0, QUIZ_STEPS - 1),
            finished = prefs.getBoolean(KEY_FINISHED, false) && answers.isComplete()
        )
    }

    fun write(draft: QuizDraft) {
        prefs.edit {
            putInt(KEY_SKIN, draft.answers.skinTypeId ?: NONE)
            putString(KEY_CONCERNS, draft.answers.concernIds.joinToString(","))
            putString(KEY_PREFERRED, draft.answers.preferredIds.joinToString(","))
            putString(KEY_AVOIDED, draft.answers.avoidedIds.joinToString(","))
            putString(KEY_ALLERGIES, draft.answers.allergies)
            putInt(KEY_STEP, draft.step)
            putBoolean(KEY_FINISHED, draft.finished)
        }
    }

    fun clear() {
        prefs.edit { clear() }
    }

    companion object {
        private const val PREFS_NAME = "safsafah_quiz_draft"
        private const val KEY_SKIN = "skin_type"
        private const val KEY_CONCERNS = "concerns"
        private const val KEY_PREFERRED = "preferred"
        private const val KEY_AVOIDED = "avoided"
        private const val KEY_ALLERGIES = "allergies"
        private const val KEY_STEP = "step"
        private const val KEY_FINISHED = "finished"
        private const val NONE = -1

        internal fun parseIds(csv: String?): Set<Int> =
            csv.orEmpty().split(',').mapNotNull { it.trim().toIntOrNull() }.toSet()
    }
}
