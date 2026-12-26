package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.AppLanguage
import com.example.ui.theme.DiscountRed
import com.example.ui.theme.Divider
import com.example.ui.theme.Ink

/**
 * What the product UI needs to know about the cart: each product's quantity and which products
 * are being added right now. Immutable so product cards only recompose when their own entry changes.
 */
@Immutable
data class CartSnapshot(
    val quantities: Map<String, Int> = emptyMap(),
    val addingIds: Set<String> = emptySet()
) {
    fun qty(productId: String): Int = quantities[productId] ?: 0
    fun isAdding(productId: String): Boolean = productId in addingIds
}

/** The three states of a product's cart control. */
private enum class CartControlState { Add, Adding, InCart }

/**
 * Compact add-to-cart control for product cards: a cart button, a spinner while the add runs,
 * then a quantity stepper (- qty +) that stays in sync with the cart.
 *
 * [addContent] draws the "not in cart yet" state, so each card keeps its own look.
 */
@Composable
fun CartStepperControl(
    qty: Int,
    isAdding: Boolean,
    onChangeQty: (Int) -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Color(0xFF1A8077),
    height: Dp = 32.dp,
    testTag: String = "cart_control",
    /** Stretch across the space given, with the buttons at the two ends and the number between them. */
    fillWidth: Boolean = false,
    addContent: @Composable () -> Unit
) {
    val state = when {
        isAdding -> CartControlState.Adding
        qty > 0 -> CartControlState.InCart
        else -> CartControlState.Add
    }
    AnimatedContent(
        targetState = state,
        transitionSpec = {
            (fadeIn(tween(160)) + scaleIn(initialScale = 0.85f, animationSpec = tween(160)))
                .togetherWith(fadeOut(tween(100)))
        },
        contentAlignment = Alignment.Center,
        label = "cart_control",
        modifier = modifier
    ) { target ->
        when (target) {
            CartControlState.Add -> addContent()
            CartControlState.Adding -> Box(
                modifier = Modifier
                    .height(height)
                    .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier.widthIn(min = height))
                    .clip(RoundedCornerShape(8.dp))
                    .background(color)
                    .testTag("${testTag}_loading"),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(height * 0.5f))
            }
            CartControlState.InCart -> Row(
                modifier = Modifier
                    .height(height)
                    .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White)
                    .border(1.dp, Divider, RoundedCornerShape(8.dp))
                    .testTag("${testTag}_stepper"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StepperButton(
                    icon = if (qty <= 1) Icons.Default.Delete else MinusIcon,
                    description = AppLanguage.text("إنقاص", "Decrease"),
                    size = height,
                    color = DiscountRed,
                    onClick = { onChangeQty(qty - 1) }
                )
                Text(
                    text = qty.toString(),
                    color = Ink,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (height >= 44.dp) 18.sp else 16.sp,
                    modifier = if (fillWidth) Modifier.weight(1f) else Modifier.widthIn(min = 36.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                StepperButton(
                    icon = Icons.Default.Add,
                    description = AppLanguage.text("زيادة", "Increase"),
                    size = height,
                    color = color,
                    onClick = { onChangeQty(qty + 1) }
                )
            }
        }
    }
}

/** Default "add" face for [CartStepperControl]: a square cart button. */
@Composable
fun AddToCartIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Color(0xFF1A8077),
    size: Dp = 32.dp,
    icon: ImageVector = Icons.Default.ShoppingCart
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(8.dp))
            .background(color)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = AppLanguage.text("أضيفي إلى السلة", "Add to cart"),
            tint = Color.White,
            modifier = Modifier.size(size / 2)
        )
    }
}

@Composable
private fun StepperButton(icon: ImageVector, description: String, size: Dp, color: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(size)
            .background(color)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = Color.White, modifier = Modifier.size(size / 2))
    }
}

/** A minus sign; material-icons-core has no "Remove" glyph worth pulling icons-extended for. */
private val MinusIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "Minus",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(19f, 13f)
            horizontalLineTo(5f)
            verticalLineToRelative(-2f)
            horizontalLineToRelative(14f)
            close()
        }
    }.build()
}
