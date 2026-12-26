package com.example.feature.product.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.feature.product.domain.model.CatalogFilters
import com.example.feature.product.domain.model.Category
import com.example.feature.product.domain.model.FilterOptions
import com.example.ui.theme.*

/** The top of the price slider; "no upper limit" sits there. */
const val PRICE_CEILING = 5000

private const val COLLAPSED_CHOICES = 12

/** One group of filters, for the quick chips above the catalog. */
enum class FilterSection { Category, Brand, Price, SkinType, Concern }

private val FilterSection.title: String
    get() = when (this) {
        FilterSection.Category -> AppLanguage.text("الفئة", "Category")
        FilterSection.Brand -> AppLanguage.text("الماركة", "Brand")
        FilterSection.Price -> AppLanguage.text("السعر", "Price")
        FilterSection.SkinType -> AppLanguage.text("نوع البشرة أو الشعر", "Skin or hair type")
        FilterSection.Concern -> AppLanguage.text("مشكلة البشرة أو الشعر", "Skin or hair concern")
    }

/** The filters with only this group emptied. */
private fun CatalogFilters.without(section: FilterSection, options: FilterOptions): CatalogFilters = when (section) {
    FilterSection.Category -> copy(categoryIds = emptySet())
    FilterSection.Brand -> copy(brandIds = emptySet())
    FilterSection.Price -> copy(minPrice = null, maxPrice = null)
    FilterSection.SkinType -> copy(skinTypeIds = emptySet())
    FilterSection.Concern -> copy(concernIds = emptySet())
}

private fun <T> Set<T>.toggle(item: T): Set<T> = if (item in this) this - item else this + item

/** Top-level categories with their children under them (the API lists children twice). */
fun categoryTree(categories: List<Category>): List<Pair<Category, List<Category>>> {
    val childIds = categories.flatMap { it.children }.map { it.id }.toSet()
    return categories.filter { it.id !in childIds }.map { it to it.children }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterSheet(
    options: FilterOptions,
    applied: CatalogFilters,
    isLoggedIn: Boolean,
    onApply: (CatalogFilters) -> Unit,
    onDismiss: () -> Unit,
    only: FilterSection? = null
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        FilterSheetContent(options, applied, isLoggedIn, onApply = { onApply(it); onDismiss() }, onDismiss = onDismiss, only = only)
    }
}

