package com.example.feature.product.presentation

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.feature.product.domain.model.Brand
import com.example.feature.product.domain.model.Category
import com.example.feature.product.domain.model.FilterOption
import com.example.feature.product.domain.model.Product
import com.example.ui.theme.Accent
import com.example.ui.theme.HeartColor
import com.example.ui.theme.Primary
import com.example.ui.theme.PrimaryLight
import com.example.ui.theme.StarColor
import com.example.ui.theme.TextSecondary
import com.example.ui.components.AddToCartIconButton
import com.example.ui.components.CartSnapshot
import com.example.ui.components.CartStepperControl

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductGridScreen(
    uiState: ProductUiState,
    isArabic: Boolean,
    onProductSelected: (String) -> Unit,
    onCategorySelected: (String?) -> Unit,
    onBrandSelected: (String?) -> Unit,
    onSearchChanged: (String) -> Unit,
    onToggleSkinMatch: () -> Unit,
    onToggleFavorite: (Product) -> Unit,
    onAddToCart: (Product) -> Unit,
    onNavigateToProfile: () -> Unit,
    onUpdateFilters: (
        search: String,
        brands: Set<String>,
        categories: Set<String>,
        minPrice: Float,
        maxPrice: Float,
        discountsOnly: Boolean,
        recommendedOnly: Boolean,
        skinTypes: Set<String>,
        concerns: Set<String>,
        hairTypes: Set<Int>,
        hairConcerns: Set<Int>
    ) -> Unit,
    onClearAllFilters: () -> Unit,
    onRemoveDiscountFilter: () -> Unit,
    onLoadMore: () -> Unit = {},
    onRetry: () -> Unit = {},
    modifier: Modifier = Modifier,
    cart: CartSnapshot = CartSnapshot(),
    onChangeQty: (Product, Int) -> Unit = { _, _ -> }
) {
    // O(1) favorite lookups per card instead of scanning the favorites list for every item.
    val favoriteIds = remember(uiState.favorites) { uiState.favorites.mapTo(HashSet()) { it.id } }
    var showNoProfileDialog by remember { mutableStateOf(false) }
    var showFilterDialog by remember { mutableStateOf(false) }

    if (showFilterDialog) {
        FilterDialog(
            uiState = uiState,
            isArabic = isArabic,
            onDismiss = { showFilterDialog = false },
            onApply = onUpdateFilters,
            onClear = onClearAllFilters
        )
    }

    if (showNoProfileDialog) {
        AlertDialog(
            onDismissRequest = { showNoProfileDialog = false },
            confirmButton = {
                Button(
                    onClick = {
                        showNoProfileDialog = false
                        onNavigateToProfile()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Primary)
                ) {
                    Text(if (isArabic) "إنشاء الملف" else "Create Profile")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNoProfileDialog = false }) {
                    Text(if (isArabic) "إلغاء" else "Cancel", color = Primary)
                }
            },
            title = {
                Text(
                    text = if (isArabic) "الملف الشخصي غير مكتمل" else "Incomplete Profile",
                    fontWeight = FontWeight.Bold,
                    color = Primary
                )
            },
            text = {
                Text(
                    text = if (isArabic) {
                        "يرجى تحديد نوع بشرتك في قسم الملف الشخصي أولاً لتتمكن من استخدام خاصية مطابقة البشرة (Skin Match)!"
                    } else {
                        "Please specify your skin type in the Profile section first to enable the customized Skin Match feature!"
                    }
                )
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Search & Skin Match Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Search Input
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchChanged,
                placeholder = {
                    Text(
                        text = stringResource(R.string.search_hint),
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = Primary
                    )
                },
                trailingIcon = if (uiState.searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { onSearchChanged("") }) {
                            Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear")
                        }
                    }
                } else null,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("search_input"),
                singleLine = true,
                shape = RoundedCornerShape(26.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Primary,
                    unfocusedBorderColor = PrimaryLight,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                )
            )

            // Skin Match Filter Button
            val isProfileComplete = uiState.userBeautyProfile.isComplete()
            IconButton(
                onClick = {
                    if (isProfileComplete) {
                        onToggleSkinMatch()
                    } else {
                        showNoProfileDialog = true
                    }
                },
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(
                        if (uiState.isSkinMatchActive) Accent else PrimaryLight
                    )
                    .border(
                        width = 1.dp,
                        color = if (uiState.isSkinMatchActive) Accent else Primary,
                        shape = CircleShape
                    )
                    .testTag("skin_match_toggle")
            ) {
                Icon(
                    imageVector = Icons.Default.Face,
                    contentDescription = stringResource(R.string.skin_match),
                    tint = if (uiState.isSkinMatchActive) Color.White else Primary
                )
            }
        }

        // Active filters row
        if (uiState.isSkinMatchActive && uiState.userBeautyProfile.isComplete()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                colors = CardDefaults.cardColors(containerColor = Accent.copy(alpha = 0.15f)),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = Accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isArabic) {
                            "تمت تصفية المنتجات لتناسب بشرتك الـ ${uiState.userBeautyProfile.skinType}"
                        } else {
                            "Showing products matching your ${uiState.userBeautyProfile.skinType} skin"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Spacer and full-width filters button
        Spacer(modifier = Modifier.height(10.dp))

        // Full width-ish Filters Button
        val activeFiltersCount = uiState.activeFiltersCount()
        Button(
            onClick = { showFilterDialog = true },
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (activeFiltersCount > 0) Primary else PrimaryLight.copy(alpha = 0.5f),
                contentColor = if (activeFiltersCount > 0) Color.White else Primary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .height(48.dp)
                .testTag("filters_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.List,
                    contentDescription = "Filter Icon",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isArabic) {
                        if (activeFiltersCount > 0) "تصفية المنتجات ($activeFiltersCount)" else "تصفية المنتجات"
                    } else {
                        if (activeFiltersCount > 0) "Filter Products ($activeFiltersCount)" else "Filter Products"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Row containing Screen title & Dynamic product count
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isArabic) "جميع المنتجات" else "All Products",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Primary
            )
            
            Text(
                text = if (isArabic) {
                    "يُعرض ${uiState.products.size} من ${uiState.totalProducts} منتج"
                } else {
                    "Showing ${uiState.products.size} of ${uiState.totalProducts} products"
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                fontWeight = FontWeight.Medium
            )
        }

        // Active Filter Chips List (horizontal row of filters that can be dismissed)
        val activeFilters = uiState.activeFiltersCount() > 0
        if (activeFilters) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Discount Filter Chip
                if (uiState.filterDiscountsOnly) {
                    item {
                        InputChip(
                            selected = true,
                            onClick = onRemoveDiscountFilter,
                            label = { Text(if (isArabic) "خصومات فقط" else "Discounts only") },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Remove filter",
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        )
                    }
                }

                // Recommended Filter Chip
                if (uiState.filterRecommendedOnly) {
                    item {
                        InputChip(
                            selected = true,
                            onClick = {
                                onUpdateFilters(
                                    uiState.filterSearchQuery,
                                    uiState.filterSelectedBrands,
                                    uiState.filterSelectedCategories,
                                    uiState.filterMinPrice,
                                    uiState.filterMaxPrice,
                                    uiState.filterDiscountsOnly,
                                    false, // Disable recommended
                                    uiState.filterSelectedSkinTypes,
                                    uiState.filterSelectedConcerns,
                                    uiState.filterSelectedHairTypes,
                                    uiState.filterSelectedHairConcerns
                                )
                            },
                            label = { Text(if (isArabic) "موصى به" else "Recommended") },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Remove filter",
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        )
                    }
                }

                // Brand Filter Chips
                uiState.filterSelectedBrands.forEach { brand ->
                    item {
                        InputChip(
                            selected = true,
                            onClick = {
                                onUpdateFilters(
                                    uiState.filterSearchQuery,
                                    uiState.filterSelectedBrands - brand,
                                    uiState.filterSelectedCategories,
                                    uiState.filterMinPrice,
                                    uiState.filterMaxPrice,
                                    uiState.filterDiscountsOnly,
                                    uiState.filterRecommendedOnly,
                                    uiState.filterSelectedSkinTypes,
                                    uiState.filterSelectedConcerns,
                                    uiState.filterSelectedHairTypes,
                                    uiState.filterSelectedHairConcerns
                                )
                            },
                            label = { Text(uiState.brands.firstOrNull { it.nameEn == brand }?.name(isArabic) ?: brand) },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Remove filter",
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        )
                    }
                }

                // Category Filter Chips
                uiState.filterSelectedCategories.forEach { category ->
                    item {
                        InputChip(
                            selected = true,
                            onClick = {
                                onUpdateFilters(
                                    uiState.filterSearchQuery,
                                    uiState.filterSelectedBrands,
                                    uiState.filterSelectedCategories - category,
                                    uiState.filterMinPrice,
                                    uiState.filterMaxPrice,
                                    uiState.filterDiscountsOnly,
                                    uiState.filterRecommendedOnly,
                                    uiState.filterSelectedSkinTypes,
                                    uiState.filterSelectedConcerns,
                                    uiState.filterSelectedHairTypes,
                                    uiState.filterSelectedHairConcerns
                                )
                            },
                            label = { Text(uiState.categories.firstOrNull { it.nameEn == category }?.name(isArabic) ?: category) },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Remove filter",
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        )
                    }
                }

                // Clear All Button as a trailing chip
                item {
                    TextButton(
                        onClick = onClearAllFilters,
                        colors = ButtonDefaults.textButtonColors(contentColor = Accent),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Text(
                            text = if (isArabic) "مسح الكل" else "Clear All",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Product Grid or Empty State
        if (uiState.isLoading) {
            Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Primary)
            }
        } else if (uiState.products.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = Primary.copy(alpha = 0.2f),
                        modifier = Modifier.size(72.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = uiState.error
                            ?: if (isArabic) "لم نجد أي منتجات تطابق بحثكِ." else "No products found matching your search.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    if (uiState.error != null) {
                        TextButton(onClick = onRetry) {
                            Text(if (isArabic) "إعادة المحاولة" else "Retry", color = Primary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 12.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(
                    uiState.products,
                    key = { _, p -> p.id },
                    contentType = { _, _ -> "product" }
                ) { index, product ->
                    if (index == uiState.products.lastIndex) {
                        LaunchedEffect(uiState.products.size) { onLoadMore() }
                    }
                    ProductCard(
                        product = product,
                        isArabic = isArabic,
                        isFavorite = product.id in favoriteIds,
                        onProductClick = { onProductSelected(product.id) },
                        onFavoriteClick = { onToggleFavorite(product) },
                        onAddToCartClick = { onAddToCart(product) },
                        cartQty = cart.qty(product.id),
                        isAddingToCart = cart.isAdding(product.id),
                        onChangeQty = { qty -> onChangeQty(product, qty) }
                    )
                }
            }
        }
    }
}

@Composable
fun CategoryChip(
    name: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    FilterChip(
        selected = isSelected,
        onClick = onClick,
        label = { Text(name, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = Primary,
            selectedLabelColor = Color.White,
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = isSelected,
            borderColor = PrimaryLight,
            selectedBorderColor = Primary,
            borderWidth = 1.dp
        ),
        modifier = Modifier.testTag(testTag)
    )
}

@Composable
fun BrandChip(
    name: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    FilterChip(
        selected = isSelected,
        onClick = onClick,
        label = { Text(name, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = Accent,
            selectedLabelColor = Color.White,
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = isSelected,
            borderColor = PrimaryLight,
            selectedBorderColor = Accent,
            borderWidth = 1.dp
        ),
        modifier = Modifier.testTag(testTag)
    )
}

@Composable
fun ProductCard(
    product: Product,
    isArabic: Boolean,
    isFavorite: Boolean,
    onProductClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    onAddToCartClick: () -> Unit,
    cartQty: Int = 0,
    isAddingToCart: Boolean = false,
    onChangeQty: (Int) -> Unit = {}
) {
    val hasDiscount = product.hasDiscount
    val isRecommended = product.isRecommended
    
    // Like the website, a recommendation wins over a discount for the card highlight.
    val borderColor = when {
        isRecommended -> Color(0xFF1A8077) // Teal Green for recommended
        hasDiscount -> Color(0xFFD35E4E) // Coral Red for discounts
        else -> Color.Transparent
    }

    val borderWidth = when {
        isRecommended -> 2.dp
        hasDiscount -> 1.5.dp
        else -> 0.dp
    }

    fun formatPrice(priceVal: Double): String {
        val priceStr = "${priceVal.toInt()}"
        return if (isArabic) {
            val arabicPrice = priceStr.map { char ->
                when (char) {
                    '0' -> '٠'
                    '1' -> '١'
                    '2' -> '٢'
                    '3' -> '٣'
                    '4' -> '٤'
                    '5' -> '٥'
                    '6' -> '٦'
                    '7' -> '٧'
                    '8' -> '٨'
                    '9' -> '٩'
                    else -> char
                }
            }.joinToString("")
            "$arabicPrice ج.م."
        } else {
            "EGP ${priceVal.toInt()}"
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onProductClick() }
            .testTag("product_card_${product.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = if (borderWidth > 0.dp) androidx.compose.foundation.BorderStroke(borderWidth, borderColor) else null
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column {
                // Product Image
                AsyncImage(
                    model = product.imageUrl,
                    contentDescription = product.name(isArabic),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .background(PrimaryLight),
                    contentScale = ContentScale.Crop
                )

                Column(modifier = Modifier.padding(10.dp)) {
                    // Brand in Teal
                    Text(
                        text = product.brand(isArabic),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF1A8077),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = if (isArabic) TextAlign.End else TextAlign.Start
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    // Title
                    Text(
                        text = product.name(isArabic),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .height(36.dp)
                            .fillMaxWidth(),
                        textAlign = if (isArabic) TextAlign.End else TextAlign.Start
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Rating
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = if (isArabic) Arrangement.End else Arrangement.Start,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (!product.inStock) {
                            Text(
                                text = if (isArabic) "غير متوفر حالياً" else "Out of stock",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold
                            )
                        } else if (product.reviewsCount == 0) {
                            Spacer(modifier = Modifier.height(16.dp))
                        } else if (isArabic) {
                            if (product.reviewsCount > 0) {
                                Text(
                                    text = "(${product.reviewsCount})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            Text(
                                text = product.rating.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = StarColor,
                                modifier = Modifier.size(12.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = StarColor,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = product.rating.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                            if (product.reviewsCount > 0) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "(${product.reviewsCount})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Price & Buttons Section
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (isArabic) {
                            // Buttons on Left: cart + buy, or the quantity stepper once in the cart
                            ProductCardCartButtons(
                                product = product,
                                buyLabel = "شراء",
                                cartFirst = true,
                                cartQty = cartQty,
                                isAdding = isAddingToCart,
                                onAdd = onAddToCartClick,
                                onChangeQty = onChangeQty
                            )

                            // Price on Right
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = formatPrice(product.price),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Primary
                                )
                                if (hasDiscount) {
                                    val originalPrice = product.originalPrice
                                    Text(
                                        text = formatPrice(originalPrice),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough
                                        ),
                                        color = TextSecondary,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                            }
                        } else {
                            // Price on Left
                            Column(horizontalAlignment = Alignment.Start) {
                                Text(
                                    text = formatPrice(product.price),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Primary
                                )
                                if (hasDiscount) {
                                    val originalPrice = product.originalPrice
                                    Text(
                                        text = formatPrice(originalPrice),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough
                                        ),
                                        color = TextSecondary,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                            }

                            // Buttons on Right: buy + cart, or the quantity stepper once in the cart
                            ProductCardCartButtons(
                                product = product,
                                buyLabel = "Buy",
                                cartFirst = false,
                                cartQty = cartQty,
                                isAdding = isAddingToCart,
                                onAdd = onAddToCartClick,
                                onChangeQty = onChangeQty
                            )
                        }
                    }
                }
            }

            // Badges overlay top-left: "Recommended" first, then the discount (both can show).
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (isRecommended) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF1A8077))
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .testTag("recommended_badge_${product.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (isArabic) "موصى به" else "Recommended",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                if (hasDiscount) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(topStart = 12.dp, bottomEnd = 12.dp, topEnd = 4.dp, bottomStart = 4.dp))
                            .background(Color(0xFFEA5455))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "\u200E-${product.discountPercentage ?: 0}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Favorite button top-right
            IconButton(
                onClick = onFavoriteClick,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.9f))
                    .testTag("favorite_btn_${product.id}")
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (isFavorite) HeartColor else TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun ProductCardCartButtons(
    product: Product,
    buyLabel: String,
    cartFirst: Boolean,
    cartQty: Int,
    isAdding: Boolean,
    onAdd: () -> Unit,
    onChangeQty: (Int) -> Unit
) {
    CartStepperControl(
        qty = cartQty,
        isAdding = isAdding,
        onChangeQty = onChangeQty,
        testTag = "card_cart_${product.id}"
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val cart: @Composable () -> Unit = {
                AddToCartIconButton(
                    onClick = onAdd,
                    modifier = Modifier.testTag("add_to_cart_btn_${product.id}")
                )
            }
            if (cartFirst) cart()
            Box(
                modifier = Modifier
                    .height(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFD35E4E))
                    .clickable { onAdd() }
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = buyLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
            if (!cartFirst) cart()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailsScreen(
    product: Product,
    isArabic: Boolean,
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToCart: () -> Unit,
    modifier: Modifier = Modifier,
    cartQty: Int = 0,
    isAddingToCart: Boolean = false,
    onChangeQty: (Int) -> Unit = {},
    onViewCart: () -> Unit = {}
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(product.brand(isArabic), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (isFavorite) HeartColor else MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        modifier = modifier.testTag("product_details_screen")
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                // Product gallery: every image and video, swipeable, tap for full screen.
                val gallery = remember(product.id, product.media, product.imageUrl) { product.gallery() }
                ProductMediaGallery(
                    media = gallery,
                    contentDescription = product.name(isArabic),
                    height = 300.dp
                )

                Column(modifier = Modifier.padding(16.dp)) {
                    // Brand & Category
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = product.brand(isArabic),
                            style = MaterialTheme.typography.titleMedium,
                            color = Accent,
                            fontWeight = FontWeight.Bold
                        )
                        if (product.category(isArabic).isNotEmpty()) {
                            Text(
                                text = product.category(isArabic),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Title
                    Text(
                        text = product.name(isArabic),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Price & Rating
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isArabic) {
                                "${product.price.toInt()} ج.م"
                            } else {
                                "EGP ${product.price.toInt()}"
                            },
                            style = MaterialTheme.typography.displayMedium,
                            fontWeight = FontWeight.Bold,
                            color = Primary
                        )

                        if (product.reviewsCount > 0) Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = StarColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = product.rating.toString(),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "(${product.reviewsCount} ${if (isArabic) "تقييم" else "reviews"})",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Skin Suitability Badges
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (product.skinType(isArabic).isNotEmpty()) {
                            AssistChip(
                                onClick = {},
                                label = { Text(product.skinType(isArabic)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Face,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    labelColor = Primary,
                                    leadingIconContentColor = Primary
                                )
                            )
                        }
                        if (product.skinConcern(isArabic).isNotEmpty()) {
                            AssistChip(
                                onClick = {},
                                label = { Text(product.skinConcern(isArabic)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    labelColor = Accent,
                                    leadingIconContentColor = Accent
                                )
                            )
                        }
                        // Hair products: their types/concerns come in hairTypes/hairConcerns.
                        if (product.hairType(isArabic).isNotEmpty()) {
                            AssistChip(
                                onClick = {},
                                label = { Text("${stringResource(R.string.hair_type)}: ${product.hairType(isArabic)}") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Face,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    labelColor = Primary,
                                    leadingIconContentColor = Primary
                                )
                            )
                        }
                        if (product.hairConcern(isArabic).isNotEmpty()) {
                            AssistChip(
                                onClick = {},
                                label = { Text("${stringResource(R.string.hair_concern)}: ${product.hairConcern(isArabic)}") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    labelColor = Accent,
                                    leadingIconContentColor = Accent
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Divider(color = MaterialTheme.colorScheme.surfaceVariant)
                    Spacer(modifier = Modifier.height(16.dp))

                    // Description
                    Text(
                        text = if (isArabic) "الوصف" else "Description",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = product.description(isArabic),
                        style = MaterialTheme.typography.bodyMedium,
                        lineHeight = 22.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
                    )

                    if (product.ingredients.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(20.dp))
                        // Key Ingredients
                        Text(
                            text = if (isArabic) "المكونات الأساسية" else "Key Ingredients",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            product.ingredients.forEach { ingredient ->
                                SuggestionChip(
                                    onClick = {},
                                    label = { Text(ingredient) }
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Add to Cart Button bar
            Surface(
                tonalElevation = 4.dp,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    when {
                        // In the cart: quantity stepper + "View cart", kept in sync with the cart.
                        cartQty > 0 && !isAddingToCart -> {
                            CartStepperControl(
                                qty = cartQty,
                                isAdding = false,
                                onChangeQty = onChangeQty,
                                color = Primary,
                                height = 50.dp,
                                testTag = "details_cart"
                            ) {}
                            Button(
                                onClick = onViewCart,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("details_view_cart"),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A8077)),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isArabic) "في السلة · عرض السلة" else "In cart · View cart",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        else -> Button(
                            onClick = onAddToCart,
                            enabled = product.inStock && !isAddingToCart,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("details_add_to_cart"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Primary,
                                disabledContainerColor = if (isAddingToCart) Primary.copy(alpha = 0.7f) else Color.Unspecified
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            if (isAddingToCart) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(22.dp).testTag("details_add_loading")
                                )
                            } else {
                                Icon(imageVector = Icons.Default.ShoppingCart, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (product.inStock) {
                                        stringResource(R.string.add_to_cart)
                                    } else {
                                        if (isArabic) "غير متوفر حالياً" else "Out of stock"
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FavoritesScreen(
    uiState: ProductUiState,
    isArabic: Boolean,
    onProductSelected: (String) -> Unit,
    onRemoveFavorite: (Product) -> Unit,
    onAddToCart: (Product) -> Unit,
    modifier: Modifier = Modifier,
    cart: CartSnapshot = CartSnapshot(),
    onChangeQty: (Product, Int) -> Unit = { _, _ -> }
) {
    Scaffold(
        modifier = modifier.testTag("favorites_screen")
    ) { paddingValues ->
        if (uiState.favorites.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.FavoriteBorder,
                        contentDescription = null,
                        tint = HeartColor.copy(alpha = 0.2f),
                        modifier = Modifier.size(80.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.empty_favorites),
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                        color = TextSecondary
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(MaterialTheme.colorScheme.background)
                    .padding(12.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(uiState.favorites, key = { it.id }, contentType = { "product" }) { product ->
                    ProductCard(
                        product = product,
                        isArabic = isArabic,
                        isFavorite = true,
                        onProductClick = { onProductSelected(product.id) },
                        onFavoriteClick = { onRemoveFavorite(product) },
                        onAddToCartClick = { onAddToCart(product) },
                        cartQty = cart.qty(product.id),
                        isAddingToCart = cart.isAdding(product.id),
                        onChangeQty = { qty -> onChangeQty(product, qty) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowRow(
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    content: @Composable () -> Unit
) {
    androidx.compose.foundation.layout.FlowRow(
        modifier = modifier,
        horizontalArrangement = horizontalArrangement,
        verticalArrangement = verticalArrangement
    ) {
        content()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterDialog(
    uiState: ProductUiState,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onApply: (
        search: String,
        brands: Set<String>,
        categories: Set<String>,
        minPrice: Float,
        maxPrice: Float,
        discountsOnly: Boolean,
        recommendedOnly: Boolean,
        skinTypes: Set<String>,
        concerns: Set<String>,
        hairTypes: Set<Int>,
        hairConcerns: Set<Int>
    ) -> Unit,
    onClear: () -> Unit
) {
    // Keep local states initialized with current active filters
    var localSearchQuery by remember { mutableStateOf(uiState.filterSearchQuery) }
    var localSelectedBrands by remember { mutableStateOf(uiState.filterSelectedBrands) }
    var localSelectedCategories by remember { mutableStateOf(uiState.filterSelectedCategories) }
    var localMinPrice by remember { mutableStateOf(uiState.filterMinPrice) }
    var localMaxPrice by remember { mutableStateOf(uiState.filterMaxPrice) }
    var localDiscountsOnly by remember { mutableStateOf(uiState.filterDiscountsOnly) }
    var localRecommendedOnly by remember { mutableStateOf(uiState.filterRecommendedOnly) }
    var localSelectedSkinTypes by remember { mutableStateOf(uiState.filterSelectedSkinTypes) }
    var localSelectedConcerns by remember { mutableStateOf(uiState.filterSelectedConcerns) }
    var localSelectedHairTypes by remember { mutableStateOf(uiState.filterSelectedHairTypes) }
    var localSelectedHairConcerns by remember { mutableStateOf(uiState.filterSelectedHairConcerns) }

    // Constants for dialog skin options and concern options
    val skinTypesList = listOf(
        Pair("دهنية", "Oily"),
        Pair("جافة", "Dry"),
        Pair("حساسة", "Sensitive"),
        Pair("مختلطة", "Combination")
    )
    val concernsList = listOf(
        Pair("حب الشباب", "Acne"),
        Pair("الجفاف", "Dehydration"),
        Pair("التجاعيد", "Aging"),
        Pair("التصبغات", "Pigmentation"),
        Pair("الاحمرار", "Redness")
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background,
        dragHandle = { BottomSheetDefaults.DragHandle() },
        modifier = Modifier.fillMaxHeight(0.9f)
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = if (isArabic) "تصفية المنتجات" else "Filter Products",
                            fontWeight = FontWeight.Bold,
                            color = Primary
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Primary)
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            bottomBar = {
                Surface(
                    tonalElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onClear()
                                onDismiss()
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Primary),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Primary)
                        ) {
                            Text(if (isArabic) "مسح الكل" else "Clear All")
                        }

                        Button(
                            onClick = {
                                onApply(
                                    localSearchQuery,
                                    localSelectedBrands,
                                    localSelectedCategories,
                                    localMinPrice,
                                    localMaxPrice,
                                    localDiscountsOnly,
                                    localRecommendedOnly,
                                    localSelectedSkinTypes,
                                    localSelectedConcerns,
                                    localSelectedHairTypes,
                                    localSelectedHairConcerns
                                )
                                onDismiss()
                            },
                            modifier = Modifier.weight(1.5f),
                            shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Primary)
                        ) {
                            Text(if (isArabic) "تطبيق الفلاتر" else "Apply Filters")
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Section 1: Search products
                Text(
                    text = if (isArabic) "ابحث في المنتجات" else "Search in products",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = Primary
                )
                OutlinedTextField(
                    value = localSearchQuery,
                    onValueChange = { localSearchQuery = it },
                    placeholder = { Text(if (isArabic) "ادخل اسم المنتج..." else "Enter product name...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Primary) },
                    trailingIcon = if (localSearchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { localSearchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = null)
                            }
                        }
                    } else null,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Primary,
                        unfocusedBorderColor = PrimaryLight
                    )
                )

                HorizontalDivider(color = PrimaryLight.copy(alpha = 0.5f))

                // Section 2: Brands
                Text(
                    text = if (isArabic) "الماركة" else "Brand",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = Primary
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    uiState.brands.forEach { brand ->
                        val isSelected = localSelectedBrands.contains(brand.nameEn) || localSelectedBrands.contains(brand.nameAr)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    localSelectedBrands = if (isSelected) {
                                        localSelectedBrands - brand.nameEn - brand.nameAr
                                    } else {
                                        localSelectedBrands + brand.nameEn
                                    }
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = { checked ->
                                    localSelectedBrands = if (checked == false) {
                                        localSelectedBrands - brand.nameEn - brand.nameAr
                                    } else {
                                        localSelectedBrands + brand.nameEn
                                    }
                                },
                                colors = CheckboxDefaults.colors(checkedColor = Primary)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(brand.name(isArabic), color = Primary)
                        }
                    }
                }

                HorizontalDivider(color = PrimaryLight.copy(alpha = 0.5f))

                // Section 3: Categories
                Text(
                    text = if (isArabic) "الفئة" else "Category",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = Primary
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    uiState.categories.forEach { category ->
                        val isSelected = localSelectedCategories.contains(category.nameEn) || localSelectedCategories.contains(category.nameAr)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    localSelectedCategories = if (isSelected) {
                                        localSelectedCategories - category.nameEn - category.nameAr
                                    } else {
                                        localSelectedCategories + category.nameEn
                                    }
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = { checked ->
                                    localSelectedCategories = if (checked == false) {
                                        localSelectedCategories - category.nameEn - category.nameAr
                                    } else {
                                        localSelectedCategories + category.nameEn
                                    }
                                },
                                colors = CheckboxDefaults.colors(checkedColor = Primary)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(category.name(isArabic), color = Primary)
                        }
                    }
                }

                HorizontalDivider(color = PrimaryLight.copy(alpha = 0.5f))

                // Section 4: Price Range
                Text(
                    text = if (isArabic) "السعر" else "Price",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = Primary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) "الحد الأدنى (ج.م)" else "Min (EGP)",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                        OutlinedTextField(
                            value = localMinPrice.toInt().toString(),
                            onValueChange = {
                                it.toFloatOrNull()?.let { price -> localMinPrice = price }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Primary,
                                unfocusedBorderColor = PrimaryLight
                            )
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) "الحد الأقصى (ج.م)" else "Max (EGP)",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                        OutlinedTextField(
                            value = localMaxPrice.toInt().toString(),
                            onValueChange = {
                                it.toFloatOrNull()?.let { price -> localMaxPrice = price }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Primary,
                                unfocusedBorderColor = PrimaryLight
                            )
                        )
                    }
                }

                // Range slider for price
                RangeSlider(
                    value = localMinPrice..localMaxPrice,
                    onValueChange = { range ->
                        localMinPrice = range.start
                        localMaxPrice = range.endInclusive
                    },
                    valueRange = 0f..5000f,
                    colors = SliderDefaults.colors(
                        thumbColor = Primary,
                        activeTrackColor = Primary,
                        inactiveTrackColor = PrimaryLight
                    )
                )

                HorizontalDivider(color = PrimaryLight.copy(alpha = 0.5f))

                // Section 5: Offers & Recommendations
                Text(
                    text = if (isArabic) "خيارات إضافية" else "Additional Options",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = Primary
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { localDiscountsOnly = !localDiscountsOnly }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = localDiscountsOnly,
                        onCheckedChange = { localDiscountsOnly = it },
                        colors = CheckboxDefaults.colors(checkedColor = Primary)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isArabic) "خصومات فقط" else "Discounts only", color = Primary)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { localRecommendedOnly = !localRecommendedOnly }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = localRecommendedOnly,
                        onCheckedChange = { localRecommendedOnly = it },
                        colors = CheckboxDefaults.colors(checkedColor = Primary)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isArabic) "المنتجات الموصى بها فقط" else "Recommended only", color = Primary)
                }

                HorizontalDivider(color = PrimaryLight.copy(alpha = 0.5f))

                // Section 6: Skin Type
                Text(
                    text = if (isArabic) "نوع البشرة" else "Skin Type",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = Primary
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    skinTypesList.forEach { (ar, en) ->
                        val isSelected = localSelectedSkinTypes.contains(en)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    localSelectedSkinTypes = if (isSelected) {
                                        localSelectedSkinTypes - en
                                    } else {
                                        localSelectedSkinTypes + en
                                    }
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = { checked ->
                                    localSelectedSkinTypes = if (checked == false) {
                                        localSelectedSkinTypes - en
                                    } else {
                                        localSelectedSkinTypes + en
                                    }
                                },
                                colors = CheckboxDefaults.colors(checkedColor = Primary)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isArabic) ar else en, color = Primary)
                        }
                    }
                }

                HorizontalDivider(color = PrimaryLight.copy(alpha = 0.5f))

                // Section 7: Skin Concerns
                Text(
                    text = if (isArabic) "مشاكل البشرة" else "Skin Concerns",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = Primary
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    concernsList.forEach { (ar, en) ->
                        val isSelected = localSelectedConcerns.contains(en)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    localSelectedConcerns = if (isSelected) {
                                        localSelectedConcerns - en
                                    } else {
                                        localSelectedConcerns + en
                                    }
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = { checked ->
                                    localSelectedConcerns = if (checked == false) {
                                        localSelectedConcerns - en
                                    } else {
                                        localSelectedConcerns + en
                                    }
                                },
                                colors = CheckboxDefaults.colors(checkedColor = Primary)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isArabic) ar else en, color = Primary)
                        }
                    }
                }

                // Sections 8-9: Hair Type / Hair Concerns (server lists; hidden while empty)
                FilterOptionGroup(
                    title = stringResource(R.string.hair_type),
                    options = uiState.hairTypeOptions,
                    selectedIds = localSelectedHairTypes,
                    isArabic = isArabic,
                    onSelectionChange = { localSelectedHairTypes = it }
                )
                FilterOptionGroup(
                    title = stringResource(R.string.hair_concern),
                    options = uiState.hairConcernOptions,
                    selectedIds = localSelectedHairConcerns,
                    isArabic = isArabic,
                    onSelectionChange = { localSelectedHairConcerns = it }
                )
            }
        }
    }
}

/** A titled checkbox list of server-provided filter options, keyed by id. Renders nothing when empty. */
@Composable
private fun FilterOptionGroup(
    title: String,
    options: List<FilterOption>,
    selectedIds: Set<Int>,
    isArabic: Boolean,
    onSelectionChange: (Set<Int>) -> Unit
) {
    if (options.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        HorizontalDivider(color = PrimaryLight.copy(alpha = 0.5f))
        Text(
            text = title,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium,
            color = Primary
        )
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEach { option ->
                val isSelected = option.id in selectedIds
                val toggle = { onSelectionChange(if (isSelected) selectedIds - option.id else selectedIds + option.id) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = toggle)
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isSelected,
                        onCheckedChange = { toggle() },
                        colors = CheckboxDefaults.colors(checkedColor = Primary)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(option.name(isArabic).ifBlank { option.nameEn.ifBlank { option.nameAr } }, color = Primary)
                }
            }
        }
    }
}
