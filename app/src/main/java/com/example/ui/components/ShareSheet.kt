package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppLanguage
import com.example.core.ShareLinks
import com.example.ui.findActivity
import com.example.ui.theme.Ink
import com.example.ui.theme.Primary
import com.example.ui.theme.TextSecondary

private class ShareOption(
    val label: String,
    val color: Color,
    val tag: String,
    val icon: @Composable () -> Unit,
    val onClick: () -> Unit
)

/**
 * "Share this page": the website's share options (WhatsApp, Messenger, Facebook, Telegram, X,
 * copy the link) plus the phone's own share sheet for everything else, such as Instagram.
 * [url] is the page's address on the website, so whoever opens it lands on the same page.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ShareSheet(title: String, url: String, onDismiss: () -> Unit, onCopied: () -> Unit) {
    val context = LocalContext.current.findActivity()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val text = ShareLinks.plainText(url, title)

    fun open(link: String) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link))) }
        onDismiss()
    }

    fun systemShare(pkg: String? = null) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val started = pkg != null && runCatching { context.startActivity(Intent(send).setPackage(pkg)) }.isSuccess
        if (!started) {
            runCatching {
                context.startActivity(Intent.createChooser(send, AppLanguage.text("مشاركة", "Share")))
            }
        }
        onDismiss()
    }

    fun brand(res: Int): @Composable () -> Unit = {
        Icon(painterResource(res), null, tint = Color.White, modifier = Modifier.size(24.dp))
    }

    fun vector(icon: ImageVector): @Composable () -> Unit = {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(24.dp))
    }

    val options = listOf(
        ShareOption(AppLanguage.text("واتساب", "WhatsApp"), Color(0xFF25D366), "share_whatsapp", brand(R.drawable.ic_brand_whatsapp)) {
            open(ShareLinks.href(ShareLinks.Network.WHATSAPP, url, title))
        },
        ShareOption(AppLanguage.text("ماسنجر", "Messenger"), Color(0xFF0084FF), "share_messenger", brand(R.drawable.ic_brand_messenger)) {
            systemShare("com.facebook.orca")
        },
        ShareOption(AppLanguage.text("فيسبوك", "Facebook"), Color(0xFF1877F2), "share_facebook", brand(R.drawable.ic_brand_facebook)) {
            open(ShareLinks.href(ShareLinks.Network.FACEBOOK, url, title))
        },
        ShareOption(AppLanguage.text("تيليجرام", "Telegram"), Color(0xFF27A7E7), "share_telegram", brand(R.drawable.ic_brand_telegram)) {
            open(ShareLinks.href(ShareLinks.Network.TELEGRAM, url, title))
        },
        ShareOption(AppLanguage.text("إكس", "X"), Color.Black, "share_x", brand(R.drawable.ic_brand_x)) {
            open(ShareLinks.href(ShareLinks.Network.X, url, title))
        },
        ShareOption(AppLanguage.text("نسخ الرابط", "Copy link"), Primary, "share_copy", vector(Icons.Default.Share)) {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText(title.ifBlank { "SAFSAFAH" }, url))
            onCopied()
            onDismiss()
        },
        ShareOption(AppLanguage.text("المزيد", "More"), TextSecondary, "share_more", vector(Icons.Default.MoreVert)) {
            systemShare()
        }
    )

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = Color.White) {
        Column(Modifier.navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
            Text(
                AppLanguage.text("مشاركة", "Share"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = Ink
            )
            if (title.isNotBlank()) {
                Text(
                    title,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            FlowRow(
                Modifier.padding(top = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                maxItemsInEachRow = 4
            ) {
                options.forEach { option ->
                    Column(
                        Modifier
                            .width(76.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .clickable(onClick = option.onClick)
                            .padding(vertical = 4.dp)
                            .testTag(option.tag),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            Modifier.size(52.dp).clip(CircleShape).background(option.color),
                            contentAlignment = Alignment.Center
                        ) { option.icon() }
                        Text(
                            option.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = Ink,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
            }
        }
    }
}
