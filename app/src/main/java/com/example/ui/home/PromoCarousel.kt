package com.example.ui.home

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.AppLanguage
import com.example.ui.theme.*

/** The picture under a banner's words. */
internal sealed interface PromoArt {
    data class Picture(@DrawableRes val image: Int) : PromoArt
    data object Concerns : PromoArt
    data object SkinTypes : PromoArt
}

/** One banner in the carousel at the top of the home page. */
internal class Promo(
    val title: String,
    val subtitle: String,
    val button: String,
    /** The colour around the artwork, so its faded edges disappear into the card. */
    val background: Color,
    val art: PromoArt,
    val tag: String,
    val onClick: () -> Unit
)

/** Tall banners made for a phone, the next one peeking in, with a dot for each. */
@Composable
internal fun PromoCarousel(promos: List<Promo>) {
    val pager = rememberPagerState(pageCount = { promos.size })
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        HorizontalPager(
            state = pager,
            contentPadding = PaddingValues(horizontal = 20.dp),
            pageSpacing = 10.dp,
            modifier = Modifier.padding(top = 8.dp)
        ) { page ->
            promos.getOrNull(page)?.let { PromoCard(it) }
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

/** Headline, one line of detail, the picture, then a full-width button under the thumb. */
@Composable
private fun PromoCard(promo: Promo) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(440.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(promo.background)
            .clickable(onClickLabel = promo.button, onClick = promo.onClick)
            .testTag(promo.tag)
    ) {
        Leaf(Modifier.align(Alignment.TopEnd))
        Leaf(Modifier.align(Alignment.BottomStart).rotate(180f))
        Column(
            Modifier.fillMaxSize().padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                promo.title,
                style = MaterialTheme.typography.headlineMedium.copy(lineHeight = 36.sp),
                fontWeight = FontWeight.ExtraBold,
                color = PrimaryDark,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(promo.subtitle, style = MaterialTheme.typography.bodyLarge, color = TextPrimary, textAlign = TextAlign.Center)
            // The picture takes what the words leave, so large system fonts shrink it instead of cutting the button.
            Box(Modifier.weight(1f).fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                when (val art = promo.art) {
                    is PromoArt.Picture -> AsyncImage(
                        model = art.image,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                    PromoArt.Concerns -> ConcernsArt()
                    PromoArt.SkinTypes -> SkinTypesArt()
                }
            }
            Surface(shape = CircleShape, color = Primary, modifier = Modifier.fillMaxWidth()) {
                Text(
                    promo.button,
                    Modifier.padding(vertical = 14.dp),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun Leaf(modifier: Modifier) {
    Image(painterResource(R.drawable.banner_leaf), null, modifier.size(width = 72.dp, height = 61.dp).alpha(0.7f))
}

/** Four concerns, two by two. */
@Composable
private fun ConcernsArt() {
    val concerns = listOf(
        R.drawable.banner_concern_acne to AppLanguage.text("حب الشباب", "Acne"),
        R.drawable.banner_concern_pigment to AppLanguage.text("التصبغات", "Dark spots"),
        R.drawable.banner_concern_dryness to AppLanguage.text("الجفاف", "Dryness"),
        R.drawable.banner_concern_pores to AppLanguage.text("المسامات", "Pores")
    )
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        concerns.chunked(2).forEach { pair ->
            Row(Modifier.weight(1f).fillMaxWidth()) {
                pair.forEach { (image, name) ->
                    Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.weight(1f).aspectRatio(1f, matchHeightConstraintsFirst = true).clip(CircleShape)) {
                            // The circle sits just inside its picture; scaling hides the paper around it.
                            AsyncImage(image, null, Modifier.fillMaxSize().scale(1.08f), contentScale = ContentScale.Crop)
                        }
                        Text(name, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Ink, maxLines = 1)
                    }
                }
            }
        }
    }
}

/** The three skin types as tilted tiles. */
@Composable
private fun SkinTypesArt() {
    val types = listOf(
        Triple(R.drawable.banner_skin_dry, AppLanguage.text("جافة", "Dry"), -8f),
        Triple(R.drawable.banner_skin_oily, AppLanguage.text("دهنية", "Oily"), 0f),
        Triple(R.drawable.banner_skin_combo, AppLanguage.text("مختلطة", "Combination"), 8f)
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        types.forEach { (icon, name, tilt) ->
            Surface(
                Modifier.weight(1f).rotate(tilt),
                shape = RoundedCornerShape(18.dp),
                color = PrimaryLight,
                border = BorderStroke(1.dp, Accent.copy(alpha = 0.3f))
            ) {
                Column(Modifier.padding(vertical = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(painterResource(icon), null, Modifier.size(52.dp), colorFilter = ColorFilter.tint(PrimaryDark))
                    Spacer(Modifier.height(8.dp))
                    Text(name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Ink, maxLines = 1)
                }
            }
        }
    }
}
