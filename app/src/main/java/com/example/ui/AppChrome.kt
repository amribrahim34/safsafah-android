package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppLanguage
import com.example.ui.theme.*

/**
 * The app's header: logo, a search field that opens the catalog's search, and the favorites.
 * Everything the website keeps in its menu lives on the Account tab, so there is no hamburger.
 * It slides away as the page scrolls up and returns on the way back down.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SafsafahTopBar(
    onHome: () -> Unit,
    onSearch: () -> Unit,
    onFavorites: () -> Unit,
    favoriteCount: Int,
    scrollBehavior: TopAppBarScrollBehavior
) {
    TopAppBar(
        navigationIcon = {
            Image(
                painterResource(R.drawable.logo_brand),
                contentDescription = "SAFSAFAH",
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .width(88.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onHome)
            )
        },
        title = {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(SectionBg)
                    .border(1.dp, Divider, RoundedCornerShape(20.dp))
                    .clickable(onClick = onSearch)
                    .padding(horizontal = 12.dp)
                    .testTag("header_search_btn"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Search, null, tint = Primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    AppLanguage.text("ابحثي عن منتج أو ماركة", "Search products or brands"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        actions = {
            IconButton(onClick = onFavorites, modifier = Modifier.testTag("favorites_btn")) {
                BadgedBox(badge = { if (favoriteCount > 0) Badge(containerColor = HeartColor) { Text("$favoriteCount") } }) {
                    Icon(Icons.Outlined.FavoriteBorder, AppLanguage.text("المفضلة", "Favorites"))
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.White,
            scrolledContainerColor = Color.White,
            actionIconContentColor = Ink
        ),
        scrollBehavior = scrollBehavior
    )
}

/** The plain title bar of the screens that are not the home page or the catalog. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SafsafahTitleBar(title: String, onBack: (() -> Unit)? = null) {
    TopAppBar(
        title = { Text(title, fontWeight = FontWeight.ExtraBold, color = Ink) },
        navigationIcon = {
            if (onBack != null) IconButton(onClick = onBack, modifier = Modifier.testTag("title_back")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, AppLanguage.text("رجوع", "Back"), tint = Ink)
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
    )
}

@Composable
fun SafsafahBottomBar(current: Screen, cartCount: Int, onSelect: (Screen) -> Unit) {
    NavigationBar(containerColor = Color.White, tonalElevation = 0.dp) {
        @Composable
        fun RowScope.tab(screen: Screen, label: String, tag: String, icon: @Composable () -> Unit) {
            NavigationBarItem(
                selected = current == screen,
                onClick = { onSelect(screen) },
                icon = icon,
                label = { Text(label, fontWeight = if (current == screen) FontWeight.Bold else FontWeight.Medium) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Primary,
                    selectedTextColor = Primary,
                    indicatorColor = PrimaryLight,
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextSecondary
                ),
                modifier = Modifier.testTag(tag)
            )
        }
        tab(Screen.Home, AppLanguage.text("الرئيسية", "Home"), "nav_home_tab") { Icon(Icons.Default.Home, null) }
        tab(Screen.Products, AppLanguage.text("المنتجات", "Catalog"), "nav_products_tab") { Icon(painterResource(R.drawable.ic_grid), null) }
        tab(Screen.Routines, AppLanguage.text("الروتين", "Routines"), "nav_routines_tab") { Icon(Icons.Default.DateRange, null) }
        tab(Screen.Cart, AppLanguage.text("السلة", "Cart"), "nav_cart_tab") {
            BadgedBox(badge = { if (cartCount > 0) Badge(containerColor = Primary) { Text("$cartCount") } }) {
                Icon(Icons.Default.ShoppingCart, null)
            }
        }
        tab(Screen.Account, AppLanguage.text("حسابي", "Account"), "nav_profile_tab") { Icon(Icons.Default.Person, null) }
    }
}
