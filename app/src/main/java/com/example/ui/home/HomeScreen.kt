package com.example.ui.home

import com.example.ui.components.ProductListViewed
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.AppLanguage
import com.example.feature.product.domain.model.Brand
import com.example.feature.product.domain.model.CatalogFilters
import com.example.feature.product.domain.model.Category
import com.example.feature.product.domain.model.FilterOption
import com.example.feature.giftbox.GiftBoxState
import com.example.feature.giftbox.isChristmasSeason
import com.example.feature.product.domain.model.Product
import com.example.feature.product.presentation.ProductUiState
import com.example.ui.components.CardActions
import com.example.ui.components.ProductCard
import com.example.ui.theme.*

/** What the home page is made of below its shortcuts, top to bottom. */
private sealed interface Block {
    /** A curated row from the backend, found by its key. */
    data class Section(val key: String) : Block
    object NewArrivals : Block
    object Categories : Block
    object Brands : Block
    object BestSellers : Block
}

private val Layout: List<Block> = listOf(
    Block.Categories,
    Block.Section("winterMoisturizers"),
    Block.NewArrivals,
    Block.Section("sunscreen"),
    Block.Section("anua"),
    Block.Section("facialCleansers"),
    Block.Section("toners"),
    Block.Section("serumsAmpoules"),
    Block.Brands,
    Block.Section("hairTreatments"),
    Block.Section("advancedClinicals"),
    Block.Section("eyeCare"),
    Block.Section("acneCare"),
    Block.Section("skincareSets"),
    Block.Section("bodyMoisturizers"),
    Block.BestSellers
)

/** One picture in the carousel at the top of the home page. */
private class Promo(@DrawableRes val image: Int, val description: String, val tag: String, val onClick: () -> Unit)

