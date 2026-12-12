package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

/** Cairo, the website's font (SIL Open Font License). One variable file covers every weight. */
@OptIn(ExperimentalTextApi::class)
val Cairo = FontFamily(
    listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold, FontWeight.ExtraBold)
        .map { Font(R.font.cairo, it, variationSettings = FontVariation.Settings(FontVariation.weight(it.weight))) }
)

// Letter spacing stays zero everywhere: any spacing breaks the joins between Arabic letters.
private fun TextStyle.brand() = copy(fontFamily = Cairo, letterSpacing = 0.sp)

private val Base = Typography()

val Typography = Typography(
    displayLarge = Base.displayLarge.brand(),
    displayMedium = Base.displayMedium.brand().copy(fontSize = 26.sp, lineHeight = 36.sp),
    displaySmall = Base.displaySmall.brand(),
    headlineLarge = Base.headlineLarge.brand(),
    headlineMedium = Base.headlineMedium.brand(),
    headlineSmall = Base.headlineSmall.brand(),
    titleLarge = Base.titleLarge.brand().copy(fontSize = 20.sp),
    titleMedium = Base.titleMedium.brand(),
    titleSmall = Base.titleSmall.brand(),
    bodyLarge = Base.bodyLarge.brand(),
    bodyMedium = Base.bodyMedium.brand(),
    bodySmall = Base.bodySmall.brand(),
    labelLarge = Base.labelLarge.brand(),
    labelMedium = Base.labelMedium.brand(),
    labelSmall = Base.labelSmall.brand()
)
