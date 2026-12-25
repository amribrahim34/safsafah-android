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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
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
import com.example.feature.product.domain.model.Product
import com.example.feature.product.presentation.ProductUiState
import com.example.ui.components.CardActions
import com.example.ui.components.ProductCard
import com.example.ui.theme.*

/** What the home page is made of, top to bottom: the website's order. */
private sealed interface Block {
    /** A curated row from the backend, found by its key. */
    data class Section(val key: String) : Block
    object NewArrivals : Block
    object QuizBanner : Block
    object Categories : Block
    object ConcernsBanner : Block
    object Brands : Block
    object RoutineBanner : Block
    object BestSellers : Block
}

private val Layout: List<Block> = listOf(
    Block.Section("winterMoisturizers"),
    Block.NewArrivals,
    Block.QuizBanner,
    Block.Categories,
    Block.Section("sunscreen"),
    Block.Section("anua"),
    Block.ConcernsBanner,
    Block.Section("facialCleansers"),
    Block.Section("toners"),
    Block.Section("serumsAmpoules"),
    Block.Brands,
    Block.Section("hairTreatments"),
    Block.Section("advancedClinicals"),
    Block.RoutineBanner,
    Block.Section("eyeCare"),
    Block.Section("acneCare"),
    Block.Section("skincareSets"),
    Block.Section("bodyMoisturizers"),
    Block.BestSellers
)

/** The website's home page, laid out for a phone: every product section is a swipeable row. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: ProductUiState,
    actions: CardActions,
    onShowCatalog: (CatalogFilters) -> Unit,
    onOpenQuiz: () -> Unit,
    onOpenRoutines: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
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

            Layout.forEach { block ->
                when (block) {
                    is Block.Section -> section(block.key)
                    Block.NewArrivals -> productRow(
                        "new", AppLanguage.text("وصل حديثًا", "New arrivals"), uiState.newArrivals, CatalogFilters()
                    )
                    Block.QuizBanner -> item("banner_quiz") {
                        Banner(
                            R.drawable.banner_quiz,
                            AppLanguage.text("اعرفي المنتجات المناسبة لبشرتك، ابدئي الاختبار", "Find the right products for your skin, take the quiz"),
                            Modifier.testTag("home_quiz_banner"),
                            onOpenQuiz
                        )
                    }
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
                    Block.ConcernsBanner -> item("banner_concerns") {
                        Banner(
                            R.drawable.banner_concerns,
                            AppLanguage.text("بشرتكِ فيها مشكلة؟ اكتشفي حل مشكلتكِ", "Have a skin concern? Find your solution")
                        ) { onShowCatalog(CatalogFilters()) }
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
                    Block.RoutineBanner -> item("banner_routine") {
                        Banner(
                            R.drawable.banner_routine,
                            AppLanguage.text("روتينك الكامل في 3 خطوات، شوفي الروتينات", "Your complete routine in 3 steps"),
                            Modifier.testTag("home_routine_banner"),
                            onOpenRoutines
                        )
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

@Composable
private fun Banner(@DrawableRes image: Int, description: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    // Coil decodes these large pictures off the main thread; painterResource would stall the scroll.
    AsyncImage(
        model = image,
        contentDescription = description,
        contentScale = ContentScale.FillWidth,
        // The art is 1080x1935; fixing the ratio stops the page jumping while it decodes.
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .clip(RoundedCornerShape(20.dp))
            .aspectRatio(1080f / 1935f)
            .clickable(onClick = onClick)
    )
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
    Column(Modifier.fillMaxWidth().background(SectionBg).padding(bottom = 16.dp)) {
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
