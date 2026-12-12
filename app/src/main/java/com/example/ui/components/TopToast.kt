package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.Primary
import kotlinx.coroutines.delay

enum class TopToastType(val color: Color) {
    Success(Color(0xFF2E9E6A)),
    Error(Color(0xFFD35E4E)),
    Info(Primary)
}

@Stable
class TopToastData internal constructor(
    val id: Long,
    val message: String,
    val type: TopToastType,
    val durationMs: Long
)

/**
 * State for a SweetAlert-style toast that drops in at the top of the screen and dismisses itself.
 * Hold one per screen with [rememberTopToastState], render it with [TopToastHost], and call
 * [show] from anywhere (it is not suspending). A new toast replaces the one on screen.
 */
@Stable
class TopToastState {
    var current: TopToastData? by mutableStateOf(null)
        private set
    private var nextId = 0L

    fun show(message: String, type: TopToastType = TopToastType.Success, durationMs: Long = 2_000) {
        current = TopToastData(++nextId, message, type, durationMs)
    }

    fun dismiss() {
        current = null
    }

    internal fun dismiss(id: Long) {
        if (current?.id == id) current = null
    }
}

@Composable
fun rememberTopToastState(): TopToastState = remember { TopToastState() }

/** Draws the toast of [state]; place it last in a full-size Box so it overlays the content. */
@Composable
fun TopToastHost(state: TopToastState, modifier: Modifier = Modifier) {
    val data = state.current
    // Keep showing the last toast while it animates out (plain holder: no state write in composition).
    val last = remember { arrayOfNulls<TopToastData>(1) }
    if (data != null) last[0] = data
    val shown = data ?: last[0]

    LaunchedEffect(data?.id) {
        if (data != null) {
            delay(data.durationMs)
            state.dismiss(data.id)
        }
    }

    Box(modifier = modifier.fillMaxWidth().statusBarsPadding(), contentAlignment = Alignment.TopCenter) {
        AnimatedVisibility(
            visible = data != null,
            enter = slideInVertically(spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow)) { -it } +
                fadeIn(tween(180)) +
                scaleIn(initialScale = 0.9f),
            exit = slideOutVertically(tween(220)) { -it } + fadeOut(tween(200))
        ) {
            shown?.let { toast -> TopToastCard(toast, onClick = { state.dismiss() }) }
        }
    }
}

@Composable
private fun TopToastCard(toast: TopToastData, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 10.dp,
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .widthIn(max = 480.dp)
            .fillMaxWidth()
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .testTag("top_toast")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ToastIcon(toast)
            Text(
                text = toast.message,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/** Circle badge whose icon "pops" in with a spring, like SweetAlert's success check. */
@Composable
private fun ToastIcon(toast: TopToastData) {
    val pop = remember(toast.id) { Animatable(0f) }
    LaunchedEffect(toast.id) {
        pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium))
    }
    Box(
        modifier = Modifier
            .size(34.dp)
            .background(toast.type.color.copy(alpha = 0.15f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .graphicsLayer {
                    scaleX = pop.value
                    scaleY = pop.value
                }
                .background(toast.type.color, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = when (toast.type) {
                    TopToastType.Success -> Icons.Default.Check
                    TopToastType.Error -> Icons.Default.Close
                    TopToastType.Info -> Icons.Default.Info
                },
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
