package com.example.ui.components

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import com.example.core.AppLanguage
import com.example.ui.theme.Primary

/** Both languages side by side, so the current one is visible and either is one tap away. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageSwitch(modifier: Modifier = Modifier) {
    SingleChoiceSegmentedButtonRow(modifier.testTag("language_switch")) {
        listOf(true to "العربية", false to "English").forEachIndexed { index, (arabic, label) ->
            SegmentedButton(
                selected = AppLanguage.isArabic == arabic,
                onClick = { AppLanguage.isArabic = arabic },
                shape = SegmentedButtonDefaults.itemShape(index, 2),
                colors = SegmentedButtonDefaults.colors(activeContainerColor = Primary, activeContentColor = Color.White),
                modifier = Modifier.testTag(if (arabic) "language_ar" else "language_en")
            ) { Text(label, fontWeight = FontWeight.Bold) }
        }
    }
}
