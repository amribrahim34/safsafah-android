package com.example.feature.quiz

import com.example.ui.components.ProductListViewed
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.feature.product.domain.model.CatalogFilters
import com.example.feature.product.domain.model.FilterOption
import com.example.feature.routine.domain.RoutineSummary
import com.example.feature.routine.presentation.RoutineMatchesSection
import com.example.ui.components.CardActions
import com.example.ui.components.ProductPairs
import com.example.ui.components.layoutBleed
import com.example.ui.theme.*

private const val INGREDIENTS_SHOWN = 16

/** The website's three-question skin quiz, with its wording. */
@Composable
fun QuizScreen(
    viewModel: QuizViewModel,
    isLoggedIn: Boolean,
    favoriteIds: Set<String>,
    actions: CardActions,
    onSeeAll: (CatalogFilters) -> Unit,
    onSignIn: () -> Unit,
    onOpenRoutine: (RoutineSummary) -> Unit,
    onSeeRoutines: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val scroll = rememberScrollState()

    LaunchedEffect(Unit) { viewModel.loadOptions() }
    LaunchedEffect(state.step, state.showResults) { scroll.scrollTo(0) }
    // Signing in saves the answers a guest left on the phone: the view model watches the session.
    BackHandler(enabled = !state.showResults && state.step > 0) { viewModel.goToStep(state.step - 1) }

    val options = state.options
    Column(modifier.fillMaxSize().background(Color.White).testTag("quiz_screen")) {
        Column(Modifier.weight(1f).verticalScroll(scroll).padding(16.dp)) {
            when {
                options == null && state.loadFailed -> Centered {
                    Text(AppLanguage.text("تعذر تحميل الأسئلة", "We couldn't load the questions"), fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = viewModel::loadOptions) { Text(AppLanguage.text("حاولي مرة أخرى", "Try again")) }
                }
                options == null -> Centered {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(12.dp))
                    Text(AppLanguage.text("جاري تحميل الأسئلة...", "Loading the questions..."), color = TextSecondary)
                }
                state.showResults -> Results(
                    state, options, isLoggedIn, favoriteIds, actions, viewModel, onSeeAll, onSignIn, onOpenRoutine, onSeeRoutines
                )
                else -> {
                    if (state.step == 0) Intro()
                    Progress(state, viewModel::goToStep)
                    when (state.step) {
                        0 -> SkinTypeStep(options.skinTypes, state.answers.skinTypeId, viewModel::selectSkinType)
                        1 -> ConcernStep(options.concerns, state.answers.concernIds, viewModel::toggleConcern)
                        else -> IngredientStep(options.ingredients, state.answers, viewModel)
                    }
                }
            }
        }
        if (options != null && !state.showResults) {
            QuizNavigation(state, isLoggedIn, onBack = { viewModel.goToStep(state.step - 1) }, onNext = {
                if (state.step < QUIZ_STEPS - 1) viewModel.goToStep(state.step + 1) else viewModel.finish()
            })
        }
    }
}

@Composable
private fun Centered(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().padding(48.dp), horizontalAlignment = Alignment.CenterHorizontally, content = content)
}

@Composable
private fun Intro() {
    Text(
        AppLanguage.text("اعرفي المنتجات المناسبة لبشرتك", "Find the right skincare for your skin"),
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.ExtraBold,
        color = Ink
    )
    Spacer(Modifier.height(6.dp))
    Text(
        AppLanguage.text(
            "3 أسئلة سريعة في حوالي 30 ثانية، وبعدها نرشح لك منتجات تناسب بشرتك.",
            "Three quick questions, about 30 seconds. We'll match you with products that suit your skin."
        ),
        color = TextSecondary
    )
    Spacer(Modifier.height(16.dp))
}

