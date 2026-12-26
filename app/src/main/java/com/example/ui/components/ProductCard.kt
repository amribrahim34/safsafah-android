package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.AppLanguage
import com.example.core.formatPrice
import com.example.feature.product.domain.model.Product
import com.example.ui.theme.*

/** What a product card can do. [onOrderNow] is null for signed-in shoppers, as on the website. */
data class CardActions(
    val onOpen: (Product) -> Unit,
    val onToggleFavorite: (Product) -> Unit,
    val onAddToCart: (Product) -> Unit,
    val onOrderNow: ((Product) -> Unit)? = null,
    /** Cart quantities and in-flight adds, so a card shows a stepper once its product is in the cart. */
    val cart: CartSnapshot = CartSnapshot(),
    val onChangeQty: (Product, Int) -> Unit = { _, _ -> }
)

/** The website's product card. */
@Composable
fun ProductCard(product: Product, isFavorite: Boolean, actions: CardActions, modifier: Modifier = Modifier) {
    val isArabic = AppLanguage.isArabic
    val border = when {
        product.isRecommended -> BorderStroke(2.dp, Primary)
        isFavorite -> BorderStroke(2.dp, HeartColor)
        else -> BorderStroke(1.dp, Divider)
    }
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { actions.onOpen(product) }
            .testTag("product_card_${product.id}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = border,
        shadowElevation = 2.dp
    ) {
        Column {
            // A square picture across the whole card: the product is what shoppers look at first.
            Box(Modifier.fillMaxWidth().aspectRatio(1f).background(Color.White)) {
                AsyncImage(
                    model = product.imageUrl,
                    contentDescription = product.name(isArabic),
                    modifier = Modifier.fillMaxSize().padding(2.dp),
                    contentScale = ContentScale.Fit
                )
                IconButton(
                    onClick = { actions.onToggleFavorite(product) },
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                        .size(40.dp)
                        .testTag("favorite_btn_${product.id}")
                ) {
                    Box(
                        Modifier.size(32.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.92f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = AppLanguage.text("المفضلة", "Favorite"),
                            tint = if (isFavorite) HeartColor else TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                ProductBadge(product, Modifier.align(Alignment.TopEnd).padding(8.dp))
                if (product.rating > 0) {
                    Row(
                        Modifier
                            .align(Alignment.BottomStart)
                            .padding(6.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.92f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Star, null, tint = StarColor, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(
                            product.rating.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            // Name, price and the button sit close together; the brand is left to the product page.
            Column(Modifier.padding(horizontal = 10.dp).padding(top = 6.dp, bottom = 8.dp)) {
                Text(
                    product.name(isArabic),
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                    fontWeight = FontWeight.Bold,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                // Both prices share a line, so cards in a row stay level with or without a discount.
                Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        formatPrice(product.price),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                    if (product.hasDiscount) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            formatPrice(product.originalPrice),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            textDecoration = TextDecoration.LineThrough,
                            maxLines = 1
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                CardButtons(product, actions)
            }
        }
    }
}

@Composable
private fun CardButtons(product: Product, actions: CardActions) {
    val shape = RoundedCornerShape(10.dp)
    val addTag = Modifier.testTag("add_to_cart_btn_${product.id}")
    if (!product.inStock) {
        OutlinedButton(onClick = {}, enabled = false, shape = shape, modifier = Modifier.fillMaxWidth().height(40.dp)) {
            Text(AppLanguage.text("غير متوفر", "Out of stock"), style = MaterialTheme.typography.labelMedium)
        }
        return
    }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        CartStepperControl(
            qty = actions.cart.qty(product.id),
            isAdding = actions.cart.isAdding(product.id),
            onChangeQty = { actions.onChangeQty(product, it) },
            height = 40.dp,
            testTag = "card_cart_${product.id}",
            modifier = Modifier.fillMaxWidth(),
            fillWidth = true
        ) { AddButtons(product, actions, shape, addTag) }
    }
}

@Composable
private fun AddButtons(product: Product, actions: CardActions, shape: RoundedCornerShape, addTag: Modifier) {
    val orderNow = actions.onOrderNow
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (orderNow != null) {
            Button(
                onClick = { orderNow(product) },
                shape = shape,
                colors = ButtonDefaults.buttonColors(containerColor = Terracotta),
                contentPadding = PaddingValues(horizontal = 4.dp),
                modifier = Modifier.weight(1f).height(40.dp)
            ) {
                Text(AppLanguage.text("اطلبي الآن", "Order now"), style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
            FilledIconButton(
                onClick = { actions.onAddToCart(product) },
                shape = shape,
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = Primary, contentColor = Color.White),
                modifier = addTag.size(40.dp)
            ) {
                Icon(
                    Icons.Filled.ShoppingCart,
                    contentDescription = AppLanguage.text("أضيفي للسلة", "Add to cart"),
                    modifier = Modifier.size(18.dp)
                )
            }
        } else {
            Button(
                onClick = { actions.onAddToCart(product) },
                shape = shape,
                colors = ButtonDefaults.buttonColors(containerColor = Primary),
                contentPadding = PaddingValues(horizontal = 4.dp),
                modifier = addTag.weight(1f).height(40.dp)
            ) {
                Icon(Icons.Filled.ShoppingCart, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(AppLanguage.text("أضيفي للسلة", "Add to cart"), style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
        }
    }
}

@Composable
fun ProductBadge(product: Product, modifier: Modifier = Modifier) {
    // Like the website, a discounted recommendation shows both.
    Column(modifier, horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (product.isRecommended) {
            BadgeLabel(
                AppLanguage.text("موصى به", "Recommended"),
                Primary,
                Modifier.testTag("recommended_badge_${product.id}")
            )
        }
        // The left-to-right mark keeps the minus sign in front of the number in Arabic.
        if (product.hasDiscount) BadgeLabel("\u200E-${product.discountPercentage ?: 0}%", DiscountRed)
    }
}

@Composable
private fun BadgeLabel(text: String, color: Color, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier.clip(CircleShape).background(color).padding(horizontal = 8.dp, vertical = 2.dp),
        style = MaterialTheme.typography.labelSmall,
        color = Color.White,
        fontWeight = FontWeight.Bold
    )
}

/** Two cards to a row, for sections inside a scrolling page. */
@Composable
fun ProductPairs(products: List<Product>, favoriteIds: Set<String>, actions: CardActions) {
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        products.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { product ->
                    ProductCard(product, product.id in favoriteIds, actions, Modifier.weight(1f))
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** Lets full-width content ignore its parent's side padding of [by]. */
fun Modifier.layoutBleed(by: Dp): Modifier = layout { measurable, constraints ->
    val extra = by.roundToPx() * 2
    val placeable = measurable.measure(constraints.copy(maxWidth = constraints.maxWidth + extra))
    layout(constraints.maxWidth, placeable.height) { placeable.place(-by.roundToPx(), 0) }
}
