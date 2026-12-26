package com.example.feature.product.presentation

import com.example.ui.components.ProductListViewed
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
import com.example.feature.product.domain.model.Product
import com.example.ui.theme.Accent
import com.example.ui.theme.HeartColor
import com.example.ui.theme.Primary
import com.example.ui.theme.PrimaryLight
import com.example.ui.theme.StarColor
import com.example.ui.theme.Terracotta
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.Ink
import com.example.core.formatPrice
import com.example.ui.components.CardActions
import com.example.ui.components.CartStepperControl
import com.example.ui.components.ProductBadge
import com.example.ui.components.ProductCard
import com.example.ui.components.TrustStrip
import androidx.compose.ui.text.style.TextDecoration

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
    onOrderNow: () -> Unit = {},
    cartQty: Int = 0,
    isAddingToCart: Boolean = false,
    onChangeQty: (Int) -> Unit = {},
    onViewCart: () -> Unit = {},
    onShare: () -> Unit = {},
    signedIn: Boolean = false,
    onNotifyMe: suspend (email: String?, mobile: String?) -> Int? = { _, _ -> null },
    /** What sits under the description: related products. */
    footer: @Composable () -> Unit = {}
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
                    IconButton(onClick = onShare, modifier = Modifier.testTag("product_share_btn")) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = if (isArabic) "مشاركة" else "Share"
                        )
                    }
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
                            color = Primary,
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = formatPrice(product.price),
                                style = MaterialTheme.typography.displayMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Ink
                            )
                            if (product.hasDiscount) {
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    formatPrice(product.originalPrice),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    textDecoration = TextDecoration.LineThrough
                                )
                                Spacer(Modifier.width(8.dp))
                                ProductBadge(product.copy(isRecommended = false))
                            }
                        }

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
                                    labelColor = Primary,
                                    leadingIconContentColor = Primary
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

                    Spacer(modifier = Modifier.height(12.dp))
                    TrustStrip(compact = true)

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
                    ProductDescription(product.description(isArabic))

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

                    ProductFaqs(product.faqs(isArabic), isArabic)

                    footer()
                }
            }

            // Bottom Add to Cart Button bar
            Surface(
                tonalElevation = 4.dp,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp)) {
                if (product.inStock) {
                    Button(
                        onClick = onOrderNow,
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("details_order_now"),
                        colors = ButtonDefaults.buttonColors(containerColor = Terracotta),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(if (isArabic) "اطلبي الآن" else "Order now", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                    Spacer(Modifier.height(10.dp))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                        // Keyed so "we'll let you know" never carries over to another product.
                        !product.inStock -> key(product.id) {
                            NotifyWhenAvailableButton(
                                isArabic = isArabic,
                                signedIn = signedIn,
                                request = onNotifyMe,
                                modifier = Modifier.weight(1f)
                            )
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
}

@Composable
fun FavoritesScreen(
    uiState: ProductUiState,
    actions: CardActions,
    modifier: Modifier = Modifier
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
            ProductListViewed("favorites", uiState.favorites)
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(uiState.favorites, key = { it.id }, contentType = { "product" }) { product ->
                    ProductCard(product, isFavorite = true, actions = actions)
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
