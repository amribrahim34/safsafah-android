package com.example.feature.onboarding

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AnalyticsTracker
import com.example.core.AppLanguage
import com.example.ui.Localized
import com.example.ui.components.LanguageSwitch
import com.example.ui.theme.*
import kotlinx.coroutines.launch

private const val PAGES = 3

/** Each page has its own colour, all from the shop's palette. */
private val Tints = listOf(Primary, Terracotta, StarColor)

/** Three short pages shown once after installing, ending at the skin quiz. */
@Composable
fun OnboardingScreen(onStartQuiz: () -> Unit, onBrowse: () -> Unit, modifier: Modifier = Modifier) {
    val pager = rememberPagerState { PAGES }
    val scope = rememberCoroutineScope()
    val page = pager.currentPage
    val last = page == PAGES - 1
    val tint by animateColorAsState(Tints[page], label = "tint")

    LaunchedEffect(Unit) { AnalyticsTracker.screen("Onboarding") }

    fun goTo(target: Int) {
        scope.launch { pager.animateScrollToPage(target) }
    }

    Localized {
        BackHandler(enabled = page > 0) { goTo(page - 1) }
        Surface(modifier.fillMaxSize().testTag("onboarding_screen"), color = Color.White) {
            Column(Modifier.safeDrawingPadding().padding(horizontal = 24.dp)) {
                Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onBrowse, modifier = Modifier.testTag("onboarding_skip")) {
                        Text(AppLanguage.text("تخطي", "Skip"), color = TextSecondary)
                    }
                }

                HorizontalPager(pager, Modifier.weight(1f)) { index -> Page(index) }

                Row(
                    Modifier.align(Alignment.CenterHorizontally).padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    repeat(PAGES) { index ->
                        val width by animateDpAsState(if (index == page) 24.dp else 8.dp, label = "dot")
                        Box(
                            Modifier.size(width, 8.dp).clip(CircleShape)
                                .background(if (index == page) tint else Divider)
                        )
                    }
                }

                Button(
                    // Ignored mid-swipe: a quick second tap would otherwise jump past the last page.
                    onClick = {
                        if (!pager.isScrollInProgress) {
                            if (last) onStartQuiz() else goTo(page + 1)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                        .testTag(if (last) "onboarding_quiz" else "onboarding_next"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Primary, contentColor = Color.White)
                ) {
                    Text(
                        if (last) AppLanguage.text("اعرفي المناسب لبشرتك", "Find what suits me")
                        else AppLanguage.text("التالي", "Next"),
                        fontWeight = FontWeight.Bold
                    )
                }
                // The space is kept on every page so the main button never jumps.
                Box(Modifier.fillMaxWidth().heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
                    if (last) {
                        TextButton(onClick = onBrowse, modifier = Modifier.testTag("onboarding_browse")) {
                            Text(AppLanguage.text("تصفحي المتجر", "Browse the store"), color = Primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Page(index: Int) {
    BoxWithConstraints(Modifier.fillMaxSize().testTag("onboarding_page_$index")) {
        // Short screens get a smaller picture so the words still show.
        val picture = minOf(maxHeight * 0.5f, 240.dp)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (index == 0) {
                LanguageSwitch()
                Spacer(Modifier.height(16.dp))
            }
            Picture(index, picture)
            Spacer(Modifier.height(28.dp))
            when (index) {
                0 -> {
                    Title(AppLanguage.text("كل العناية في مكان واحد", "All your care in one place"))
                    Body(AppLanguage.text("منتجات للبشرة والشعر والجمال", "Skincare, haircare and beauty products"))
                }
                1 -> {
                    Title(AppLanguage.text("مش عارفة إيه يناسب بشرتك؟", "Not sure what suits your skin?"))
                    Body(
                        AppLanguage.text(
                            "3 أسئلة في حوالي 30 ثانية، وكمان روتينات عناية جاهزة",
                            "3 questions, about 30 seconds, plus ready-made routines"
                        )
                    )
                }
                else -> {
                    Title(AppLanguage.text("اتسوّقي وانتِ مطمّنة", "Shop with peace of mind"))
                    Spacer(Modifier.height(14.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Point(R.drawable.ic_cash, Primary, AppLanguage.text("الدفع عند الاستلام", "Cash on delivery"))
                        Point(R.drawable.ic_return, Terracotta, AppLanguage.text("إرجاع خلال 14 يومًا", "14-day returns"))
                        Point(
                            R.drawable.ic_check_circle, StarColor,
                            AppLanguage.text("بنشتري من تجار موثوقين", "We buy from trusted merchants")
                        )
                    }
                }
            }
        }
    }
}

/** A pale circle in the page's colour, its subject in the middle and small shapes around it. */
@Composable
private fun Picture(index: Int, size: Dp) {
    val tint = Tints[index]
    Box(Modifier.size(size)) {
        Box(Modifier.fillMaxSize().padding(size * 0.06f).clip(CircleShape).background(tint.copy(alpha = 0.14f)))
        Box(Modifier.align(Alignment.Center)) {
            when (index) {
                0 -> Image(painterResource(R.drawable.logo_brand), null, Modifier.width(size * 0.62f))
                1 -> Icon(Icons.Default.Face, null, Modifier.size(size * 0.46f), tint = tint)
                else -> Icon(painterResource(R.drawable.ic_truck), null, Modifier.size(size * 0.46f), tint = Ink)
            }
        }
        Bubble(Icons.Default.Favorite, HeartColor, size * 0.2f, Modifier.align(Alignment.TopEnd))
        Bubble(Icons.Default.Star, StarColor, size * 0.16f, Modifier.align(Alignment.BottomStart))
        Box(
            Modifier.align(Alignment.TopStart).padding(size * 0.1f).size(size * 0.07f)
                .clip(CircleShape).background(Accent)
        )
        Box(
            Modifier.align(Alignment.BottomEnd).padding(size * 0.08f).size(size * 0.1f)
                .clip(CircleShape).background(Terracotta.copy(alpha = 0.7f))
        )
    }
}

@Composable
private fun Bubble(icon: ImageVector, color: Color, size: Dp, modifier: Modifier) {
    Box(modifier.size(size).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
        Icon(icon, null, Modifier.size(size * 0.55f), tint = Color.White)
    }
}

@Composable
private fun Title(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.ExtraBold,
        color = Ink,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun Body(text: String) {
    Spacer(Modifier.height(10.dp))
    Text(text, style = MaterialTheme.typography.bodyLarge, color = TextSecondary, textAlign = TextAlign.Center)
}

@Composable
private fun Point(@DrawableRes icon: Int, color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(36.dp).clip(CircleShape).background(color.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(icon), null, Modifier.size(20.dp), tint = color)
        }
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
    }
}
