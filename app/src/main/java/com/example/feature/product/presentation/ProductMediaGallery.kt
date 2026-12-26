package com.example.feature.product.presentation

import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.core.AppLanguage
import com.example.feature.product.domain.model.ProductMedia
import com.example.ui.theme.Primary
import com.example.ui.theme.PrimaryLight
import kotlin.math.abs
import kotlinx.coroutines.launch

/**
 * Swipeable product gallery (images and videos) with dot indicators and a thumbnail strip.
 * Tapping an item opens [FullScreenMediaViewer]. Only the visible page is composed, images are
 * decoded at their on-screen size, and a video player exists only while that video is playing.
 */
@Composable
fun ProductMediaGallery(
    media: List<ProductMedia>,
    contentDescription: String,
    modifier: Modifier = Modifier,
    height: androidx.compose.ui.unit.Dp = 300.dp
) {
    if (media.isEmpty()) {
        Box(modifier.fillMaxWidth().height(height).background(PrimaryLight))
        return
    }
    val pagerState = rememberPagerState { media.size }
    val scope = rememberCoroutineScope()
    var viewerStart by remember { mutableStateOf<Int?>(null) }
    // Inline playback: the page whose video is playing (null = none). Swiping away stops it.
    var playingPage by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(pagerState.settledPage) {
        if (playingPage != pagerState.settledPage) playingPage = null
    }

    Column(modifier = modifier.fillMaxWidth().testTag("product_gallery")) {
        Box(Modifier.fillMaxWidth().height(height).background(PrimaryLight)) {
            HorizontalPager(
                state = pagerState,
                key = { index -> media[index].url + index },
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val item = media[page]
                when {
                    item.isImage -> AsyncImage(
                        model = item.url,
                        contentDescription = contentDescription,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable { viewerStart = page }
                    )
                    item.isVideo && playingPage == page -> VideoPlayer(
                        url = item.url,
                        active = true,
                        modifier = Modifier.fillMaxSize()
                    )
                    else -> VideoPoster(
                        item = item,
                        modifier = Modifier.fillMaxSize(),
                        onPlay = { if (item.isVideo) playingPage = page else viewerStart = page }
                    )
                }
            }

            if (media.size > 1) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.25f))
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    repeat(media.size) { index ->
                        val selected = index == pagerState.currentPage
                        Box(
                            Modifier
                                .size(if (selected) 8.dp else 6.dp)
                                .clip(CircleShape)
                                .background(if (selected) Color.White else Color.White.copy(alpha = 0.5f))
                        )
                    }
                }
            }
        }

        if (media.size > 1) {
            val thumbsState = rememberLazyListState()
            LaunchedEffect(pagerState.currentPage) { thumbsState.animateScrollToItem(pagerState.currentPage) }
            LazyRow(
                state = thumbsState,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().testTag("gallery_thumbnails")
            ) {
                itemsIndexed(media, key = { index, item -> item.url + index }) { index, item ->
                    val selected = index == pagerState.currentPage
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) Primary else PrimaryLight,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .background(PrimaryLight)
                            .clickable { scope.launch { pagerState.animateScrollToPage(index) } },
                        contentAlignment = Alignment.Center
                    ) {
                        val thumb = if (item.isImage) item.url else item.thumbnail
                        if (thumb != null) {
                            AsyncImage(
                                model = thumb,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        if (!item.isImage) {
                            Icon(
                                Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = if (thumb != null) Color.White else Primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    viewerStart?.let { start ->
        FullScreenMediaViewer(
            media = media,
            startIndex = start,
            contentDescription = contentDescription,
            onDismiss = { index ->
                viewerStart = null
                scope.launch { pagerState.scrollToPage(index) }
            }
        )
    }
}

/** Full-screen viewer: swipe between items, pinch/double-tap to zoom images, play videos. */
@Composable
fun FullScreenMediaViewer(
    media: List<ProductMedia>,
    startIndex: Int,
    contentDescription: String,
    onDismiss: (lastIndex: Int) -> Unit
) {
    val pagerState = rememberPagerState(initialPage = startIndex) { media.size }
    Dialog(
        onDismissRequest = { onDismiss(pagerState.currentPage) },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        // How far the picture has been pulled up or down; far enough and letting go closes the viewer.
        var pulled by remember { mutableFloatStateOf(0f) }
        val closeDistance = with(LocalDensity.current) { 120.dp.toPx() }
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 1f - (abs(pulled) / (closeDistance * 4)).coerceAtMost(0.6f)))
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = { if (abs(pulled) > closeDistance) onDismiss(pagerState.currentPage) else pulled = 0f },
                        onDragCancel = { pulled = 0f }
                    ) { change, amount ->
                        change.consume()
                        pulled += amount
                    }
                }
                .testTag("media_viewer")
        ) {
            HorizontalPager(
                state = pagerState,
                key = { index -> media[index].url + index },
                modifier = Modifier.fillMaxSize().graphicsLayer { translationY = pulled }
            ) { page ->
                val item = media[page]
                val isCurrent = pagerState.settledPage == page
                when {
                    item.isImage -> ZoomableImage(item.url, contentDescription) { onDismiss(pagerState.currentPage) }
                    // Only the settled page gets a player; the others show a poster.
                    item.isVideo && isCurrent -> VideoPlayer(url = item.url, active = true, modifier = Modifier.fillMaxSize())
                    else -> VideoPoster(item = item, modifier = Modifier.fillMaxSize(), onPlay = {})
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = { onDismiss(pagerState.currentPage) },
                    modifier = Modifier.clip(CircleShape).background(Color.Black.copy(alpha = 0.4f))
                ) {
                    Icon(Icons.Default.Close, contentDescription = AppLanguage.text("إغلاق", "Close"), tint = Color.White)
                }
                if (media.size > 1) {
                    Text(
                        text = "${pagerState.currentPage + 1} / ${media.size}",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.4f))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

/**
 * Pinch-zoom / pan / double-tap image. At 1x, one-finger drags are left to the pager so swiping
 * between items keeps working; once zoomed, drags pan the image instead.
 */
@Composable
private fun ZoomableImage(url: String, contentDescription: String, onTapOutside: () -> Unit) {
    // The picture's own width and height, to tell it apart from the black around it.
    var picture by remember { mutableStateOf(Size.Unspecified) }
    val tapOutside by rememberUpdatedState(onTapOutside)
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val context = LocalContext.current

    fun clamp(raw: Offset, s: Float): Offset {
        val maxX = size.width * (s - 1f) / 2f
        val maxY = size.height * (s - 1f) / 2f
        return Offset(raw.x.coerceIn(-maxX, maxX), raw.y.coerceIn(-maxY, maxY))
    }

    val request = remember(url) {
        // Decode bigger than the screen (capped) so zooming stays sharp without loading originals.
        ImageRequest.Builder(context).data(url).size(2048).precision(Precision.INEXACT).build()
    }
    AsyncImage(
        model = request,
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        onSuccess = { picture = it.painter.intrinsicSize },
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { size = it }
            .pointerInput(Unit) {
                detectTapGestures(onTap = { tap ->
                    if (scale == 1f && !isOnPicture(tap, size, picture)) tapOutside()
                }, onDoubleTap = { tap ->
                    if (scale > 1f) {
                        scale = 1f
                        offset = Offset.Zero
                    } else {
                        scale = 2.5f
                        val center = Offset(size.width / 2f, size.height / 2f)
                        offset = clamp((center - tap) * 1.5f, 2.5f)
                    }
                })
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val fingers = event.changes.count { it.pressed }
                        if (fingers > 1 || scale > 1f) {
                            val newScale = (scale * event.calculateZoom()).coerceIn(1f, 5f)
                            offset = if (newScale == 1f) Offset.Zero else clamp(offset + event.calculatePan(), newScale)
                            scale = newScale
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = offset.x
                translationY = offset.y
            }
    )
}

/** Whether [tap] lands on a picture of this size fitted inside [box]; true until the size is known. */
internal fun isOnPicture(tap: Offset, box: IntSize, picture: Size): Boolean {
    if (picture == Size.Unspecified || picture.width <= 0f || picture.height <= 0f) return true
    val scale = minOf(box.width / picture.width, box.height / picture.height)
    return abs(tap.x - box.width / 2f) <= picture.width * scale / 2f &&
        abs(tap.y - box.height / 2f) <= picture.height * scale / 2f
}

@Composable
private fun VideoPoster(item: ProductMedia, modifier: Modifier, onPlay: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    Box(
        modifier = modifier
            .background(Color.Black)
            .clickable {
                // YouTube links can't play in ExoPlayer: open them in the YouTube app / browser.
                if (item.isYouTube) runCatching { uriHandler.openUri(item.url) } else onPlay()
            },
        contentAlignment = Alignment.Center
    ) {
        item.thumbnail?.let {
            AsyncImage(model = it, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
        }
        Box(
            Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.9f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.PlayArrow,
                contentDescription = AppLanguage.text("تشغيل الفيديو", "Play video"),
                tint = Primary,
                modifier = Modifier.size(40.dp)
            )
        }
    }
}

/**
 * A Media3 player bound to this composable's lifetime: created when shown, paused when the app
 * goes to the background or [active] turns false, and released as soon as it leaves composition.
 */
@OptIn(UnstableApi::class)
@Composable
private fun VideoPlayer(url: String, active: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val player = remember(url) {
        ExoPlayer.Builder(context.applicationContext).build().apply {
            setMediaItem(MediaItem.fromUri(url))
            prepare()
        }
    }
    LaunchedEffect(player, active) { player.playWhenReady = active }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(player, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) player.pause()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            player.release()
        }
    }

    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                this.player = player
                useController = true
                setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
            }
        },
        update = { it.player = player },
        onRelease = { it.player = null },
        modifier = modifier.background(Color.Black).testTag("video_player")
    )
}