/** The same groups, in the same order, as the website's filter panel. */
@Composable
fun FilterSheetContent(
    options: FilterOptions,
    applied: CatalogFilters,
    isLoggedIn: Boolean,
    onApply: (CatalogFilters) -> Unit,
    onDismiss: () -> Unit,
    /** Show just this group, opened; null shows them all. */
    only: FilterSection? = null
) {
    var draft by remember { mutableStateOf(applied) }
    val isArabic = AppLanguage.isArabic

    // One short group needs only the height it takes.
    val height = if (only == null) Modifier.fillMaxHeight(0.92f) else Modifier.heightIn(max = 560.dp)
    Column(height.testTag("filter_sheet")) {
        Row(Modifier.padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                only?.title ?: AppLanguage.text("تصفية المنتجات", "Filter products"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Ink,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, AppLanguage.text("إغلاق", "Close"))
            }
        }

        Column(
            Modifier
                .weight(1f, fill = only == null)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            val tree = categoryTree(options.categories)
            if (only == null || only == FilterSection.Category) FilterGroup(AppLanguage.text("الفئة", "Category"), draft.categoryIds.size, startOpen = true, tag = "category") {
                tree.forEach { (parent, children) ->
                    key(parent.id) {
                        // Sub-categories stay folded so brand and price are not pushed far down.
                        var expanded by rememberSaveable {
                            mutableStateOf(children.any { it.id in draft.categoryIds })
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.weight(1f)) {
                                CheckRow(parent.name(isArabic), parent.id in draft.categoryIds) {
                                    draft = draft.copy(categoryIds = draft.categoryIds.toggle(parent.id))
                                }
                            }
                            if (children.isNotEmpty()) {
                                IconButton(
                                    onClick = { expanded = !expanded },
                                    modifier = Modifier.testTag("filter_expand_${parent.id}")
                                ) {
                                    Icon(
                                        if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                        AppLanguage.text("الأقسام الفرعية", "Sub-categories"),
                                        tint = Primary
                                    )
                                }
                            }
                        }
                        if (expanded && children.isNotEmpty()) {
                            ChoiceChips(
                                choices = children.map { it.id to it.name(isArabic) },
                                selected = draft.categoryIds,
                                modifier = Modifier.padding(start = 40.dp)
                            ) { draft = draft.copy(categoryIds = draft.categoryIds.toggle(it)) }
                        }
                    }
                }
            }

            if (only == null || only == FilterSection.Brand) FilterGroup(AppLanguage.text("الماركة", "Brand"), draft.brandIds.size, startOpen = only != null, tag = "brand") {
                var query by rememberSaveable { mutableStateOf("") }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(AppLanguage.text("ابحثي عن ماركة", "Search brands")) },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                val matches = options.brands.filter {
                    query.isBlank() || it.nameEn.contains(query.trim(), true) || it.nameAr.contains(query.trim())
                }
                ChoiceChips(
                    choices = matches.map { it.id to it.name(isArabic) },
                    selected = draft.brandIds,
                    collapse = query.isBlank()
                ) { draft = draft.copy(brandIds = draft.brandIds.toggle(it)) }
            }

            val priceSet = draft.minPrice != null || draft.maxPrice != null
            if (only == null || only == FilterSection.Price) FilterGroup(AppLanguage.text("السعر", "Price"), if (priceSet) 1 else 0, startOpen = true, tag = "price") {
                PriceFields(draft) { min, max -> draft = draft.copy(minPrice = min, maxPrice = max) }
            }

            val offers = listOf(draft.onSale, draft.recommended, draft.inStock).count { it }
            if (only == null) FilterGroup(AppLanguage.text("العروض", "Offers"), offers, startOpen = true, tag = "offers") {
                CheckRow(AppLanguage.text("المتوفر فقط", "In stock only"), draft.inStock) {
                    draft = draft.copy(inStock = !draft.inStock)
                }
                CheckRow(AppLanguage.text("المنتجات المخفضة فقط", "Discounted only"), draft.onSale) {
                    draft = draft.copy(onSale = !draft.onSale)
                }
                // Ranked from the saved beauty profile, so only a signed-in shopper can use it.
                if (isLoggedIn) {
                    CheckRow(AppLanguage.text("الموصى بها لبشرتك", "Recommended for your skin"), draft.recommended) {
                        draft = draft.copy(recommended = !draft.recommended)
                    }
                }
            }

            val skin_typeIds = options.skinTypes.map { it.id }.toSet()
            if (only == null || only == FilterSection.SkinType) FilterGroup(AppLanguage.text("نوع البشرة", "Skin type"), draft.skinTypeIds.count { it in skin_typeIds }, startOpen = only != null, tag = "skin_type") {
                ChoiceChips(options.skinTypes.map { it.id to it.name(isArabic) }, draft.skinTypeIds) {
                    draft = draft.copy(skinTypeIds = draft.skinTypeIds.toggle(it))
                }
            }

            val concernIds = options.skinConcerns.map { it.id }.toSet()
            if (only == null || only == FilterSection.Concern) FilterGroup(AppLanguage.text("مشاكل البشرة", "Skin concern"), draft.concernIds.count { it in concernIds }, startOpen = only != null, tag = "concern") {
                ChoiceChips(options.skinConcerns.map { it.id to it.name(isArabic) }, draft.concernIds, collapse = true) {
                    draft = draft.copy(concernIds = draft.concernIds.toggle(it))
                }
            }

            // Server lists; hidden while empty (e.g. an older backend).
            if (options.hairTypes.isNotEmpty() && (only == null || only == FilterSection.SkinType)) {
                val hair_typeIds = options.hairTypes.map { it.id }.toSet()
                FilterGroup(AppLanguage.text("نوع الشعر", "Hair type"), draft.skinTypeIds.count { it in hair_typeIds }, startOpen = only != null, tag = "hair_type") {
                    ChoiceChips(options.hairTypes.map { it.id to it.name(isArabic) }, draft.skinTypeIds) {
                        draft = draft.copy(skinTypeIds = draft.skinTypeIds.toggle(it))
                    }
                }
            }
            if (options.hairConcerns.isNotEmpty() && (only == null || only == FilterSection.Concern)) {
                val hair_concernIds = options.hairConcerns.map { it.id }.toSet()
                FilterGroup(AppLanguage.text("مشاكل الشعر", "Hair concern"), draft.concernIds.count { it in hair_concernIds }, startOpen = only != null, tag = "hair_concern") {
                    ChoiceChips(options.hairConcerns.map { it.id to it.name(isArabic) }, draft.concernIds, collapse = true) {
                        draft = draft.copy(concernIds = draft.concernIds.toggle(it))
                    }
                }
            }
        }

        HorizontalDivider(color = Divider)
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = { draft = if (only == null) CatalogFilters() else draft.without(only, options) },
                enabled = if (only == null) draft.count > 0 else draft != draft.without(only, options),
                modifier = Modifier.weight(1f).height(48.dp).testTag("filters_clear")
            ) { Text(if (only == null) AppLanguage.text("مسح الكل", "Clear all") else AppLanguage.text("مسح", "Clear")) }
            Button(
                onClick = { onApply(draft) },
                modifier = Modifier.weight(1.6f).height(48.dp).testTag("filters_apply")
            ) { Text(AppLanguage.text("عرض النتائج", "Show results"), fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
private fun FilterGroup(
    title: String,
    selectedCount: Int,
    startOpen: Boolean = false,
    tag: String,
    content: @Composable ColumnScope.() -> Unit
) {
    var open by rememberSaveable { mutableStateOf(startOpen || selectedCount > 0) }
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { open = !open }
            .heightIn(min = 52.dp)
            .testTag("filter_group_$tag"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.weight(1f))
        if (selectedCount > 0) {
            Badge(containerColor = Primary) { Text("$selectedCount") }
            Spacer(Modifier.width(8.dp))
        }
        Icon(if (open) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown, null, tint = TextSecondary)
    }
    if (open) Column(Modifier.padding(bottom = 8.dp), content = content)
    HorizontalDivider(color = Divider)
}

@Composable
private fun CheckRow(label: String, checked: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onToggle).heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = { onToggle() })
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

