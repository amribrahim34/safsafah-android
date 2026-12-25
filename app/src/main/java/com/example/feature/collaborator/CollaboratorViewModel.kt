package com.example.feature.collaborator

import com.example.core.Telemetry
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.SafsafahApplication
import com.example.core.AppLanguage
import com.example.core.network.toUserMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject
import retrofit2.HttpException

enum class ApplicationField { INSTAGRAM, TIKTOK, FACEBOOK, YOUTUBE, CODE, METHOD, DETAILS }

val LINK_FIELDS = listOf(
    ApplicationField.INSTAGRAM, ApplicationField.TIKTOK, ApplicationField.FACEBOOK, ApplicationField.YOUTUBE
)

private val URL_PATTERN = Regex("^https?://\\S+\\.\\S+", RegexOption.IGNORE_CASE)
private val CODE_PATTERN = Regex("^[A-Za-z0-9_-]{3,30}$")

/** The same rules as the website's form, so most mistakes are caught before sending. */
fun validateApplication(values: Map<ApplicationField, String>): Map<ApplicationField, String> {
    fun value(field: ApplicationField) = values[field].orEmpty().trim()
    val errors = mutableMapOf<ApplicationField, String>()
    val links = LINK_FIELDS.filter { value(it).isNotEmpty() }
    if (links.isEmpty()) {
        errors[ApplicationField.INSTAGRAM] = AppLanguage.text(
            "أضيفي رابطاً واحداً على الأقل يجد فيه جمهورك حسابك.",
            "Add at least one link where your audience can find you."
        )
    }
    links.filterNot { URL_PATTERN.containsMatchIn(value(it)) }.forEach {
        errors[it] = AppLanguage.text("اكتبي رابطاً كاملاً يبدأ بـ https://", "Enter a full link that starts with https://")
    }
    val code = value(ApplicationField.CODE)
    if (code.isNotEmpty() && !CODE_PATTERN.matches(code)) {
        errors[ApplicationField.CODE] = AppLanguage.text(
            "استخدمي من 3 إلى 30 حرفاً أو رقماً إنجليزياً دون مسافات.",
            "Use 3 to 30 letters or numbers, with no spaces."
        )
    }
    return errors
}

data class CollaboratorUiState(
    val isLoading: Boolean = false,
    val loaded: Boolean = false,
    val profile: CollaboratorDto? = null,
    val stats: CollaboratorStatsDto? = null,
    val loadError: String? = null,
    val values: Map<ApplicationField, String> = emptyMap(),
    val errors: Map<ApplicationField, String> = emptyMap(),
    val formError: String? = null,
    val isSubmitting: Boolean = false,
    val justApplied: Boolean = false
) {
    /** Never applied, or rejected and allowed to try again. */
    val canApply: Boolean get() = loaded && (profile == null || profile.status == "REJECTED")
}

class CollaboratorViewModel(private val api: CollaboratorApi) : ViewModel() {

    private val _uiState = MutableStateFlow(CollaboratorUiState())
    val uiState: StateFlow<CollaboratorUiState> = _uiState.asStateFlow()

    fun load() {
        _uiState.update { it.copy(isLoading = true, loadError = null) }
        viewModelScope.launch {
            runCatching { api.profile() }
                .onSuccess { response ->
                    _uiState.update {
                        it.copy(isLoading = false, loaded = true, profile = response.data, stats = response.stats)
                    }
                }
                .onFailure { err ->
                    Telemetry.captureError(err, "collaborator_profile")
                    _uiState.update { it.copy(isLoading = false, loadError = err.toUserMessage()) }
                }
        }
    }

    /** Called on sign-out, so the next account never sees this one's figures. */
    fun reset() {
        _uiState.value = CollaboratorUiState()
    }

    fun setValue(field: ApplicationField, value: String) = _uiState.update {
        it.copy(values = it.values + (field to value), errors = it.errors - field, formError = null)
    }

    fun submit() {
        val state = _uiState.value
        if (state.isSubmitting) return
        val errors = validateApplication(state.values)
        if (errors.isNotEmpty()) {
            _uiState.update { it.copy(errors = errors) }
            return
        }
        fun value(field: ApplicationField) = state.values[field]?.trim()?.ifEmpty { null }
        val request = CollaboratorApplicationDto(
            instagram = value(ApplicationField.INSTAGRAM),
            tiktok = value(ApplicationField.TIKTOK),
            facebook = value(ApplicationField.FACEBOOK),
            youtube = value(ApplicationField.YOUTUBE),
            requestedCode = value(ApplicationField.CODE),
            payoutMethod = value(ApplicationField.METHOD),
            payoutDetails = value(ApplicationField.DETAILS)
        )
        _uiState.update { it.copy(isSubmitting = true, formError = null) }
        viewModelScope.launch {
            runCatching { api.apply(request) }
                .onSuccess { response ->
                    _uiState.update {
                        it.copy(isSubmitting = false, profile = response.data, justApplied = true, values = emptyMap())
                    }
                }
                .onFailure { err ->
                    Telemetry.captureError(err, "collaborator_apply")
                    onSubmitFailed(err)
                }
        }
    }

    private fun onSubmitFailed(err: Throwable) {
        val code = (err as? HttpException)?.code()
        // Already in the programme: show where that application stands.
        if (code == 409) {
            _uiState.update { it.copy(isSubmitting = false) }
            load()
            return
        }
        val body = (err as? HttpException)?.takeIf { code == 422 }?.response()?.errorBody()?.string()
        val codeTaken = body != null &&
            runCatching { JSONObject(body).getJSONObject("errors").has("requested_code") }.getOrDefault(false)
        _uiState.update {
            if (codeTaken) {
                it.copy(
                    isSubmitting = false,
                    errors = mapOf(
                        ApplicationField.CODE to AppLanguage.text(
                            "هذا الكود غير متاح. جرّبي كوداً آخر.",
                            "This code is not available. Please try another one."
                        )
                    )
                )
            } else {
                it.copy(
                    isSubmitting = false,
                    formError = AppLanguage.text(
                        "لم نتمكن من إرسال طلبك. حاولي مرة أخرى.",
                        "We could not send your application. Please try again."
                    )
                )
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as SafsafahApplication
                CollaboratorViewModel(app.container.collaboratorApi)
            }
        }
    }
}
