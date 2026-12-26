package com.example.feature.cart.presentation

import com.posthog.android.replay.PostHogMaskModifier.postHogMask
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.formatPrice
import com.example.feature.cart.domain.model.CartItem
import com.example.feature.giftbox.GiftLine
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartDrawerContent(
    uiState: CartUiState,
    isArabic: Boolean,
    onCloseCart: () -> Unit,
    onIncrementQty: (String, Int) -> Unit,
    onDecrementQty: (String, Int) -> Unit,
    onRemoveItem: (String) -> Unit,
    onCheckout: () -> Unit,
    modifier: Modifier = Modifier,
    onEditGift: (GiftLine) -> Unit = {},
    onRemoveGift: (String) -> Unit = {}
) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .width(360.dp)
            .background(MaterialTheme.colorScheme.background)
            .testTag("cart_drawer")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.nav_cart),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Primary
                )
                IconButton(
                    onClick = onCloseCart,
                    modifier = Modifier.testTag("close_cart_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close Cart",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            Divider(color = MaterialTheme.colorScheme.surfaceVariant)

            if (uiState.isEmpty) {
                // Empty state
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ShoppingCart,
                            contentDescription = null,
                            tint = Primary.copy(alpha = 0.3f),
                            modifier = Modifier.size(80.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.empty_cart),
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                        )
                    }
                }
            } else {
                // Free Delivery Progress Banner
                val deliveryThreshold = 2001.0
                val subtotal = uiState.subtotal
                val progress = (subtotal / deliveryThreshold).toFloat().coerceIn(0f, 1f)
                val remaining = deliveryThreshold - subtotal

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PrimaryLight)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = if (uiState.isFreeDelivery) {
                            if (isArabic) "مبروك! حصلتِ على توصيل مجاني 🎉" else "Congrats! You got Free Delivery 🎉"
                        } else {
                            if (isArabic) {
                                "أضيفي ${formatPrice(remaining)} أخرى للحصول على توصيل مجاني!"
                            } else {
                                "Add ${formatPrice(remaining)} more for FREE Delivery!"
                            }
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = Primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    // Once delivery is free the bar is full and only takes room.
                    if (!uiState.isFreeDelivery) {
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = progress,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp)),
                            color = Accent,
                            trackColor = Color.White
                        )
                    }
                }

                // Cart list
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(uiState.gifts, key = { "gift_" + it.key }) { line ->
                        GiftCartRow(line, onEdit = { onEditGift(line) }, onRemove = { onRemoveGift(line.key) })
                    }
                    items(uiState.cartItems, key = { it.productId }) { item ->
                        CartItemRow(
                            item = item,
                            isArabic = isArabic,
                            onIncrement = { onIncrementQty(item.productId, item.qty) },
                            onDecrement = { onDecrementQty(item.productId, item.qty) },
                            onRemove = { onRemoveItem(item.productId) }
                        )
                    }
                }

                Divider(color = MaterialTheme.colorScheme.surfaceVariant)

                // Summary: kept short so the list above gets the screen.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.subtotal) + " " + formatPrice(subtotal + uiState.packaging) + "  ·  " +
                            stringResource(R.string.delivery_fee) + " " +
                            if (uiState.isFreeDelivery) stringResource(R.string.free) else formatPrice(uiState.deliveryFee),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.total),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Primary
                        )
                        Text(
                            text = formatPrice(uiState.total),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Primary
                        )
                    }
                    Button(
                        onClick = onCheckout,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("checkout_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = Primary),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = when {
                                uiState.shipsToRecipient -> if (isArabic) "إتمام الشراء" else "Checkout"
                                isArabic -> "إتمام الشراء (الدفع عند الاستلام)"
                                else -> "Checkout (Cash on Delivery)"
                            },
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/** A gift box in the cart: its card can be changed, or the whole box removed. */
@Composable
private fun GiftCartRow(line: GiftLine, onEdit: () -> Unit, onRemove: () -> Unit) {
    val isArabic = com.example.core.AppLanguage.isArabic
    Card(
        modifier = Modifier.fillMaxWidth().testTag("cart_gift_${line.box.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PrimaryLight)
    ) {
        Column(Modifier.padding(12.dp).postHogMask()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(line.box.name(isArabic), Modifier.weight(1f), fontWeight = FontWeight.ExtraBold, color = Ink)
                Text(formatPrice(line.box.price), fontWeight = FontWeight.Bold, color = Primary)
            }
            Text(
                line.box.items.joinToString(if (isArabic) "، " else ", ") { it.product.name(isArabic) },
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                if (isArabic) "إلى: ${line.card.cardTo} · قبل ${line.card.neededBy}" else "To: ${line.card.cardTo} · before ${line.card.neededBy}",
                style = MaterialTheme.typography.labelMedium
            )
            if (!line.box.available) {
                Text(
                    if (isArabic) "فيه منتج في البوكس ده خلص. شيليه عشان تكملي الطلب." else "A product in this box has sold out. Remove the box to place your order.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Row {
                TextButton(onClick = onEdit) { Text(if (isArabic) "تعديل الكارت" else "Edit card", fontWeight = FontWeight.Bold) }
                TextButton(onClick = onRemove) { Text(if (isArabic) "إزالة البوكس" else "Remove box", color = TextSecondary) }
            }
        }
    }
}

@Composable
fun CartItemRow(
    item: CartItem,
    isArabic: Boolean,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onRemove: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cart_item_${item.productId}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Product image
            AsyncImage(
                model = item.imageUrl,
                contentDescription = null,
                modifier = Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(PrimaryLight),
                contentScale = ContentScale.Fit
            )

            Spacer(modifier = Modifier.width(12.dp))

            // Text info
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = item.brand(isArabic),
                    style = MaterialTheme.typography.labelSmall,
                    color = Accent,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = item.productName(isArabic),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = formatPrice(item.price),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Primary,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Quantity selector and delete
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxHeight()
            ) {
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Remove",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    QuantityButton(ImageVector.vectorResource(R.drawable.ic_minus), "Decrease", onDecrement)

                    Text(
                        text = item.qty.toString(),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    QuantityButton(Icons.Default.Add, "Increase", onIncrement)
                }
            }
        }
    }
}

