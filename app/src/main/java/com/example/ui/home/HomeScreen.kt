package com.example.ui.home

import com.example.ui.components.ProductListViewed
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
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
    /** A banner that breaks up the rows and opens its own page. */
    data class Banner(val kind: BannerKind) : Block
}

private enum class BannerKind { Gift, Quiz, Concerns, Routines }

private val Layout: List<Block> = listOf(
    Block.Categories,
    Block.Section("winterMoisturizers"),
    Block.NewArrivals,
    Block.Banner(BannerKind.Gift),
    Block.Section("sunscreen"),
    Block.Banner(BannerKind.Quiz),
    Block.Section("anua"),
    Block.Banner(BannerKind.Concerns),
    Block.Section("facialCleansers"),
    Block.Section("toners"),
    Block.Section("serumsAmpoules"),
    Block.Brands,
    Block.Section("hairTreatments"),
    Block.Section("advancedClinicals"),
    Block.Banner(BannerKind.Routines),
    Block.Section("eyeCare"),
    Block.Section("acneCare"),
    Block.Section("skincareSets"),
    Block.Section("bodyMoisturizers"),
    Block.BestSellers
)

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
        title = if (christmas) AppLanguage.text("هدايا الكريسماس برسالة منك", "Christmas gifts, in your words")
        else AppLanguage.text("محتارة تهاديها بإيه؟", "Stuck for a gift?"),
        subtitle = AppLanguage.text("بوكس عناية بالبشرة متغلف، وعليه كارت بكلامك", "A wrapped skincare box with your message on a card"),
        button = AppLanguage.text("شوفي البوكسات", "See the gift boxes"),
        background = Color(0xFFF9F5EA),
        art = PromoArt.Picture(if (christmas) R.drawable.banner_art_gift_christmas else R.drawable.banner_art_gift),
        tag = "home_gift_banner",
        onClick = onOpenGifts
    )
    val heroPromo = Promo(
        title = AppLanguage.text("بشرتك تستاهل الأفضل", "Your skin deserves the best"),
        subtitle = AppLanguage.text("منتجات كورية وعالمية، توصيل لحد بابك", "Korean and global brands, delivered to your door"),
        button = AppLanguage.text("تسوقي الآن", "Shop now"),
        background = Color(0xFFF8F2E8),
        art = PromoArt.Picture(R.drawable.banner_art_hero),
        tag = "home_hero_banner",
        onClick = { onShowCatalog(CatalogFilters()) }
    )
    val routinePromo = Promo(
        title = AppLanguage.text("روتينك الكامل\nفي ٣ خطوات", "Your complete routine\nin 3 steps"),
        subtitle = AppLanguage.text("غسول، سيروم، واقي شمس مختارين بعناية", "A cleanser, serum and sunscreen, carefully chosen"),
        button = AppLanguage.text("شوفي الروتينات", "See the routines"),
        background = Color(0xFFFBF5EB),
        art = PromoArt.Picture(R.drawable.banner_art_routine),
        tag = "home_routine_banner",
        onClick = onOpenRoutines
    )
    val quizPromo = Promo(
        title = AppLanguage.text("اعرفي المنتجات\nالمناسبة لبشرتك", "Find the right products\nfor your skin"),
        subtitle = AppLanguage.text("جاوبي على كام سؤال وهنرشحلك روتين مناسب ليكي", "Answer a few questions and we'll suggest your routine"),
        button = AppLanguage.text("ابدئي الاختبار", "Take the quiz"),
        background = Color(0xFFF9F5EC),
        art = PromoArt.SkinTypes,
        tag = "home_quiz_banner",
        onClick = onOpenQuiz
    )
    val concernsPromo = Promo(
        title = AppLanguage.text("بشرتكِ فيها مشكلة؟", "Have a skin concern?"),
        subtitle = AppLanguage.text("عندنا الحل، اختاري اللي يناسبك", "We have the answer. Pick yours"),
        button = AppLanguage.text("اكتشفي حل مشكلتكِ", "Find your solution"),
        background = Color(0xFFF9F5EB),
        art = PromoArt.Concerns,
        tag = "home_concern_banner",
        onClick = onChooseConcern
    )
    // While an order can still make Christmas, gifts take the top and the main banner takes their place.
    val giftsFirst = hasGifts && christmas
    val topPromo = if (giftsFirst) giftPromo else heroPromo
    fun bannerFor(kind: BannerKind): Promo? = when (kind) {
        BannerKind.Gift -> if (giftsFirst) heroPromo else giftPromo.takeIf { hasGifts }
        BannerKind.Quiz -> quizPromo
        BannerKind.Concerns -> concernsPromo
        BannerKind.Routines -> routinePromo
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

            item("top_banner", contentType = "banner") { PromoCard(topPromo) }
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
                    is Block.Banner -> bannerFor(block.kind)?.let { promo ->
                        item("banner_${block.kind}", contentType = "banner") { PromoCard(promo) }
                    }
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
                        val context = LocalContext.current
                        AsyncImage(
                            remember(category.imageUrl) {
                                ImageRequest.Builder(context).data(category.imageUrl).size(600).transformations(CenterIcon).build()
                            },
                            null,
                            Modifier.fillMaxSize()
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
