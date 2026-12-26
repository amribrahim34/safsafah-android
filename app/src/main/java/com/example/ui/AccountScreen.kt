package com.example.ui

import com.posthog.android.replay.PostHogMaskModifier.postHogMask
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppLanguage
import com.example.core.Site
import com.example.core.formatPrice
import com.example.feature.cart.domain.model.PointsInfo
import com.example.ui.components.LanguageSwitch
import com.example.ui.components.TrustStrip
import com.example.ui.theme.*

@Composable
fun AccountScreen(
    isLoggedIn: Boolean,
    name: String,
    email: String,
    onNavigate: (Screen) -> Unit,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
    points: PointsInfo? = null,
    onLoadPoints: () -> Unit = {},
    onDeleteAccount: () -> Unit = {}
) {
    val uriHandler = LocalUriHandler.current
    LaunchedEffect(isLoggedIn) { if (isLoggedIn) onLoadPoints() }
    var confirmDelete by remember { mutableStateOf(false) }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(AppLanguage.text("حذف الحساب؟", "Delete your account?")) },
            text = {
                Text(AppLanguage.text(
                    "هيتمسح حسابك وبياناتك ونقاطك، ومش هتقدري ترجعيهم.",
                    "Your account, data and points will be deleted. This cannot be undone."
                ))
            },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDeleteAccount() }, modifier = Modifier.testTag("delete_account_confirm")) {
                    Text(AppLanguage.text("احذفي الحساب", "Delete account"), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(AppLanguage.text("إلغاء", "Cancel")) } }
        )
    }
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).testTag("account_screen")) {
        Surface(color = PrimaryLight, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp)) {
                if (isLoggedIn) {
                    Text(name.ifBlank { AppLanguage.text("حسابي", "My account") },
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Ink,
                        modifier = Modifier.postHogMask())
                    // Guest accounts carry a placeholder address nobody should see.
                    if (email.isNotBlank() && !email.endsWith("@guest.safsafah.com")) {
                        Text(email, color = TextSecondary, modifier = Modifier.postHogMask())
                    }
                    if (points != null) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            AppLanguage.text(
                                "نقاطك: ${points.balance} (قيمتها ${formatPrice(points.balanceValue)})",
                                "Your points: ${points.balance} (worth ${formatPrice(points.balanceValue)})"
                            ),
                            fontWeight = FontWeight.Bold, color = Primary,
                            modifier = Modifier.testTag("account_points")
                        )
                        if (points.pointValue > 0.0) {
                            Text(
                                AppLanguage.text(
                                    "بتكسبي نقاط على كل جنيه لما الطلب يوصلك، وتقدري تستخدميها في الدفع من ${points.minPointsToRedeem} نقطة.",
                                    "You earn points on every EGP when an order is delivered, and can use them at checkout from ${points.minPointsToRedeem} points."
                                ),
                                style = MaterialTheme.typography.bodySmall, color = TextSecondary
                            )
                        }
                    }
                } else {
                    Text(AppLanguage.text("أهلاً بك في صفصافة", "Welcome to Safsafah"),
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Ink)
                    Text(AppLanguage.text("سجّلي الدخول لمتابعة طلباتك ومفضلتك.", "Sign in to keep your orders and favorites."),
                        color = TextSecondary)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onSignIn, modifier = Modifier.testTag("account_sign_in")) {
                        Text(AppLanguage.text("تسجيل الدخول", "Sign in"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        if (isLoggedIn) Row(AppLanguage.text("طلباتي", "My orders"), rememberVectorPainter(Icons.Default.ShoppingCart)) { onNavigate(Screen.Orders) }
        Row(AppLanguage.text("بوكسات الهدايا", "Gift boxes"), painterResource(R.drawable.ic_gift)) { onNavigate(Screen.GiftBoxes) }
        Row(AppLanguage.text("المفضلة", "Favorites"), rememberVectorPainter(Icons.Outlined.FavoriteBorder)) { onNavigate(Screen.Favorites) }
        Row(AppLanguage.text("اختبار البشرة", "Skin quiz"), rememberVectorPainter(Icons.Default.Face)) { onNavigate(Screen.Quiz) }
        Row(AppLanguage.text("روتينات العناية", "Care routines"), rememberVectorPainter(Icons.Default.DateRange)) { onNavigate(Screen.Routines) }
        Row(AppLanguage.text("انضمي لبرنامج التعاون", "Join as a collaborator"), rememberVectorPainter(Icons.Default.Star)) {
            onNavigate(Screen.Collaborate)
        }

        // What the website keeps in its menu and footer.
        GroupLabel(AppLanguage.text("مساعدة ومعلومات", "Help & info"))
        Row(AppLanguage.text("سياسة الشحن", "Shipping policy"), painterResource(R.drawable.ic_truck)) {
            uriHandler.openUri(Site.url(Site.SHIPPING))
        }
        Row(AppLanguage.text("سياسة الإرجاع", "Refund policy"), painterResource(R.drawable.ic_return)) {
            uriHandler.openUri(Site.url(Site.REFUND))
        }
        Row(AppLanguage.text("كيف نختار مورّدينا", "How we choose our suppliers"), painterResource(R.drawable.ic_check_circle)) {
            uriHandler.openUri(Site.url(Site.SOURCING))
        }
        Row(AppLanguage.text("سياسة الخصوصية", "Privacy policy"), rememberVectorPainter(Icons.Default.Lock)) {
            uriHandler.openUri(Site.url(Site.PRIVACY))
        }
        Row(AppLanguage.text("المدونة", "Blog"), rememberVectorPainter(Icons.Default.List)) {
            uriHandler.openUri(Site.url(Site.BLOG))
        }
        Row(AppLanguage.text("من نحن", "About us"), rememberVectorPainter(Icons.Default.Info)) {
            uriHandler.openUri(Site.url(Site.ABOUT))
        }
        Row(AppLanguage.text("تواصلي معنا", "Contact us"), rememberVectorPainter(Icons.Default.Email)) {
            uriHandler.openUri(Site.url(Site.CONTACT))
        }
        androidx.compose.foundation.layout.Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 20.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(painterResource(R.drawable.ic_globe), null, tint = Primary)
            Spacer(Modifier.width(16.dp))
            Text(AppLanguage.text("اللغة", "Language"), fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            LanguageSwitch()
        }
        HorizontalDivider(color = Divider)
        if (isLoggedIn) {
            Row(AppLanguage.text("تسجيل الخروج", "Log out"), rememberVectorPainter(Icons.Default.ExitToApp), onSignOut)
            Row(AppLanguage.text("حذف الحساب", "Delete account"), rememberVectorPainter(Icons.Default.Delete)) { confirmDelete = true }
        }

        // The reassurance cards that used to sit at the top of the home page.
        GroupLabel(AppLanguage.text("لماذا صفصافة", "Why Safsafah"))
        TrustStrip(Modifier.padding(horizontal = 16.dp))
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun GroupLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.ExtraBold,
        color = Ink,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 8.dp)
    )
}

@Composable
private fun Row(label: String, icon: Painter, onClick: () -> Unit) {
    androidx.compose.foundation.layout.Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 56.dp).padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = Primary)
        Spacer(Modifier.width(16.dp))
        Text(label, fontWeight = FontWeight.Medium)
    }
    HorizontalDivider(color = Divider)
}