@Composable
private fun QuantityButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(PrimaryLight)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icon, contentDescription = description, tint = Primary, modifier = Modifier.size(18.dp))
    }
}

private val EGYPT_MOBILE = Regex("^(\\+?20|0)?1[0125]\\d{8}$")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutScreen(
    uiState: CartUiState,
    isArabic: Boolean,
    onBack: () -> Unit,
    onPlaceOrder: (name: String, address: String, phone: String, notes: String?) -> Unit,
    isLoggedIn: Boolean,
    initialName: String,
    initialPhone: String,
    initialCode: String,
    onApplyPromo: (String) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    onSignIn: () -> Unit = {},
    onUsePointsChange: (Boolean) -> Unit = {},
    onRemovePromo: () -> Unit = {},
    /** Where to send the transfer when a gift goes to the recipient. */
    prepayDetails: String? = null
) {
    var name by remember { mutableStateOf(initialName) }
    var address by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf(initialPhone) }
    var notes by remember { mutableStateOf("") }
    var code by remember { mutableStateOf(initialCode) }
    val promo = uiState.promo
    // The server's subtotal is before product discounts, so it is never below the app's own.
    val shownSubtotal = promo?.subtotal?.coerceAtLeast(uiState.subtotal) ?: uiState.subtotal
    val freeShipping = shownSubtotal > 2000.0
    val shipping = if (freeShipping) 0.0 else 50.0
    // Loyalty points go towards the products after any promo code, never the shipping.
    val points = if (isLoggedIn) uiState.points else null
    val redeemablePoints = points?.redeemableFor(shownSubtotal - (promo?.discount ?: 0.0)) ?: 0
    val pointsApplied = uiState.usePoints && redeemablePoints > 0
    val pointsDiscount = if (pointsApplied) points!!.discountFor(redeemablePoints) else 0.0
    val shownTotal = shownSubtotal + uiState.packaging - (promo?.discount ?: 0.0) - pointsDiscount + shipping
    var nameError by remember { mutableStateOf(false) }
    var addressError by remember { mutableStateOf(false) }
    var phoneError by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.place_order), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        // The order button lives in the bottom bar (not inside the scrolling form), so it can never
        // cover the last input; it rides above the keyboard and the navigation bar.
        bottomBar = {
            if (!uiState.checkoutSuccess) {
                Surface(shadowElevation = 8.dp, color = MaterialTheme.colorScheme.background) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .imePadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        if (uiState.checkoutError != null) {
                            Text(
                                text = uiState.checkoutError,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                                    .postHogMask()
                            )
                        }

                        Button(
                            onClick = {
                                val isNameEmpty = name.isBlank()
                                val isAddrEmpty = address.isEmpty()
                                val isPhoneInvalid = !phone.trim().matches(EGYPT_MOBILE)
                                nameError = isNameEmpty
                                addressError = isAddrEmpty
                                phoneError = isPhoneInvalid
                                if (!isNameEmpty && !isAddrEmpty && !isPhoneInvalid) {
                                    onPlaceOrder(name.trim(), address.trim(), phone.trim(), notes.trim().ifBlank { null })
                                }
                            },
                            enabled = !uiState.isPlacingOrder && !uiState.isApplyingPromo,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("submit_checkout"),
                            colors = ButtonDefaults.buttonColors(containerColor = Primary),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            if (uiState.isPlacingOrder) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(
                                    text = stringResource(R.string.place_order),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                            }
                        }
                    }
                }
            }
        },
        modifier = modifier.testTag("checkout_screen")
    ) { paddingValues ->
        if (uiState.checkoutSuccess) {
            // Success animation or message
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
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = Primary,
                        modifier = Modifier.size(100.dp)
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Text(
                        text = stringResource(R.string.order_success),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Primary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (isArabic) "سيصلك طلبك خلال 3-7 أيام عمل في جميع محافظات مصر." else "Your order will arrive within 3-7 working days across Egypt.",
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                        color = TextSecondary
                    )
                    uiState.placedOrder?.let { order ->
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (isArabic) {
                                "طلب رقم ${order.id} · الإجمالي ${formatPrice(order.total)}"
                            } else {
                                "Order #${order.id} · Total ${formatPrice(order.total)}"
                            },
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.postHogMask()
                        )
                    }
                    Spacer(modifier = Modifier.height(32.dp))
                    Button(
                        onClick = onDone,
                        colors = ButtonDefaults.buttonColors(containerColor = Primary),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.width(200.dp)
                    ) {
                        Text(if (isArabic) "العودة للرئيسية" else "Back to Home", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(MaterialTheme.colorScheme.background)
                    .padding(horizontal = 16.dp)
            ) {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    item {
                        // Summary Card
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(12.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp).postHogMask()) {
                                Text(
                                    text = if (isArabic) "ملخص الدفع" else "Payment Summary",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Primary
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(stringResource(R.string.subtotal), color = TextSecondary)
                                    Text(
                                        text = formatPrice(shownSubtotal + uiState.packaging),
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(stringResource(R.string.delivery_fee), color = TextSecondary)
                                    Text(
                                        text = if (freeShipping) {
                                            stringResource(R.string.free)
                                        } else {
                                            formatPrice(shipping)
                                        },
                                        fontWeight = FontWeight.Medium,
                                        color = if (freeShipping) Primary else TextPrimary
                                    )
                                }
                                promo?.let {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(if (isArabic) "خصم ${it.code}" else "Discount ${it.code}", color = TextSecondary)
                                        Text("\u200E-" + formatPrice(it.discount), color = Primary)
                                    }
                                }
                                if (pointsApplied) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(if (isArabic) "خصم النقاط" else "Points discount", color = TextSecondary)
                                        Text("\u200E-" + formatPrice(pointsDiscount), color = Primary)
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Divider(color = MaterialTheme.colorScheme.surfaceVariant)
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        stringResource(R.string.total),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = formatPrice(shownTotal),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Primary
                                    )
                                }
                            }
                        }
                    }

                    item {
                        PromoCodeCard(
                            code = code,
                            onCodeChange = { code = it.uppercase() },
                            isArabic = isArabic,
                            isLoggedIn = isLoggedIn,
                            uiState = uiState,
                            onApply = { onApplyPromo(code) },
                            onRemove = {
                                code = ""
                                onRemovePromo()
                            },
                            onSignIn = onSignIn
                        )
                    }

                    if (points != null && points.balance > 0 && points.pointValue > 0.0) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth().testTag("points_card"),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp).postHogMask()) {
                                    Text(
                                        text = if (isArabic) "نقاطك: ${points.balance}" else "Your points: ${points.balance}",
                                        fontWeight = FontWeight.Bold,
                                        color = Primary
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    if (redeemablePoints > 0) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Checkbox(
                                                checked = uiState.usePoints,
                                                onCheckedChange = onUsePointsChange,
                                                modifier = Modifier.testTag("use_points")
                                            )
                                            Text(
                                                if (isArabic) {
                                                    "استخدمي $redeemablePoints نقطة واخصمي ${formatPrice(points.discountFor(redeemablePoints))}"
                                                } else {
                                                    "Use $redeemablePoints points for ${formatPrice(points.discountFor(redeemablePoints))} off"
                                                }
                                            )
                                        }
                                    } else {
                                        Text(
                                            if (isArabic) "تقدري تستخدمي النقاط من ${points.minPointsToRedeem} نقطة."
                                            else "Points can be used from ${points.minPointsToRedeem} points.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (uiState.shipsToRecipient) item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = PrimaryLight),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(Modifier.padding(16.dp).postHogMask()) {
                                Text(if (isArabic) "الدفع بتحويل مقدم" else "Payment by transfer, in advance", fontWeight = FontWeight.Bold, color = Primary)
                                Text(
                                    if (isArabic) "البوكس رايح على عنوانها، فمفيش دفع عند الاستلام. حوّلي الإجمالي على البيانات دي، وهنأكد الطلب لما التحويل يوصل."
                                    else "The box is going to their address, so there is no cash on delivery. Transfer the total to these details and we confirm the order when it arrives.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                prepayDetails?.let { Text(it, fontWeight = FontWeight.Bold) }
                            }
                        }
                    }

                    if (!uiState.shipsToRecipient) item {
                        // Payment method info
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = PrimaryLight),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp).postHogMask(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = Primary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = stringResource(R.string.cash_on_delivery),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Primary
                                    )
                                    Text(
                                        text = if (isArabic) "الدفع نقداً عند استلام الشحنة أمام منزلك." else "Pay cash when the order is delivered to your doorstep.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Primary.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }
                    }

                    item {
                        // Input fields
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = if (isArabic) "تفاصيل التوصيل" else "Delivery Details",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Primary
                            )

                            OutlinedTextField(
                                value = name,
                                onValueChange = {
                                    name = it
                                    nameError = it.isBlank()
                                },
                                label = { Text(if (isArabic) "الاسم بالكامل" else "Full name") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("name_input")
                                    .postHogMask(),
                                isError = nameError,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Primary,
                                    unfocusedBorderColor = Color.Gray,
                                    focusedLabelColor = Primary
                                )
                            )

                            OutlinedTextField(
                                value = address,
                                onValueChange = {
                                    address = it
                                    addressError = it.isEmpty()
                                },
                                label = {
                                    Text(
                                        if (uiState.shipsToRecipient) (if (isArabic) "عنوان توصيل الهدية" else "Where to deliver the gift")
                                        else stringResource(R.string.delivery_address)
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("address_input")
                                    .postHogMask(),
                                isError = addressError,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Primary,
                                    unfocusedBorderColor = Color.Gray,
                                    focusedLabelColor = Primary
                                )
                            )

                            OutlinedTextField(
                                value = phone,
                                onValueChange = {
                                    phone = it
                                    phoneError = !it.matches(EGYPT_MOBILE)
                                },
                                label = { Text(stringResource(R.string.phone_number)) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("phone_input")
                                    .postHogMask(),
                                isError = phoneError,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Primary,
                                    unfocusedBorderColor = Color.Gray,
                                    focusedLabelColor = Primary
                                )
                            )
                            OutlinedTextField(
                                value = notes,
                                onValueChange = { notes = it },
                                label = { Text(if (isArabic) "ملاحظات للتوصيل (اختياري)" else "Delivery notes (optional)") },
                                modifier = Modifier.fillMaxWidth().postHogMask()
                            )
                        }
                    }
                }

            }
        }
    }
}