/** The home page: offers to swipe, shortcuts, then every product section as a row. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: ProductUiState,
    actions: CardActions,
    onShowCatalog: (CatalogFilters) -> Unit,
    onOpenQuiz: () -> Unit,
    onOpenRoutines: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    gifts: GiftBoxState = GiftBoxState(isLoading = false),
    onOpenGifts: () -> Unit = {},
    onChooseConcern: () -> Unit = {}
) {
    val favoriteIds = uiState.favorites.map { it.id }.toSet()
    val isArabic = AppLanguage.isArabic

    // The spinner belongs to a pull; the first load has its own.
    var pulled by remember { mutableStateOf(false) }
    LaunchedEffect(uiState.isHomeLoading) { if (!uiState.isHomeLoading) pulled = false }

    fun LazyListScope.productRow(key: String, title: String, products: List<Product>, filters: CatalogFilters) {
        if (products.isEmpty()) return
        item(key, contentType = "productSection") {
            ProductSection(key, title, products, favoriteIds, actions) { onShowCatalog(filters) }
        }
    }

    val sections = uiState.homeSections.associateBy { it.key }
    val placed = Layout.filterIsInstance<Block.Section>().map { it.key }.toSet()
    // A section the backend adds later still shows up, just before the bestsellers.
    val extras = uiState.homeSections.filter { it.key !in placed }

    fun LazyListScope.section(key: String) {
        val section = sections[key] ?: return
        productRow(key, section.title(isArabic), section.products, section.filters)
    }

    // Gifts are mentioned only while a box is on sale.
    val hasGifts = gifts.boxes.isNotEmpty()
    val christmas = isChristmasSeason(gifts.meta.earliestDate)
    val giftPromo = Promo(
        when {
            christmas -> if (isArabic) R.drawable.promo_gift_christmas_ar else R.drawable.promo_gift_christmas_en
            else -> if (isArabic) R.drawable.promo_gift_ar else R.drawable.promo_gift_en
        },
        AppLanguage.text("بوكسات الهدايا", "Gift boxes"), "home_gift_banner", onOpenGifts
    )
    val routinePromo = Promo(
        R.drawable.promo_routine,
        AppLanguage.text("روتينك الكامل في 3 خطوات، شوفي الروتينات", "Your complete routine in 3 steps"),
        "home_routine_banner", onOpenRoutines
    )
    val promos = buildList {
        // While an order can still make Christmas, gifts lead.
        if (hasGifts && christmas) add(giftPromo)
        add(routinePromo)
        if (hasGifts && !christmas) add(giftPromo)
        add(Promo(
            R.drawable.promo_quiz,
            AppLanguage.text("اعرفي المنتجات المناسبة لبشرتك، ابدئي الاختبار", "Find the right products for your skin, take the quiz"),
            "home_quiz_banner", onOpenQuiz
        ))
        add(Promo(
            R.drawable.promo_concerns,
            AppLanguage.text("بشرتكِ فيها مشكلة؟ اكتشفي حل مشكلتكِ", "Have a skin concern? Find your solution"),
            "home_concern_banner", onChooseConcern
        ))
    }

    PullToRefreshBox(
        isRefreshing = pulled && uiState.isHomeLoading,
        onRefresh = {
            pulled = true
            onRetry()
        },
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(Modifier.fillMaxSize().background(Color.White).testTag("home_screen")) {
            if (uiState.homeError != null) {
                item("error") {
                    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(uiState.homeError, color = TextSecondary, textAlign = TextAlign.Center)
                        Button(onClick = onRetry) { Text(AppLanguage.text("إعادة المحاولة", "Retry")) }
                    }
                }
            } else if (uiState.isHomeLoading && !pulled && uiState.homeSections.isEmpty() && uiState.newArrivals.isEmpty()) {
                item("loading") {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }

            item("promos", contentType = "promos") { PromoCarousel(promos) }
            item("shortcuts", contentType = "shortcuts") {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp)) {
                    if (hasGifts) {
                        Shortcut(AppLanguage.text("الهدايا", "Gifts"), painterResource(R.drawable.ic_gift), "home_gifts", onOpenGifts)
                    }
                    Shortcut(AppLanguage.text("الروتينات", "Routines"), rememberVectorPainter(Icons.Default.DateRange), "home_routines", onOpenRoutines)
                    Shortcut(AppLanguage.text("اختبار البشرة", "Skin quiz"), rememberVectorPainter(Icons.Default.Face), "home_quiz", onOpenQuiz)
                    Shortcut(AppLanguage.text("العروض", "Offers"), rememberVectorPainter(Icons.Default.Star), "home_offers") {
                        onShowCatalog(CatalogFilters(onSale = true))
                    }
                }
            }
            val skinTypes = uiState.options.skinTypes
            val concerns = uiState.options.skinConcerns
            if (skinTypes.isNotEmpty() || concerns.isNotEmpty()) {
                item("for_your_skin", contentType = "filters") {
                    Column(Modifier.padding(bottom = 8.dp)) {
                        SectionHeader(
                            AppLanguage.text("اختاري على حسب بشرتك", "Shop for your skin"),
                            AppLanguage.text("كل المشاكل", "All concerns"),
                            onChooseConcern
                        )
                        ChipRow(skinTypes) { onShowCatalog(CatalogFilters(skinTypeIds = setOf(it.id))) }
                        ChipRow(concerns) { onShowCatalog(CatalogFilters(concernIds = setOf(it.id))) }
                    }
                }
            }

            Layout.forEach { block ->
                when (block) {
                    is Block.Section -> section(block.key)
                    Block.NewArrivals -> productRow(
                        "new", AppLanguage.text("وصل حديثًا", "New arrivals"), uiState.newArrivals, CatalogFilters()
                    )
                    Block.Categories -> if (uiState.homeCategories.isNotEmpty()) {
                        item("categories", contentType = "categories") {
                            Column(Modifier.padding(bottom = 8.dp)) {
                                SectionHeader(AppLanguage.text("تسوقي حسب الفئة", "Shop by category"), AppLanguage.text("الكل", "View all")) {
                                    onShowCatalog(CatalogFilters())
                                }
                                CategoryCarousel(uiState.homeCategories) {
                                    onShowCatalog(CatalogFilters(categoryIds = setOf(it.id)))
                                }
                            }
                        }
                    }
                    Block.Brands -> if (uiState.homeBrands.isNotEmpty()) {
                        item("brands", contentType = "brands") {
                            Column(Modifier.padding(bottom = 8.dp)) {
                                SectionHeader(AppLanguage.text("تسوقي حسب العلامة التجارية", "Shop by brand"), AppLanguage.text("الكل", "View all")) {
                                    onShowCatalog(CatalogFilters())
                                }
                                BrandCarousel(uiState.homeBrands) { onShowCatalog(CatalogFilters(brandIds = setOf(it.id))) }
                            }
                        }
                    }
                    Block.BestSellers -> {
                        extras.forEach { productRow(it.key, it.title(isArabic), it.products, it.filters) }
                        productRow("best", AppLanguage.text("الأكثر مبيعًا", "Bestsellers"), uiState.bestSellers, CatalogFilters())
                    }
                }
            }
            // Room for the bottom bar and the gift button.
            item("end") { Spacer(Modifier.height(24.dp)) }
        }
    }
}

/** Offers side by side, the next one peeking in, with a dot for each. */
@Composable
private fun PromoCarousel(promos: List<Promo>) {
    val pager = rememberPagerState(pageCount = { promos.size })
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        HorizontalPager(
            state = pager,
            contentPadding = PaddingValues(horizontal = 16.dp),
            pageSpacing = 10.dp,
            modifier = Modifier.padding(top = 8.dp)
        ) { page ->
            val promo = promos.getOrNull(page) ?: return@HorizontalPager
            // Coil decodes off the main thread; the art is 1376x768, so the ratio is fixed up front.
            AsyncImage(
                model = promo.image,
                contentDescription = promo.description,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1376f / 768f)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = promo.onClick)
                    .testTag(promo.tag)
            )
        }
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(promos.size) { index ->
                Box(
                    Modifier
                        .height(6.dp)
                        .width(if (index == pager.currentPage) 18.dp else 6.dp)
                        .clip(CircleShape)
                        .background(if (index == pager.currentPage) Primary else Divider)
                )
            }
        }
    }
}

