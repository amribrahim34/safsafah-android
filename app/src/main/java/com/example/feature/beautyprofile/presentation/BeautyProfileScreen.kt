package com.example.feature.beautyprofile.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.Accent
import com.example.ui.theme.Primary
import com.example.ui.theme.PrimaryLight

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BeautyProfileScreen(
    viewModel: BeautyProfileViewModel,
    isArabic: Boolean,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val profile = uiState.profile

    // Skin Types list (Ar, En)
    val skinTypes = listOf(
        Pair("دهنية", "Oily"),
        Pair("جافة", "Dry"),
        Pair("مختلطة", "Combination"),
        Pair("حساسة", "Sensitive"),
        Pair("عادية", "Normal")
    )

    // Skin Concerns list
    val concerns = listOf(
        Pair("حب الشباب", "Acne"),
        Pair("الاحمرار", "Redness"),
        Pair("التجاعيد والخطوط", "Aging"),
        Pair("التصبغات وبقع الشمس", "Pigmentation"),
        Pair("الجفاف والتقشر", "Dryness")
    )

    // Ingredients list
    val ingredients = listOf(
        "Centella Asiatica",
        "Hyaluronic Acid",
        "Retinol",
        "Niacinamide",
        "Salicylic Acid",
        "Snail Mucin"
    )

    val snackbarHostState = remember { SnackbarHostState() }
    val profileSavedMsg = stringResource(R.string.profile_saved)

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) {
            snackbarHostState.showSnackbar(profileSavedMsg)
            viewModel.resetSaved()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier.testTag("beauty_profile_screen")
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                // Header Banner Info
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = PrimaryLight),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = Primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = if (isArabic) {
                                "املئي ملف بشرتك الشخصي لتفعيل خاصية مطابقة البشرة (Skin Match) والعثور على روتين كوري مخصص لك!"
                            } else {
                                "Complete your skin profile to activate 'Skin Match' and find your perfect customized Korean skincare routine!"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = Primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Section 1: Skin Type Selection
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.skin_type),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Primary
                    )
                    Text(
                        text = if (isArabic) "اختر نوع بشرتك الأساسي:" else "Select your primary skin type:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        skinTypes.forEach { (ar, en) ->
                            val text = if (isArabic) ar else en
                            val isSelected = profile.skinType.equals(en, ignoreCase = true)
                            
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.updateSkinType(en) },
                                label = { Text(text, fontWeight = FontWeight.SemiBold) },
                                leadingIcon = if (isSelected) {
                                    { Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Primary,
                                    selectedLabelColor = Color.White,
                                    selectedLeadingIconColor = Color.White,
                                    containerColor = MaterialTheme.colorScheme.surface
                                ),
                                modifier = Modifier.testTag("skin_type_chip_$en")
                            )
                        }
                    }
                }
            }

            // Section 2: Skin Concerns Selection
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.skin_concern),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Primary
                    )
                    Text(
                        text = if (isArabic) "حددي المشاكل التي ترغبين في علاجها:" else "Identify the concerns you want to target:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                    )

                    concerns.forEach { (ar, en) ->
                        val text = if (isArabic) ar else en
                        val isChecked = profile.concerns.contains(en)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isChecked) PrimaryLight.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface)
                                .border(
                                    width = 1.dp,
                                    color = if (isChecked) Primary else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable { viewModel.toggleConcern(en) }
                                .padding(12.dp)
                                .testTag("concern_item_$en"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = text,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isChecked) FontWeight.Bold else FontWeight.Normal,
                                color = if (isChecked) Primary else MaterialTheme.colorScheme.onBackground
                            )
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { viewModel.toggleConcern(en) },
                                colors = CheckboxDefaults.colors(checkedColor = Primary)
                            )
                        }
                    }
                }
            }

            // Section 3: Favorite Ingredients
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isArabic) "مكوناتك المفضلة" else "Favorite Ingredients",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Primary
                    )
                    Text(
                        text = if (isArabic) "المكونات المفضلة التي تحبها بشرتك:" else "Favorite active ingredients your skin loves:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ingredients.forEach { name ->
                            val isSelected = profile.favoriteIngredients.contains(name)
                            
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.toggleIngredient(name) },
                                label = { Text(name) },
                                leadingIcon = if (isSelected) {
                                    { Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Accent,
                                    selectedLabelColor = Color.White,
                                    selectedLeadingIconColor = Color.White,
                                    containerColor = MaterialTheme.colorScheme.surface
                                ),
                                modifier = Modifier.testTag("ingredient_chip_$name")
                            )
                        }
                    }
                }
            }

            // Save Button
            item {
                Button(
                    onClick = { viewModel.saveProfile() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_profile_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = Primary),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.save),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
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