/** Wrapping chips; long lists start short, keeping what is already picked in sight. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChoiceChips(
    choices: List<Pair<Int, String>>,
    selected: Set<Int>,
    modifier: Modifier = Modifier,
    collapse: Boolean = false,
    onToggle: (Int) -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val short = collapse && !expanded && choices.size > COLLAPSED_CHOICES
    val shown = if (short) {
        (choices.filter { it.first in selected } + choices).distinctBy { it.first }.take(COLLAPSED_CHOICES)
    } else {
        choices
    }
    FlowRow(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        shown.forEach { (id, label) ->
            FilterChip(
                selected = id in selected,
                onClick = { onToggle(id) },
                label = { Text(label) },
                leadingIcon = if (id in selected) {
                    { Icon(Icons.Default.Check, null, Modifier.size(16.dp)) }
                } else null,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Primary,
                    selectedLabelColor = androidx.compose.ui.graphics.Color.White,
                    selectedLeadingIconColor = androidx.compose.ui.graphics.Color.White
                )
            )
        }
    }
    if (collapse && choices.size > COLLAPSED_CHOICES) {
        TextButton(onClick = { expanded = !expanded }) {
            Text(
                if (expanded) AppLanguage.text("عرض أقل", "Show less")
                else AppLanguage.text("عرض الكل (${choices.size})", "Show all (${choices.size})")
            )
        }
    }
}

@Composable
private fun PriceFields(filters: CatalogFilters, onChange: (Int?, Int?) -> Unit) {
    fun digits(text: String) = text.filter { it.isDigit() }.take(5).toIntOrNull()
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = filters.minPrice?.toString().orEmpty(),
            onValueChange = { onChange(digits(it), filters.maxPrice) },
            label = { Text(AppLanguage.text("من (ج.م)", "Min (EGP)")) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = filters.maxPrice?.toString().orEmpty(),
            onValueChange = { onChange(filters.minPrice, digits(it)) },
            label = { Text(AppLanguage.text("إلى (ج.م)", "Max (EGP)")) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f)
        )
    }
    val low = (filters.minPrice ?: 0).coerceIn(0, PRICE_CEILING)
    val high = (filters.maxPrice ?: PRICE_CEILING).coerceIn(low, PRICE_CEILING)
    RangeSlider(
        value = low.toFloat()..high.toFloat(),
        onValueChange = { range ->
            // Snap to 50 EGP; the ends mean "no limit".
            val min = (range.start / 50).toInt() * 50
            val max = (range.endInclusive / 50).toInt() * 50
            onChange(min.takeIf { it > 0 }, max.takeIf { it < PRICE_CEILING })
        },
        valueRange = 0f..PRICE_CEILING.toFloat()
    )
}
