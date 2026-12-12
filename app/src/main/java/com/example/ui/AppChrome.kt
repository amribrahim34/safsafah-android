package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppLanguage
import com.example.core.Site
import com.example.ui.components.LanguageSwitch
import com.example.ui.theme.*

/** The website's mobile header: announcement bar, then menu, centred logo and cart. */
@Composable
fun SafsafahTopBar(cartCount: Int, onMenu: () -> Unit, onHome: () -> Unit, onSearch: () -> Unit, onCart: () -> Unit) {
    Surface(color = Color.White, shadowElevation = 2.dp) {
        Column(Modifier.statusBarsPadding()) {
            Box(Modifier.fillMaxWidth().background(Primary).padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                // Scrolls only when the text is wider than the screen.
                Text(
                    AppLanguage.text("خصم 10% على أول طلب — استخدم الكود GLOW10", "10% off your first order — use code: GLOW10"),
                    modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1
                )
            }
            // As on the site, the menu stays physically left and the cart right in both languages.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp)) {
                    IconButton(onClick = onMenu, modifier = Modifier.align(Alignment.CenterStart).testTag("menu_btn")) {
                        Icon(Icons.Default.Menu, AppLanguage.text("القائمة", "Menu"))
                    }
                    IconButton(onClick = onHome, modifier = Modifier.align(Alignment.Center).width(120.dp)) {
                        Image(
                            painterResource(R.drawable.logo_brand),
                            contentDescription = "SAFSAFAH",
                            modifier = Modifier.width(120.dp)
                        )
                    }
                    Row(Modifier.align(Alignment.CenterEnd)) {
                        IconButton(onClick = onSearch, modifier = Modifier.testTag("header_search_btn")) {
                            Icon(Icons.Default.Search, AppLanguage.text("بحث", "Search"))
                        }
                        IconButton(onClick = onCart, modifier = Modifier.testTag("cart_badge_container")) {
                            BadgedBox(badge = {
                                if (cartCount > 0) Badge(containerColor = Primary) { Text("$cartCount") }
                            }) {
                                Icon(Icons.Default.ShoppingCart, AppLanguage.text("السلة", "Cart"))
                            }
                        }
                    }
                }
            }
        }
    }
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
        tab(Screen.Cart, AppLanguage.text("السلة", "Cart"), "nav_cart_tab") {
            BadgedBox(badge = { if (cartCount > 0) Badge(containerColor = Primary) { Text("$cartCount") } }) {
                Icon(Icons.Default.ShoppingCart, null)
            }
        }
        tab(Screen.Account, AppLanguage.text("حسابي", "Account"), "nav_profile_tab") { Icon(Icons.Default.Person, null) }
    }
}

@Composable
private fun MenuRow(label: String, icon: ImageVector, tag: String, selected: Boolean = false, onClick: () -> Unit) {
    NavigationDrawerItem(
        label = { Text(label, fontWeight = FontWeight.SemiBold) },
        icon = { Icon(icon, null) },
        selected = selected,
        onClick = onClick,
        modifier = Modifier.padding(horizontal = 12.dp).testTag(tag),
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = PrimaryLight,
            selectedIconColor = Primary,
            selectedTextColor = Primary
        )
    )
}

/** The website's mobile menu. Pages the app doesn't have yet open on the website. */
@Composable
fun MenuContent(
    current: Screen,
    isLoggedIn: Boolean,
    onNavigate: (Screen) -> Unit,
    onSignOut: () -> Unit,
    onClose: () -> Unit
) {
    val uriHandler = LocalUriHandler.current
    fun open(page: String) {
        onClose()
        uriHandler.openUri(Site.url(page))
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).testTag("menu_drawer")) {
        Row(Modifier.padding(start = 24.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.logo_brand), "SAFSAFAH", Modifier.width(140.dp))
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onClose) { Icon(Icons.Default.Close, AppLanguage.text("إغلاق", "Close")) }
        }
        HorizontalDivider(color = Divider)
        Spacer(Modifier.height(8.dp))
        MenuRow(AppLanguage.text("الرئيسية", "Home"), Icons.Default.Home, "menu_home", current == Screen.Home) { onNavigate(Screen.Home) }
        MenuRow(AppLanguage.text("المتجر", "Shop"), ImageVector.vectorResource(R.drawable.ic_grid), "menu_shop", current == Screen.Products) { onNavigate(Screen.Products) }
        MenuRow(AppLanguage.text("اختبار البشرة", "Skin Quiz"), Icons.Default.Face, "menu_quiz", current == Screen.Quiz) { onNavigate(Screen.Quiz) }
        MenuRow(AppLanguage.text("المفضلة", "Favorites"), Icons.Outlined.FavoriteBorder, "favorites_btn", current == Screen.Favorites) { onNavigate(Screen.Favorites) }
        MenuRow(AppLanguage.text("برنامج التعاون", "Collaborate with us"), Icons.Default.Star, "menu_collaborate", current == Screen.Collaborate) { onNavigate(Screen.Collaborate) }
        MenuRow(AppLanguage.text("المدونة", "Blog"), Icons.Default.List, "menu_blog") { open(Site.BLOG) }
        MenuRow(AppLanguage.text("من نحن", "About"), Icons.Default.Info, "menu_about") { open(Site.ABOUT) }
        MenuRow(AppLanguage.text("تواصل معنا", "Contact"), Icons.Default.Email, "menu_contact") { open(Site.CONTACT) }
        HorizontalDivider(Modifier.padding(vertical = 8.dp), color = Divider)
        if (isLoggedIn) {
            MenuRow(AppLanguage.text("حسابي", "My account"), Icons.Default.Person, "menu_account", current == Screen.Account) { onNavigate(Screen.Account) }
            MenuRow(AppLanguage.text("تسجيل الخروج", "Log out"), Icons.Default.ExitToApp, "menu_logout") { onSignOut() }
        } else {
            MenuRow(AppLanguage.text("تسجيل الدخول", "Sign in"), Icons.Default.Person, "login_mode_btn") { onNavigate(Screen.Auth) }
        }
        LanguageSwitch(Modifier.fillMaxWidth().padding(16.dp))
    }
}