/**
 * Promo code field + Apply button with loading, error and success states. Signed-in shoppers get
 * the server quote (POST cart/promo-code, same as the website). Guests can type a code too: it is
 * saved and applied right after they sign in, because the endpoint needs an account.
 */
@Composable
private fun PromoCodeCard(
    code: String,
    onCodeChange: (String) -> Unit,
    isArabic: Boolean,
    isLoggedIn: Boolean,
    uiState: CartUiState,
    onApply: () -> Unit,
    onRemove: () -> Unit,
    onSignIn: () -> Unit
) {
    val promo = uiState.promo
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp).postHogMask(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = if (isArabic) "كود الخصم" else "Promo code",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Primary
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = code,
                    onValueChange = onCodeChange,
                    placeholder = { Text(if (isArabic) "أدخلي الكود" else "Enter code") },
                    singleLine = true,
                    isError = uiState.promoError != null,
                    enabled = !uiState.isApplyingPromo,
                    keyboardOptions = KeyboardOptions(
                        capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.Characters,
                        imeAction = androidx.compose.ui.text.input.ImeAction.Done
                    ),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { onApply() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Primary,
                        unfocusedBorderColor = Color.Gray,
                        focusedLabelColor = Primary
                    ),
                    modifier = Modifier.weight(1f).testTag("promo_input")
                )
                Button(
                    onClick = onApply,
                    enabled = code.isNotBlank() && !uiState.isApplyingPromo,
                    colors = ButtonDefaults.buttonColors(containerColor = Accent),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.height(56.dp).testTag("promo_apply")
                ) {
                    if (uiState.isApplyingPromo) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    } else {
                        Text(if (isArabic) "تطبيق" else "Apply", fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (promo != null) {
                TextButton(
                    onClick = onRemove,
                    enabled = !uiState.isApplyingPromo && !uiState.isPlacingOrder,
                    modifier = Modifier.testTag("promo_remove")
                ) {
                    Text(
                        if (isArabic) "إزالة الكود ${promo.code}" else "Remove code ${promo.code}",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            when {
                uiState.promoError != null -> PromoStatus(uiState.promoError, Color(0xFFB3261E), Color(0xFFFDECEA))
                promo != null -> PromoStatus(
                    text = if (isArabic) {
                        "تم تطبيق الكود ${promo.code} · وفّرتِ ${promo.discount.toInt()} ج.م"
                    } else {
                        "Code ${promo.code} applied · You save EGP ${promo.discount.toInt()}"
                    },
                    color = Color(0xFF1B6B47),
                    background = Color(0xFFE7F6EE)
                )
                !isLoggedIn && uiState.promoNeedsLogin -> Column {
                    PromoStatus(
                        text = if (isArabic) {
                            "أكواد الخصم للحسابات المسجلة. سجّلي الدخول وهنطبّق الكود $code تلقائياً."
                        } else {
                            "Promo codes need an account. Sign in and we'll apply ${code.ifBlank { "your code" }} automatically."
                        },
                        color = Color(0xFF7A5200),
                        background = Color(0xFFFFF4DE)
                    )
                    TextButton(onClick = onSignIn, modifier = Modifier.testTag("promo_sign_in")) {
                        Text(if (isArabic) "تسجيل الدخول" else "Sign in", color = Primary, fontWeight = FontWeight.Bold)
                    }
                }
                !isLoggedIn -> Column {
                    Text(
                        text = if (isArabic) "سجّلي الدخول لاستخدام كود الخصم ونقاطك." else "Sign in to use a promo code or your points.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    TextButton(onClick = onSignIn) {
                        Text(if (isArabic) "تسجيل الدخول" else "Sign in", color = Primary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun PromoStatus(text: String, color: Color, background: Color) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.Medium,
        color = color,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(background)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    )
}