/** A round button with its name underneath. */
@Composable
private fun RowScope.Shortcut(label: String, icon: Painter, tag: String, onClick: () -> Unit) {
    Column(
        Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(vertical = 6.dp).testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(56.dp).clip(CircleShape).background(PrimaryLight), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Primary, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = Ink, textAlign = TextAlign.Center, maxLines = 1)
    }
}

/** Skin types or concerns, one tap to the matching products. */
@Composable
private fun ChipRow(choices: List<FilterOption>, onSelect: (FilterOption) -> Unit) {
    if (choices.isEmpty()) return
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(choices, key = { it.id }) { choice ->
            SuggestionChip(
                onClick = { onSelect(choice) },
                label = { Text(choice.name(AppLanguage.isArabic)) },
                shape = RoundedCornerShape(20.dp)
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String, action: String, onAction: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = Ink,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onAction) { Text(action, fontWeight = FontWeight.Bold) }
    }
}

/** A titled row of product cards that swipes sideways, ending in a "View all" card. */
@Composable
private fun ProductSection(
    listId: String,
    title: String,
    products: List<Product>,
    favoriteIds: Set<String>,
    actions: CardActions,
    onViewAll: () -> Unit
) {
    ProductListViewed("home_$listId", products, title)
    Column(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        SectionHeader(title, AppLanguage.text("المزيد", "View all"), onViewAll)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(products, key = { it.id }) { product ->
                ProductCard(product, product.id in favoriteIds, actions, Modifier.width(168.dp))
            }
            item("view_all") {
                Column(
                    Modifier
                        .width(96.dp)
                        .height(260.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onViewAll),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(shape = CircleShape, color = PrimaryLight, modifier = Modifier.size(44.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = Primary)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        AppLanguage.text("عرض الكل", "View all"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Primary
                    )
                }
            }
        }
    }
}

/** Round pictures with the name underneath, as on the website. */
@Composable
private fun CategoryCarousel(categories: List<Category>, onSelect: (Category) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(categories, key = { it.id }) { category ->
            Column(
                Modifier.width(80.dp).clip(RoundedCornerShape(12.dp)).clickable { onSelect(category) },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    Modifier.size(76.dp).clip(CircleShape).background(SectionBg).border(1.dp, Divider, CircleShape)
                ) {
                    if (category.imageUrl.isNotBlank()) {
                        // The art has an English caption baked in; zooming in pushes most of it out of the circle.
                        AsyncImage(
                            category.imageUrl,
                            null,
                            Modifier.fillMaxSize().graphicsLayer {
                                // Zoom around the icon, which sits above the middle, so the caption below leaves the circle.
                                transformOrigin = TransformOrigin(0.5f, 0.42f)
                                scaleX = 1.65f
                                scaleY = 1.65f
                            },
                            contentScale = ContentScale.Crop
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    category.name(AppLanguage.isArabic),
                    style = MaterialTheme.typography.labelMedium.copy(lineHeight = 16.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = Ink,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun BrandCarousel(brands: List<Brand>, onSelect: (Brand) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(brands, key = { it.id }) { brand ->
            Surface(
                onClick = { onSelect(brand) },
                modifier = Modifier.width(120.dp).height(72.dp),
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Divider)
            ) {
                Box(Modifier.padding(12.dp), contentAlignment = Alignment.Center) {
                    if (brand.logoUrl.isBlank()) {
                        Text(
                            brand.name(AppLanguage.isArabic),
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    } else {
                        AsyncImage(
                            brand.logoUrl,
                            brand.name(AppLanguage.isArabic),
                            Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )
                    }
                }
            }
        }
    }
}
