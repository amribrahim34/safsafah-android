package com.example.ui.home

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.AppLanguage
import com.example.core.Site
import com.example.feature.product.domain.model.Brand
import com.example.feature.product.domain.model.CatalogFilters
import com.example.feature.product.domain.model.Category
import com.example.feature.product.domain.model.Product
import com.example.feature.product.presentation.ProductUiState
import com.example.feature.product.presentation.ProductViewModel
import com.example.ui.components.CardActions
import com.example.ui.components.ProductPairs
import com.example.ui.components.TrustStrip
import com.example.ui.theme.*

/** The website's home page: the same banners, sections and order. */
@Composable
fun HomeScreen(
    uiState: ProductUiState,
    actions: CardActions,
    onShowCatalog: (CatalogFilters) -> Unit,
    onOpenQuiz: () -> Unit,
    onRetry: () -> Unit,
    onOpenCollaborate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uriHandler = LocalUriHandler.current
    val favoriteIds = uiState.favorites.map { it.id }.toSet()

    fun LazyListScope.products(
        key: String,
        titleAr: String,
        titleEn: String,
        items: List<Product>,
        filters: CatalogFilters
    ) {
        if (items.isEmpty()) return
        item(key, contentType = "sectionHeader") {
            Box(Modifier.fillMaxWidth().background(SectionBg)) {
                SectionHeader(AppLanguage.text(titleAr, titleEn), AppLanguage.text("المزيد", "View all")) {
                    onShowCatalog(filters)
                }
            }
        }
        val rows = items.chunked(2)
        itemsIndexed(rows, key = { index, _ -> "$key-$index" }, contentType = { _, _ -> "productRow" }) { index, row ->
            Box(
                Modifier.fillMaxWidth().background(SectionBg)
                    .padding(bottom = if (index == rows.lastIndex) 24.dp else 12.dp)
            ) {
                ProductPairs(row, favoriteIds, actions)
            }
        }
    }

    LazyColumn(modifier.fillMaxSize().background(Color.White).testTag("home_screen")) {
        item("hero") {
            Banner(R.drawable.banner_hero, AppLanguage.text("بشرتك تستاهل الأفضل، تسوقي الآن", "Your skin deserves the best, shop now")) {
                onShowCatalog(CatalogFilters())
            }
        }
        item("trust") {
            Column(Modifier.padding(16.dp)) {
                TrustStrip()
                TextButton(onClick = { uriHandler.openUri(Site.url(Site.SOURCING)) }) {
                    Text(AppLanguage.text("كيف نختار مورّدينا", "How we choose our suppliers"), fontWeight = FontWeight.SemiBold)
                }
            }
        }
        if (uiState.homeError != null) {
            item("error") {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(uiState.homeError, color = TextSecondary, textAlign = TextAlign.Center)
                    Button(onClick = onRetry) { Text(AppLanguage.text("إعادة المحاولة", "Retry")) }
                }
            }
        } else if (uiState.isHomeLoading && uiState.offers.isEmpty()) {
            item("loading") {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }

        products("offers", "عروض وتخفيضات", "On Sale", uiState.offers, CatalogFilters(onSale = true))
        item("banner_quiz") {
            Banner(
                R.drawable.banner_quiz,
                AppLanguage.text("اعرفي المنتجات المناسبة لبشرتك، ابدئي الاختبار", "Find the right products for your skin, take the quiz"),
                Modifier.testTag("home_quiz_banner"),
                onOpenQuiz
            )
        }
        products("new", "وصل حديثًا", "New arrivals", uiState.newArrivals, CatalogFilters())

        if (uiState.homeCategories.isNotEmpty()) {
            item("categories", contentType = "sectionHeader") {
                SectionHeader(AppLanguage.text("تسوق حسب الفئة", "Shop by category"), AppLanguage.text("الكل", "View all")) {
                    onShowCatalog(CatalogFilters())
                }
            }
            val rows = uiState.homeCategories.chunked(3)
            itemsIndexed(rows, key = { index, _ -> "categories-$index" }, contentType = { _, _ -> "categoryRow" }) { index, row ->
                Box(Modifier.padding(bottom = if (index == rows.lastIndex) 16.dp else 10.dp)) {
                    CategoryRow(row) { onShowCatalog(CatalogFilters(categoryIds = setOf(it.id))) }
                }
            }
        }
        products(
            "somebymi", "تسوق Some By Mi", "Shop Some By Mi", uiState.spotlight,
            CatalogFilters(brandIds = setOf(ProductViewModel.SPOTLIGHT_BRAND_ID))
        )
        item("banner_concerns") {
            Banner(
                R.drawable.banner_concerns,
                AppLanguage.text("بشرتكِ فيها مشكلة؟ اكتشفي حل مشكلتكِ", "Have a skin concern? Find your solution")
            ) { onShowCatalog(CatalogFilters()) }
        }
        products(
            "sun", "منتجات الحماية من الشمس", "SPF Products", uiState.sunCare,
            CatalogFilters(categoryIds = setOf(ProductViewModel.SUNSCREEN_CATEGORY_ID))
        )

        if (uiState.homeBrands.isNotEmpty()) {
            item("brands", contentType = "sectionHeader") {
                SectionHeader(AppLanguage.text("تسوق حسب العلامة التجارية", "Shop by brand"), AppLanguage.text("الكل", "View all")) {
                    onShowCatalog(CatalogFilters())
                }
            }
            val rows = uiState.homeBrands.chunked(2)
            itemsIndexed(rows, key = { index, _ -> "brands-$index" }, contentType = { _, _ -> "brandRow" }) { index, row ->
                Box(Modifier.padding(bottom = if (index == rows.lastIndex) 16.dp else 12.dp)) {
                    BrandRow(row) { onShowCatalog(CatalogFilters(brandIds = setOf(it.id))) }
                }
            }
        }
        item("banner_routine") {
            Banner(
                R.drawable.banner_routine,
                AppLanguage.text("روتينك الكامل في ٣ خطوات، شوفي الروتينات", "Your complete routine in 3 steps")
            ) { onShowCatalog(CatalogFilters()) }
        }
        products(
            "makeup", "ميك اب", "Makeup", uiState.makeup,
            CatalogFilters(categoryIds = setOf(ProductViewModel.MAKEUP_CATEGORY_ID))
        )
        products("best", "الأكثر مبيعًا", "Bestsellers", uiState.bestSellers, CatalogFilters())

        item("footer") { Footer(uriHandler::openUri, onOpenCollaborate) }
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

@Composable
private fun CategoryRow(row: List<Category>, onSelect: (Category) -> Unit) {
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { category ->
                    Box(
                        Modifier
                            .weight(1f)
                            .height(112.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(PrimaryLight)
                            .clickable { onSelect(category) }
                    ) {
                        AsyncImage(category.imageUrl, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        // The art has an English caption baked in; a solid band keeps the name readable.
                        Box(
                            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(44.dp)
                                .background(PrimaryDark).padding(horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                category.name(AppLanguage.isArabic),
                                style = MaterialTheme.typography.labelMedium.copy(lineHeight = 16.sp),
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                        }
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
}

@Composable
private fun BrandRow(row: List<Brand>, onSelect: (Brand) -> Unit) {
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { brand ->
                    Surface(
                        onClick = { onSelect(brand) },
                        modifier = Modifier.weight(1f).height(80.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Divider)
                    ) {
                        Box(Modifier.padding(12.dp), contentAlignment = Alignment.Center) {
                            if (brand.logoUrl.isBlank()) {
                                Text(brand.name(AppLanguage.isArabic), fontWeight = FontWeight.SemiBold)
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
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
}

@Composable
private fun Footer(openUri: (String) -> Unit, onOpenCollaborate: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(Ink).padding(top = 24.dp, bottom = 88.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            AppLanguage.text(
                "نختار عناية قائمة على العلم لبيئة مصر مع توصيل سريع ونصيحة صادقة.",
                "Science-backed care picked for Egypt, with fast delivery and honest advice."
            ),
            color = Color.White,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 32.dp)
        )
        listOf(
            AppLanguage.text("سياسة الشحن", "Shipping policy") to Site.SHIPPING,
            AppLanguage.text("سياسة الإرجاع", "Refund policy") to Site.REFUND,
            AppLanguage.text("سياسة الخصوصية", "Privacy policy") to Site.PRIVACY
        ).forEach { (label, page) ->
            TextButton(onClick = { openUri(Site.url(page)) }) { Text(label, color = Color.White.copy(alpha = 0.85f)) }
        }
        TextButton(onClick = onOpenCollaborate, modifier = Modifier.testTag("footer_collaborate")) {
            Text(AppLanguage.text("برنامج التعاون", "Collaborate with us"), color = Color.White.copy(alpha = 0.85f))
        }
        Text(
            "© 2026 SAFSAFAH",
            color = Color.White.copy(alpha = 0.6f),
            style = MaterialTheme.typography.labelSmall
        )
    }
}
