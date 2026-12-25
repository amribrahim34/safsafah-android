package com.example.feature.routine.presentation

import com.example.ui.components.ProductListViewed
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.AppLanguage
import com.example.core.formatPrice
import com.example.feature.product.domain.model.Product
import com.example.feature.routine.domain.RoutineDetail
import com.example.feature.routine.domain.RoutineFrequency
import com.example.feature.routine.domain.RoutinePeriod
import com.example.feature.routine.domain.RoutineStep
import com.example.feature.routine.domain.RoutineSummary
import com.example.feature.routine.domain.purchasableProducts
import com.example.ui.components.AddToCartIconButton
import com.example.ui.components.CardActions
import com.example.ui.components.CartStepperControl
import com.example.ui.theme.*

/** The warm off-white the website puts behind a routine's header. */
private val Sand = Color(0xFFFAF7F2)
private val Sage = Color(0xFF8DA78A)
private val Amber = Color(0xFF7A5200)
private val AmberBg = Color(0xFFFFF4DE)
private val GoodGreen = Color(0xFF1B6B47)
private val GoodBg = Color(0xFFE7F6EE)
private val BadRed = Color(0xFFB3261E)
private val BadBg = Color(0xFFFDECEA)

// ---------------------------------------------------------------------------------------------
// Routines list
// ---------------------------------------------------------------------------------------------

/** Every routine, with a skin / hair switch. */
@Composable
fun RoutinesScreen(
    state: RoutineListState,
    onSelectTarget: (String?) -> Unit,
    onOpen: (RoutineSummary) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize().background(Color.White).testTag("routines_screen"),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item("header") {
            Column(Modifier.fillMaxWidth().background(Sand).padding(horizontal = 16.dp, vertical = 20.dp)) {
                Text(
                    AppLanguage.text("روتينات العناية", "Care routines"),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    AppLanguage.text(
                        "خطوات واضحة صباحًا ومساءً، ومنتجات مختارة لكل خطوة. أضيفي الروتين كله للسلة بضغطة واحدة.",
                        "Clear morning and evening steps with a product picked for each one. Add the whole routine to your cart in one tap."
                    ),
                    color = TextSecondary
                )
            }
        }
        item("filters") {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    null to AppLanguage.text("الكل", "All"),
                    RoutineSummary.TARGET_SKIN to AppLanguage.text("البشرة", "Skin"),
                    RoutineSummary.TARGET_HAIR to AppLanguage.text("الشعر", "Hair")
                ).forEach { (target, label) ->
                    PillChip(label, selected = state.target == target, modifier = Modifier.testTag("routines_filter_${target ?: "all"}")) {
                        onSelectTarget(target)
                    }
                }
            }
        }
        when {
            state.isLoading -> item("loading") {
                Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Primary)
                }
            }
            state.failed -> item("failed") {
                MessageWithAction(
                    AppLanguage.text("تعذر تحميل الروتينات.", "We couldn't load the routines."),
                    AppLanguage.text("حاولي مرة أخرى", "Try again"),
                    onRetry
                )
            }
            state.routines.isEmpty() -> item("empty") {
                Text(
                    AppLanguage.text("لا توجد روتينات هنا حاليًا.", "There are no routines here yet."),
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(32.dp)
                )
            }
            else -> itemsIndexed(state.routines, key = { _, routine -> routine.id }) { _, routine ->
                RoutineCard(
                    routine,
                    onClick = { onOpen(routine) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }
    }
}

