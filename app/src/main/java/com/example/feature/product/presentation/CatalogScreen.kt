package com.example.feature.product.presentation

import com.example.ui.components.ProductListViewed
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.formatPrice
import com.example.feature.product.domain.model.CatalogFilters
import com.example.feature.product.domain.model.FilterOptions
import com.example.ui.components.CardActions
import com.example.ui.components.ProductCard
import com.example.ui.theme.*

/** One applied filter: its label and the filters left after removing it. */
private data class Pill(val label: String, val without: CatalogFilters)

private fun pills(filters: CatalogFilters, options: FilterOptions): List<Pill> {
    val isArabic = AppLanguage.isArabic
    val categories = options.categories.associate { it.id to it.name(isArabic) }
    val brands = options.brands.associate { it.id to it.name(isArabic) }
    val skinTypes = (options.skinTypes + options.hairTypes).associate { it.id to it.name(isArabic) }
    val concerns = (options.skinConcerns + options.hairConcerns).associate { it.id to it.name(isArabic) }
    return buildList {
        if (filters.onSale) add(Pill(AppLanguage.text("المخفضة فقط", "Discounted"), filters.copy(onSale = false)))
        if (filters.inStock) add(Pill(AppLanguage.text("المتوفر فقط", "In stock"), filters.copy(inStock = false)))
        if (filters.recommended) add(Pill(AppLanguage.text("موصى بها", "Recommended"), filters.copy(recommended = false)))
        filters.categoryIds.forEach {
            add(Pill(categories[it] ?: "#$it", filters.copy(categoryIds = filters.categoryIds - it)))
        }
        filters.brandIds.forEach { add(Pill(brands[it] ?: "#$it", filters.copy(brandIds = filters.brandIds - it))) }
        filters.skinTypeIds.forEach {
            add(Pill(skinTypes[it] ?: "#$it", filters.copy(skinTypeIds = filters.skinTypeIds - it)))
        }
        filters.concernIds.forEach {
            add(Pill(concerns[it] ?: "#$it", filters.copy(concernIds = filters.concernIds - it)))
        }
        if (filters.minPrice != null || filters.maxPrice != null) {
            val from = filters.minPrice?.let { formatPrice(it.toDouble()) }
            val to = filters.maxPrice?.let { formatPrice(it.toDouble()) }
            val label = when {
                from != null && to != null -> "$from - $to"
                from != null -> AppLanguage.text("من $from", "From $from")
                else -> AppLanguage.text("حتى $to", "Up to $to")
            }
            add(Pill(label, filters.copy(minPrice = null, maxPrice = null)))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(
    uiState: ProductUiState,
    isLoggedIn: Boolean,
    actions: CardActions,
    onSearchChanged: (String) -> Unit,
    onFiltersChanged: (CatalogFilters) -> Unit,
    onOpenQuiz: () -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    /** The header's search icon was tapped: show the field and open the keyboard. */
    focusSearch: Boolean = false,
    onSearchFocused: () -> Unit = {},
    /** Opens this filter group on arrival (the home page's "shop by concern"). */
    openSection: FilterSection? = null,
    onSectionOpened: () -> Unit = {}
) {
    var showFilters by remember { mutableStateOf(false) }
    var section by remember { mutableStateOf<FilterSection?>(null) }
    LaunchedEffect(openSection) {
        if (openSection == null) return@LaunchedEffect
        section = openSection
        showFilters = true
        onSectionOpened()
    }
    val focus = LocalFocusManager.current
    val gridState = rememberLazyGridState()
    val favoriteIds = uiState.favorites.map { it.id }.toSet()
    val filters = uiState.filters

    // A new search or filter starts from the top of the results.
    LaunchedEffect(filters, uiState.searchQuery) { gridState.scrollToItem(0) }

    val searchFocus = remember { FocusRequester() }
    LaunchedEffect(focusSearch) {
        if (!focusSearch) return@LaunchedEffect
        withFrameNanos { }
        runCatching { searchFocus.requestFocus() } // never worth a crash
        onSearchFocused()
    }

    if (!uiState.isLoading) ProductListViewed("catalog", uiState.products)

    if (showFilters) {
        FilterSheet(uiState.options, filters, isLoggedIn, onApply = onFiltersChanged, onDismiss = { showFilters = false }, only = section)
    }

    fun openFilters(group: FilterSection?) {
        focus.clearFocus()
        section = group
        showFilters = true
    }

    Column(modifier.fillMaxSize().background(SectionBg)) {
        // Search and filters stay put while the results scroll under them.
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
            Column(Modifier.padding(vertical = 8.dp)) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchChanged,
                    placeholder = { Text(AppLanguage.text("ابحثي عن منتج أو ماركة", "Search products or brands")) },
                    leadingIcon = { Icon(Icons.Default.Search, null, tint = Primary) },
                    trailingIcon = if (uiState.searchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { onSearchChanged(""); focus.clearFocus() }) {
                                Icon(Icons.Default.Clear, AppLanguage.text("مسح البحث", "Clear search"))
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                        .focusRequester(searchFocus).testTag("search_input")
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    item {
                        QuickChip(
                            AppLanguage.text("تصفية", "Filters") + if (filters.count > 0) " (${filters.count})" else "",
                            selected = filters.count > 0,
                            opens = true,
                            modifier = Modifier.testTag("filters_button")
                        ) { openFilters(null) }
                    }
                    item {
                        QuickChip(AppLanguage.text("نوع البشرة", "Skin type"), filters.skinTypeIds.isNotEmpty(), opens = true) {
                            openFilters(FilterSection.SkinType)
                        }
                    }
                    item {
                        QuickChip(AppLanguage.text("المشكلة", "Concern"), filters.concernIds.isNotEmpty(), opens = true) {
                            openFilters(FilterSection.Concern)
                        }
                    }
                    item {
                        QuickChip(AppLanguage.text("الماركة", "Brand"), filters.brandIds.isNotEmpty(), opens = true) {
                            openFilters(FilterSection.Brand)
                        }
                    }
                    item {
                        QuickChip(AppLanguage.text("السعر", "Price"), filters.minPrice != null || filters.maxPrice != null, opens = true) {
                            openFilters(FilterSection.Price)
                        }
                    }
                    item {
                        QuickChip(AppLanguage.text("العروض", "On sale"), filters.onSale) {
                            onFiltersChanged(filters.copy(onSale = !filters.onSale))
                        }
                    }
                    item {
                        QuickChip(AppLanguage.text("المتوفر فقط", "In stock"), filters.inStock) {
                            onFiltersChanged(filters.copy(inStock = !filters.inStock))
                        }
                    }
                    item {
                        QuickChip(AppLanguage.text("اختبار البشرة", "Skin quiz"), false, modifier = Modifier.testTag("catalog_quiz_btn"), onClick = onOpenQuiz)
                    }
                }
                val applied = pills(filters, uiState.options)
                if (applied.isNotEmpty()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(applied) { pill ->
                            InputChip(
                                selected = true,
                                onClick = { onFiltersChanged(pill.without) },
                                label = { Text(pill.label) },
                                trailingIcon = {
                                    Icon(Icons.Default.Close, AppLanguage.text("إزالة", "Remove"), Modifier.size(14.dp))
                                }
                            )
                        }
                        item {
                            TextButton(onClick = { onFiltersChanged(CatalogFilters()) }) {
                                Text(AppLanguage.text("مسح الكل", "Clear all"), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                if (!uiState.isLoading && uiState.error == null) {
                    Text(
                        AppLanguage.text("${uiState.totalProducts} منتج", "${uiState.totalProducts} products"),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(horizontal = 20.dp).testTag("result_count")
                    )
                }
            }
        }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        state = gridState,
        modifier = Modifier.weight(1f).fillMaxWidth(),
        // Room at the bottom so the gift button never covers the last cards' buttons.
        contentPadding = PaddingValues(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 88.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when {
            uiState.isLoading -> item(span = { GridItemSpan(2) }) {
                Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            uiState.products.isEmpty() -> item(span = { GridItemSpan(2) }) {
                Column(
                    Modifier.fillMaxWidth().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        uiState.error ?: AppLanguage.text("لا توجد منتجات بهذا البحث أو الفلاتر.", "No products match."),
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(12.dp))
                    if (uiState.error != null) {
                        Button(onClick = onRetry) { Text(AppLanguage.text("إعادة المحاولة", "Retry")) }
                    } else {
                        Button(onClick = { onSearchChanged(""); onFiltersChanged(CatalogFilters()) }) {
                            Text(AppLanguage.text("مسح البحث والفلاتر", "Clear search and filters"))
                        }
                    }
                }
            }
            else -> {
                itemsIndexed(uiState.products, key = { _, p -> p.id }, contentType = { _, _ -> "product" }) { index, product ->
                    if (index == uiState.products.lastIndex) {
                        LaunchedEffect(uiState.products.size) { onLoadMore() }
                    }
                    ProductCard(product, product.id in favoriteIds, actions)
                }
                if (uiState.isLoadingMore) {
                    item(span = { GridItemSpan(2) }) {
                        Box(Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }
            }
        }
    }
    }
}

/** A filter shortcut; [opens] marks the ones that show a sheet rather than switch on and off. */
@Composable
private fun QuickChip(label: String, selected: Boolean, modifier: Modifier = Modifier, opens: Boolean = false, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        trailingIcon = if (opens) {
            { Icon(Icons.Default.KeyboardArrowDown, null, Modifier.size(16.dp)) }
        } else null,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
    )
}