@Composable
private fun Progress(state: QuizUiState, onJump: (Int) -> Unit) {
    val names = listOf(
        AppLanguage.text("نوع البشرة", "Skin type"),
        AppLanguage.text("المشاكل", "Concerns"),
        AppLanguage.text("التفضيلات", "Preferences")
    )
    Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        names.forEachIndexed { index, name ->
            val reached = index <= state.step
            Column(Modifier.weight(1f).clickable(enabled = index < state.step) { onJump(index) }) {
                Box(
                    Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                        .background(if (reached) Primary else Divider)
                )
                Text(
                    name,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (index == state.step) FontWeight.Bold else FontWeight.Normal,
                    color = if (reached) Ink else TextSecondary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun StepTitle(title: String, description: String) {
    Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Ink)
    Text(description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
    Spacer(Modifier.height(14.dp))
}

@Composable
private fun Choice(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 56.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) PrimaryLight else Color.White,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) Primary else Divider)
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                label,
                modifier = Modifier.weight(1f),
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Ink else TextPrimary
            )
            if (selected) Icon(Icons.Default.Check, null, tint = Primary, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun SkinTypeStep(types: List<FilterOption>, selected: Int?, onSelect: (Int) -> Unit) {
    StepTitle(
        AppLanguage.text("ما نوع بشرتك؟", "What's your skin type?"),
        AppLanguage.text("اختاري الأقرب لبشرتك", "Pick the one that fits best")
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        types.forEach { type ->
            Choice(
                type.name(AppLanguage.isArabic),
                selected == type.id,
                Modifier.fillMaxWidth().testTag("quiz_skin_${type.id}")
            ) { onSelect(type.id) }
        }
    }
}

@Composable
private fun ConcernStep(concerns: List<FilterOption>, selected: Set<Int>, onToggle: (Int) -> Unit) {
    StepTitle(
        AppLanguage.text("ما هي مشاكل بشرتك الأساسية؟", "What are your main skin concerns?"),
        AppLanguage.text("اختاري كل ما ينطبق عليك", "Choose everything that applies")
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        concerns.chunked(2).forEach { pair ->
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { concern ->
                    Choice(
                        concern.name(AppLanguage.isArabic),
                        concern.id in selected,
                        Modifier.weight(1f).fillMaxHeight().testTag("quiz_concern_${concern.id}")
                    ) { onToggle(concern.id) }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IngredientStep(ingredients: List<FilterOption>, answers: QuizAnswers, viewModel: QuizViewModel) {
    var avoiding by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val isArabic = AppLanguage.isArabic
    val selected = if (avoiding) answers.avoidedIds else answers.preferredIds

    StepTitle(
        AppLanguage.text("هل هناك شيء نعرفه عن بشرتك؟", "Anything we should know?"),
        AppLanguage.text(
            "اختياري. إذا لم تكوني متأكدة، انتقلي مباشرة إلى نتيجتك.",
            "Optional. If you're not sure, go straight to your results."
        )
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            false to AppLanguage.text("أبحث عن", "Look for"),
            true to AppLanguage.text("أتجنب", "Avoid")
        ).forEach { (avoid, label) ->
            val count = if (avoid) answers.avoidedIds.size else answers.preferredIds.size
            FilterChip(
                selected = avoiding == avoid,
                onClick = { avoiding = avoid },
                label = { Text(if (count > 0) "$label ($count)" else label, fontWeight = FontWeight.Bold) },
                modifier = Modifier.weight(1f).height(44.dp)
            )
        }
    }
    OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        placeholder = { Text(AppLanguage.text("ابحثي في المكونات", "Search ingredients")) },
        leadingIcon = { Icon(Icons.Default.Search, null) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
    )
    val q = query.trim()
    val visible = if (q.isEmpty()) {
        (ingredients.filter { it.id in selected } + ingredients.take(INGREDIENTS_SHOWN)).distinctBy { it.id }
    } else {
        ingredients.filter { it.nameEn.contains(q, true) || it.nameAr.contains(q) }.take(40)
    }
    if (visible.isEmpty()) {
        Text(AppLanguage.text("لا يوجد مكون مطابق", "No ingredient matches"), color = TextSecondary)
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        visible.forEach { ingredient ->
            FilterChip(
                selected = ingredient.id in selected,
                onClick = {
                    if (avoiding) viewModel.toggleAvoided(ingredient.id) else viewModel.togglePreferred(ingredient.id)
                },
                label = { Text(ingredient.name(isArabic)) }
            )
        }
    }
    OutlinedTextField(
        value = answers.allergies,
        onValueChange = viewModel::setAllergies,
        label = { Text(AppLanguage.text("الحساسية (اختياري)", "Allergies (optional)")) },
        placeholder = { Text(AppLanguage.text("مثال: حساسية من العطور", "Example: fragrance sensitivity")) },
        supportingText = { Text("${answers.allergies.length}/$ALLERGIES_MAX") },
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
    )
}

@Composable
private fun QuizNavigation(state: QuizUiState, isLoggedIn: Boolean, onBack: () -> Unit, onNext: () -> Unit) {
    val ready = state.answers.canLeave(state.step)
    val hint = when {
        state.saveFailed -> AppLanguage.text(
            "تعذر حفظ ملفك. تحققي من الاتصال بالإنترنت وحاولي مرة أخرى.",
            "We couldn't save your profile. Check your connection and try again."
        )
        ready -> null
        state.step == 0 -> AppLanguage.text("اختاري نوع بشرتك للمتابعة", "Choose your skin type to continue")
        else -> AppLanguage.text("اختاري مشكلة واحدة على الأقل للمتابعة", "Choose at least one concern to continue")
    }
    Surface(shadowElevation = 8.dp) {
        Column(Modifier.padding(12.dp)) {
            if (hint != null) {
                Text(
                    hint,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (state.saveFailed) MaterialTheme.colorScheme.error else TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (state.step > 0) {
                    OutlinedButton(onClick = onBack, modifier = Modifier.height(48.dp)) {
                        Text(AppLanguage.text("رجوع", "Back"))
                    }
                }
                Button(
                    onClick = onNext,
                    enabled = ready && !state.saving,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("quiz_next")
                ) {
                    Text(
                        when {
                            state.saving -> AppLanguage.text("جاري الحفظ...", "Saving...")
                            state.step < QUIZ_STEPS - 1 -> AppLanguage.text("التالي", "Next")
                            isLoggedIn -> AppLanguage.text("احفظي واعرضي نتيجتي", "Save and see my results")
                            else -> AppLanguage.text("اعرضي نتيجتي", "See my results")
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.Results(
    state: QuizUiState,
    options: QuizOptions,
    isLoggedIn: Boolean,
    favoriteIds: Set<String>,
    actions: CardActions,
    viewModel: QuizViewModel,
    onSeeAll: (CatalogFilters) -> Unit,
    onSignIn: () -> Unit,
    onOpenRoutine: (RoutineSummary) -> Unit,
    onSeeRoutines: () -> Unit
) {
    val isArabic = AppLanguage.isArabic
    val answers = state.answers
    val muted = Color.White.copy(alpha = 0.75f)

    Surface(shape = RoundedCornerShape(24.dp), color = Ink, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Text(AppLanguage.text("نوع البشرة", "Skin type"), color = muted, style = MaterialTheme.typography.labelMedium)
            Text(
                options.skinTypes.firstOrNull { it.id == answers.skinTypeId }?.name(isArabic).orEmpty(),
                color = Color.White,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.height(12.dp))
            Text(AppLanguage.text("المشاكل", "Concerns"), color = muted, style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                options.concerns.filter { it.id in answers.concernIds }.forEach {
                    Text(
                        it.name(isArabic),
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.15f))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
            listOf(
                AppLanguage.text("أبحث عن", "Looking for") to answers.preferredIds,
                AppLanguage.text("أتجنب", "Avoiding") to answers.avoidedIds
            ).forEach { (label, ids) ->
                if (ids.isNotEmpty()) {
                    val names = options.ingredients.filter { it.id in ids }.joinToString("، ") { it.name(isArabic) }
                    Text("$label: $names", color = Color.White, style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 10.dp))
                }
            }
            if (state.saved) {
                Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CheckCircle, null, tint = PrimaryLight, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(AppLanguage.text("تم الحفظ في ملفك", "Saved to your profile"), color = PrimaryLight,
                        fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    Spacer(Modifier.height(20.dp))
    Text(
        AppLanguage.text("مختارة لبشرتك", "Picked for your skin"),
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = Ink
    )
    Spacer(Modifier.height(10.dp))

    when (val matches = state.matches) {
        QuizMatches.Loading -> Centered { CircularProgressIndicator() }
        QuizMatches.Failed -> Centered {
            Text(AppLanguage.text("تعذر تحميل النتائج.", "We couldn't load your matches."), color = TextSecondary)
            Button(onClick = viewModel::loadMatches) { Text(AppLanguage.text("حاولي مرة أخرى", "Try again")) }
        }
        is QuizMatches.Ready -> if (matches.products.isEmpty()) {
            Text(
                AppLanguage.text(
                    "لا توجد منتجات تطابق إجاباتك حاليًا. تصفحي المتجر أو أعيدي الاختبار.",
                    "No products match your answers yet. Browse the shop or retake the quiz."
                ),
                color = TextSecondary
            )
            Spacer(Modifier.height(10.dp))
            Button(onClick = { onSeeAll(CatalogFilters()) }, modifier = Modifier.fillMaxWidth()) {
                Text(AppLanguage.text("تصفحي المتجر", "Browse the shop"))
            }
        } else {
            if (matches.relaxed) {
                Text(
                    AppLanguage.text(
                        "لا يوجد منتج يجمع نوع بشرتك مع هذه المشاكل، فهذه منتجات للمشاكل التي اخترتها.",
                        "Nothing matches both your skin type and concerns, so these target your concerns."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
            }
            // The cards bring their own side padding; cancel the screen's so they line up.
            ProductListViewed("quiz_matches", matches.products)
            Box(Modifier.layoutBleed(16.dp)) { ProductPairs(matches.products, favoriteIds, actions) }
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = { onSeeAll(matches.filters) },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("quiz_see_all")
            ) {
                Text(
                    AppLanguage.text("اعرضي كل النتائج (${matches.total})", "See all matches (${matches.total})"),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    RoutineMatchesSection(state.routines, onOpenRoutine, onSeeRoutines)

    TextButton(onClick = viewModel::retake, modifier = Modifier.align(Alignment.CenterHorizontally)) {
        Text(AppLanguage.text("أعيدي الاختبار", "Retake the quiz"), fontWeight = FontWeight.Bold)
    }

    if (!isLoggedIn) {
        // A guest's answers wait on the phone; an account keeps them and ranks products for them.
        Surface(shape = RoundedCornerShape(20.dp), color = PrimaryLight, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text(
                    AppLanguage.text("احفظي ملف بشرتك", "Keep your skin profile"),
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    AppLanguage.text(
                        "إجاباتك محفوظة على هذا الهاتف. سجّلي الدخول أو أنشئي حسابًا لتُحفظ في ملفك وتحصلي على ترشيحات أدق.",
                        "Your answers are saved on this phone. Sign in or create an account to keep them in your profile and get better matches."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onSignIn,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Primary),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("quiz_sign_in")
                ) { Text(AppLanguage.text("سجّلي الدخول أو أنشئي حسابًا", "Sign in or create an account"), fontWeight = FontWeight.Bold) }
            }
        }
    } else if (state.saving) {
        Text(AppLanguage.text("جاري حفظ ملفك...", "Saving your profile..."), color = TextSecondary,
            modifier = Modifier.align(Alignment.CenterHorizontally))
    } else if (state.saveFailed) {
        Text(
            AppLanguage.text("تعذر حفظ ملفك. تحققي من الاتصال وحاولي مرة أخرى.", "We couldn't save your profile. Check your connection and try again."),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall
        )
        Button(onClick = viewModel::finish) { Text(AppLanguage.text("إعادة حفظ الملف", "Save again")) }
    }
}