/** A routine in a list: its pictures, what it is for, how many steps, and what all of it costs. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoutineCard(routine: RoutineSummary, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val isArabic = AppLanguage.isArabic
    val intro = routine.intro(isArabic)
    val results = routine.results(isArabic)
    Surface(
        onClick = onClick,
        enabled = routine.slug(isArabic).isNotEmpty(),
        modifier = modifier.fillMaxWidth().testTag("routine_card_${routine.id}"),
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Divider),
        shadowElevation = 1.dp
    ) {
        Column {
            if (routine.previewImages.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth().height(116.dp).background(Divider),
                    horizontalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    routine.previewImages.forEach { url ->
                        Box(Modifier.weight(1f).fillMaxHeight().background(Color.White).padding(8.dp)) {
                            AsyncImage(url, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                        }
                    }
                }
            }
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Pill(
                        if (routine.isHair) AppLanguage.text("شعر", "Hair") else AppLanguage.text("بشرة", "Skin"),
                        background = PrimaryLight,
                        color = PrimaryDark
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        AppLanguage.text("${routine.stepsCount} خطوات", "${routine.stepsCount} steps"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Primary
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    routine.name(isArabic),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink
                )
                if (intro.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(intro, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
                }
                val concerns = routine.skinConcerns.take(3)
                if (concerns.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        concerns.forEach { Pill(it.name(isArabic), background = Sand, color = TextPrimary) }
                    }
                }
                if (results.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        AppLanguage.text("النتائج: ", "Results: ") + results,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(AppLanguage.text("إجمالي الروتين", "Whole routine"), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text(
                            formatPrice(routine.totalPrice),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = Primary
                        )
                    }
                    Text(
                        AppLanguage.text("عرض الروتين", "View routine"),
                        fontWeight = FontWeight.Bold,
                        color = Primary
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = Primary, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

/** The routines that suit a shopper's quiz answers, under their product matches. */
@Composable
fun RoutineMatchesSection(
    routines: List<RoutineSummary>,
    onOpen: (RoutineSummary) -> Unit,
    onSeeAll: () -> Unit
) {
    if (routines.isEmpty()) return
    Spacer(Modifier.height(24.dp))
    Text(
        AppLanguage.text("روتينات تناسبك", "Routines for you"),
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = Ink
    )
    Text(
        AppLanguage.text("خطوات كاملة صباحًا ومساءً لنفس مشاكل بشرتك.", "Full morning and evening steps for your skin concerns."),
        color = TextSecondary,
        style = MaterialTheme.typography.bodyMedium
    )
    Spacer(Modifier.height(10.dp))
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        routines.forEach { RoutineCard(it, onClick = { onOpen(it) }) }
    }
    TextButton(onClick = onSeeAll, modifier = Modifier.testTag("quiz_see_routines")) {
        Text(AppLanguage.text("كل الروتينات", "All routines"), fontWeight = FontWeight.Bold)
    }
}

// ---------------------------------------------------------------------------------------------
// One routine
// ---------------------------------------------------------------------------------------------

private enum class StepGroup(val emoji: String) { Morning("☀️"), Evening("🌙"), Extras("📅") }

private fun StepGroup.label() = when (this) {
    StepGroup.Morning -> AppLanguage.text("الصباح", "Morning")
    StepGroup.Evening -> AppLanguage.text("المساء", "Evening")
    StepGroup.Extras -> AppLanguage.text("إضافات", "Extras")
}

/** A routine's page: what it is for, the steps by time of day, how to use each, and one button to buy it all. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoutineDetailScreen(
    state: RoutineDetailState,
    actions: CardActions,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onAddAll: (add: List<Product>, soldOut: Int) -> Unit,
    onViewCart: () -> Unit,
    modifier: Modifier = Modifier,
    /** Shares the routine's page; gets the routine's name. Only offered once the routine has loaded. */
    onShare: (title: String) -> Unit = {}
) {
    Column(modifier.fillMaxSize().background(Color.White).testTag("routine_detail_screen")) {
        BackRow(onBack, (state as? RoutineDetailState.Ready)?.let { ready ->
            { onShare(ready.routine.summary.name(AppLanguage.isArabic)) }
        })
        when (state) {
            RoutineDetailState.Loading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Primary)
            }
            RoutineDetailState.Failed -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                MessageWithAction(
                    AppLanguage.text("تعذر تحميل الروتين.", "We couldn't load this routine."),
                    AppLanguage.text("حاولي مرة أخرى", "Try again"),
                    onRetry
                )
            }
            RoutineDetailState.NotFound -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                MessageWithAction(
                    AppLanguage.text("هذا الروتين غير متاح حاليًا.", "This routine isn't available right now."),
                    AppLanguage.text("كل الروتينات", "All routines"),
                    onBack
                )
            }
            is RoutineDetailState.Ready -> RoutineContent(state.routine, actions, onAddAll, onViewCart)
        }
    }
}

@Composable
private fun BackRow(onBack: () -> Unit, onShare: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 4.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("routine_back")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, AppLanguage.text("رجوع", "Back"), tint = Ink)
        }
        Text(
            AppLanguage.text("الروتينات", "Routines"),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = Ink,
            modifier = Modifier.weight(1f)
        )
        if (onShare != null) {
            IconButton(onClick = onShare, modifier = Modifier.testTag("routine_share")) {
                Icon(Icons.Default.Share, AppLanguage.text("مشاركة", "Share"), tint = Ink)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.RoutineContent(
    routine: RoutineDetail,
    actions: CardActions,
    onAddAll: (List<Product>, Int) -> Unit,
    onViewCart: () -> Unit
) {
    val isArabic = AppLanguage.isArabic
    val summary = routine.summary
    val schedule = routine.schedule
    val groups = remember(schedule) {
        buildList {
            if (schedule.morning.isNotEmpty()) add(StepGroup.Morning)
            if (schedule.evening.isNotEmpty()) add(StepGroup.Evening)
            if (schedule.extras.isNotEmpty()) add(StepGroup.Extras)
        }
    }
    var chosen by rememberSaveable(summary.id) { mutableStateOf<String?>(null) }
    val current = groups.firstOrNull { it.name == chosen } ?: groups.firstOrNull()
    val currentSteps = when (current) {
        StepGroup.Morning -> schedule.morning
        StepGroup.Evening -> schedule.evening
        StepGroup.Extras -> schedule.extras
        null -> emptyList()
    }
    val (buyable, soldOut) = remember(routine) { purchasableProducts(routine.steps) }
    val allInCart = buyable.isNotEmpty() && buyable.all { actions.cart.qty(it.id) > 0 }
    val intro = summary.intro(isArabic)
    val results = summary.results(isArabic)
    val dos = routine.dos(isArabic)
    val donts = routine.donts(isArabic)
    val faqs = routine.faqs(isArabic)

    ProductListViewed("routine", routine.steps.map { it.product })
    LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(bottom = 16.dp)) {
        item("hero") {
            Column(
                Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Sand).padding(18.dp)
            ) {
                Pill(
                    if (summary.isHair) AppLanguage.text("روتين للشعر", "Hair routine") else AppLanguage.text("روتين للبشرة", "Skin routine"),
                    background = Color.White,
                    color = PrimaryDark
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    summary.name(isArabic),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink
                )
                if (intro.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(intro, color = TextPrimary.copy(alpha = 0.8f))
                }
                if (summary.skinTypes.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    AttributeRow(AppLanguage.text("مناسب لـ", "Made for"), summary.skinTypes.map { it.name(isArabic) })
                }
                if (summary.skinConcerns.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    AttributeRow(AppLanguage.text("يعالج", "Targets"), summary.skinConcerns.map { it.name(isArabic) })
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(AppLanguage.text("الخطوات", "Steps"), routine.steps.size.toString(), Modifier.weight(1f))
                    StatTile(AppLanguage.text("الإجمالي", "Total"), formatPrice(routine.total), Modifier.weight(1f))
                }
                if (results.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    StatTile(AppLanguage.text("النتائج المتوقعة", "Expected results"), results, Modifier.fillMaxWidth())
                }
            }
        }

        if (groups.isNotEmpty()) {
            item("schedule_title") {
                Text(
                    AppLanguage.text("جدول الروتين", "Your schedule"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 10.dp)
                )
            }
            if (groups.size > 1) {
                item("tabs") {
                    Row(Modifier.padding(horizontal = 16.dp).padding(bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        groups.forEach { group ->
                            PillChip(
                                "${group.emoji} ${group.label()}",
                                selected = group == current,
                                modifier = Modifier.testTag("routine_tab_${group.name.lowercase()}")
                            ) { chosen = group.name }
                        }
                    }
                }
            }
            itemsIndexed(currentSteps, key = { index, step -> "${current?.name}-${step.position}-$index" }) { index, step ->
                StepCard(
                    step = step,
                    number = index + 1,
                    isLast = index == currentSteps.lastIndex,
                    showSchedule = current == StepGroup.Extras,
                    actions = actions
                )
            }
        } else {
            item("empty") {
                Text(
                    AppLanguage.text("لم تتم إضافة خطوات لهذا الروتين بعد.", "This routine has no steps yet."),
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(32.dp)
                )
            }
        }

        if (dos.isNotEmpty()) item("dos") {
            DoDontCard(
                title = AppLanguage.text("افعلي", "Do"),
                lines = dos,
                good = true,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }
        if (donts.isNotEmpty()) item("donts") {
            DoDontCard(
                title = AppLanguage.text("تجنبي", "Don't"),
                lines = donts,
                good = false,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }
        if (faqs.isNotEmpty()) {
            item("faq_title") {
                Text(
                    AppLanguage.text("أسئلة شائعة", "Common questions"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 6.dp)
                )
            }
            itemsIndexed(faqs, key = { index, _ -> "faq-$index" }) { _, faq ->
                FaqRow(faq.question, faq.answer, Modifier.padding(horizontal = 16.dp))
            }
        }
    }

    if (routine.steps.isNotEmpty()) {
        Surface(shadowElevation = 8.dp, color = Color.White) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                if (soldOut.isNotEmpty()) {
                    Text(
                        AppLanguage.text(
                            "${soldOut.size} منتج غير متوفر وسيُترك خارج السلة.",
                            "${soldOut.size} out-of-stock ${if (soldOut.size == 1) "product" else "products"} will be left out."
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.padding(end = 12.dp)) {
                        Text(AppLanguage.text("الروتين كله", "Whole routine"), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text(formatPrice(routine.total), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = Ink)
                    }
                    Button(
                        onClick = { if (allInCart) onViewCart() else onAddAll(buyable, soldOut.size) },
                        enabled = buyable.isNotEmpty(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Primary),
                        modifier = Modifier.weight(1f).height(52.dp).testTag("routine_add_all")
                    ) {
                        Icon(if (allInCart) Icons.Default.Check else Icons.Default.ShoppingCart, null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            when {
                                buyable.isEmpty() -> AppLanguage.text("غير متوفر حاليًا", "Out of stock")
                                allInCart -> AppLanguage.text("الروتين في السلة، عرض السلة", "In your cart, view cart")
                                else -> AppLanguage.text("أضيفي الروتين كله للسلة", "Add the whole routine")
                            },
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AttributeRow(label: String, values: List<String>) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = TextSecondary)
        values.forEach { Pill(it, background = Color.White, color = PrimaryDark) }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(Color.White).padding(horizontal = 14.dp, vertical = 10.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = Ink)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepCard(step: RoutineStep, number: Int, isLast: Boolean, showSchedule: Boolean, actions: CardActions) {
    val isArabic = AppLanguage.isArabic
    val product = step.product
    val label = step.label(isArabic).ifEmpty { AppLanguage.text("الخطوة $number", "Step $number") }
    val amount = step.amount(isArabic)
    val instructions = step.instructions(isArabic)
    val warning = step.warning(isArabic)

    Row(Modifier.padding(horizontal = 16.dp).height(IntrinsicSize.Min)) {
        // The number and the line down to the next step.
        Column(Modifier.fillMaxHeight().padding(end = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(32.dp).clip(CircleShape).background(Primary), contentAlignment = Alignment.Center) {
                Text("$number", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
            }
            if (!isLast) Box(Modifier.padding(top = 4.dp).width(2.dp).weight(1f).background(Sage.copy(alpha = 0.5f)))
        }
        Column(Modifier.weight(1f).padding(bottom = if (isLast) 8.dp else 18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 32.dp)) {
                Text(
                    label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (step.isOptional) {
                    Spacer(Modifier.width(8.dp))
                    Pill(AppLanguage.text("اختياري", "Optional"), background = Color.White, color = Sage, border = Sage)
                }
            }
            Spacer(Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Divider),
                modifier = Modifier.fillMaxWidth().testTag("routine_step_${step.position}")
            ) {
                Column(Modifier.padding(12.dp)) {
                    Row(Modifier.clickable { actions.onOpen(product) }, verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(84.dp).clip(RoundedCornerShape(12.dp)).background(SectionBg).padding(6.dp)
                        ) {
                            AsyncImage(product.imageUrl, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                product.brand(isArabic),
                                style = MaterialTheme.typography.labelMedium,
                                color = Primary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                product.name(isArabic),
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 19.sp),
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(formatPrice(product.price), fontWeight = FontWeight.ExtraBold, color = Ink)
                                Spacer(Modifier.weight(1f))
                                StepCartControl(product, actions)
                            }
                        }
                    }

                    val chips = buildList {
                        if (showSchedule) {
                            add(periodLabel(step.period))
                            add(frequencyLabel(step))
                        }
                        if (amount.isNotEmpty()) add(AppLanguage.text("الكمية: $amount", "Amount: $amount"))
                        step.waitMinutes?.let { add(AppLanguage.text("انتظري $it دقيقة", "Wait $it min")) }
                    }
                    if (chips.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            chips.forEach { Pill(it, background = PrimaryLight, color = PrimaryDark) }
                        }
                    }
                    if (instructions.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            AppLanguage.text("طريقة الاستخدام", "How to use"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextSecondary
                        )
                        Text(instructions, style = MaterialTheme.typography.bodyMedium, color = TextPrimary.copy(alpha = 0.9f))
                    }
                    if (warning.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(AmberBg).padding(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Default.Warning, null, tint = Amber, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                AppLanguage.text("انتبهي: ", "Careful: ") + warning,
                                style = MaterialTheme.typography.bodySmall,
                                color = Amber
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepCartControl(product: Product, actions: CardActions) {
    if (!product.inStock) {
        Text(AppLanguage.text("غير متوفر", "Out of stock"), style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        return
    }
    CartStepperControl(
        qty = actions.cart.qty(product.id),
        isAdding = actions.cart.isAdding(product.id),
        onChangeQty = { actions.onChangeQty(product, it) },
        height = 36.dp,
        color = Primary,
        testTag = "routine_cart_${product.id}"
    ) {
        AddToCartIconButton(onClick = { actions.onAddToCart(product) }, color = Primary, size = 36.dp, modifier = Modifier.testTag("routine_add_${product.id}"))
    }
}

@Composable
private fun DoDontCard(title: String, lines: List<String>, good: Boolean, modifier: Modifier = Modifier) {
    val color = if (good) GoodGreen else BadRed
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(if (good) GoodBg else BadBg).padding(16.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = color)
        Spacer(Modifier.height(8.dp))
        lines.forEach { line ->
            Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.Top) {
                Icon(
                    if (good) Icons.Default.Check else Icons.Default.Close,
                    null,
                    tint = color,
                    modifier = Modifier.padding(top = 2.dp).size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(line, color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun FaqRow(question: String, answer: String, modifier: Modifier = Modifier) {
    var open by rememberSaveable(question) { mutableStateOf(false) }
    Column(modifier.fillMaxWidth().animateContentSize()) {
        Row(
            Modifier.fillMaxWidth().clickable { open = !open }.heightIn(min = 52.dp).padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(question, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.weight(1f))
            Icon(if (open) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown, null, tint = Primary)
        }
        AnimatedVisibility(open) {
            Text(answer, color = TextSecondary, modifier = Modifier.padding(bottom = 12.dp))
        }
        HorizontalDivider(color = Divider)
    }
}

// ---------------------------------------------------------------------------------------------
// Small pieces
// ---------------------------------------------------------------------------------------------

@Composable
private fun PillChip(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 40.dp),
        shape = RoundedCornerShape(50),
        color = if (selected) Primary else Color.White,
        border = BorderStroke(1.dp, if (selected) Primary else Divider)
    ) {
        Box(Modifier.padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
            Text(
                label,
                fontWeight = FontWeight.Bold,
                color = if (selected) Color.White else PrimaryDark,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun Pill(text: String, background: Color, color: Color, modifier: Modifier = Modifier, border: Color? = null) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = background,
        border = border?.let { BorderStroke(1.dp, it) }
    ) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = color
        )
    }
}

@Composable
private fun MessageWithAction(message: String, action: String, onAction: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(message, color = TextSecondary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        Button(onClick = onAction, colors = ButtonDefaults.buttonColors(containerColor = Primary)) { Text(action) }
    }
}

private fun periodLabel(period: RoutinePeriod) = when (period) {
    RoutinePeriod.AM -> AppLanguage.text("صباحًا", "Morning")
    RoutinePeriod.PM -> AppLanguage.text("مساءً", "Evening")
    RoutinePeriod.BOTH -> AppLanguage.text("صباحًا ومساءً", "Morning & evening")
}

private fun frequencyLabel(step: RoutineStep): String = when (step.frequency) {
    RoutineFrequency.DAILY -> AppLanguage.text("يوميًا", "Every day")
    RoutineFrequency.EVERY_OTHER_DAY -> AppLanguage.text("يوم بعد يوم", "Every other day")
    RoutineFrequency.TIMES_PER_WEEK -> step.timesPerWeek?.let {
        AppLanguage.text("$it مرات في الأسبوع", "$it times a week")
    } ?: AppLanguage.text("مرة في الأسبوع", "Once a week")
    RoutineFrequency.WEEKLY -> AppLanguage.text("مرة في الأسبوع", "Once a week")
    RoutineFrequency.AS_NEEDED -> AppLanguage.text("عند الحاجة", "When needed")
}
