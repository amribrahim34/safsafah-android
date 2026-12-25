package com.example.ui.components

import com.example.core.AnalyticsTracker
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppLanguage
import com.example.core.ChatLinks
import com.example.ui.findActivity
import com.example.ui.theme.Divider
import com.example.ui.theme.Ink
import com.example.ui.theme.SectionBg
import com.example.ui.theme.TextSecondary

private val WhatsAppGreen = Color(0xFF25D366)
private val MessengerBlue = Color(0xFF0084FF)

/** True when the store has a WhatsApp number or a Facebook page to talk to. */
fun chatAvailable(whatsApp: String?, facebook: String?): Boolean =
    ChatLinks.whatsappNumber(whatsApp).length >= 8 || ChatLinks.messengerUrl(facebook) != null

/** The round WhatsApp button that floats over the screens. */
@Composable
fun ChatLauncher(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.size(52.dp).testTag("chat_launcher"),
        shape = CircleShape,
        color = WhatsAppGreen,
        shadowElevation = 6.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painterResource(R.drawable.ic_brand_whatsapp),
                contentDescription = AppLanguage.text("تحدثي معنا", "Chat with us"),
                tint = Color.White,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

/**
 * The chat window, like the website's chat widget. What is typed here goes to the store's WhatsApp
 * together with the link of the page the shopper is on ([pageUrl]), so the team knows which
 * product or page the question is about. Nothing goes through our servers: both buttons just open
 * wa.me / m.me.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChatSheet(
    whatsApp: String?,
    facebook: String?,
    pageUrl: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current.findActivity()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var message by remember { mutableStateOf("") }

    val defaultMessage = AppLanguage.text("مرحباً صفصافة، عندي استفسار.", "Hello Safsafah, I have a question.")
    val pageLabel = AppLanguage.text("رابط الصفحة:", "Page link:")
    val hasWhatsApp = ChatLinks.whatsappNumber(whatsApp).length >= 8
    val messengerUrl = ChatLinks.messengerUrl(facebook)

    fun open(link: String) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link))) }
        onDismiss()
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = Color.White) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 16.dp).testTag("chat_sheet")) {
            Row(
                Modifier.fillMaxWidth().background(WhatsAppGreen).padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(painterResource(R.drawable.ic_brand_whatsapp), null, tint = Color.White, modifier = Modifier.size(26.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        AppLanguage.text("صفصافة", "Safsafah"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        AppLanguage.text("فريق خدمة العملاء", "Customer care team"),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }

            Column(
                Modifier.background(SectionBg).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    AppLanguage.text(
                        "أهلاً بكِ في صفصافة 👋 اكتبي سؤالك وهنكمل معاكِ على واتساب.",
                        "Welcome to Safsafah 👋 Write your question and we will continue on WhatsApp."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Ink,
                    modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(Color.White).padding(12.dp)
                )

                if (hasWhatsApp) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            AppLanguage.text("عايزة أعرف سعر منتج", "I want a product's price"),
                            AppLanguage.text("عايزة أتابع طلبي", "I want to track my order"),
                            AppLanguage.text("محتاجة ترشيح لبشرتي", "Recommend something for my skin")
                        ).forEach { reply ->
                            Text(
                                reply,
                                style = MaterialTheme.typography.labelMedium,
                                color = Ink,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .clickable { message = reply }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it.take(500) },
                        placeholder = { Text(AppLanguage.text("اكتبي رسالتك هنا...", "Type your message here...")) },
                        minLines = 3,
                        maxLines = 5,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp).testTag("chat_message")
                    )
                    Text(
                        AppLanguage.text(
                            "هنبعت معاكِ رابط الصفحة اللي أنتِ عليها.",
                            "We will send the link of the page you are on."
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )

                    Button(
                        onClick = {
                            ChatLinks.whatsappUrl(whatsApp, message.ifBlank { defaultMessage }, pageUrl, pageLabel)?.let {
                                AnalyticsTracker.whatsappClick(Uri.parse(pageUrl).path.orEmpty().ifEmpty { "/" })
                                open(it)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("chat_send_whatsapp")
                    ) {
                        Icon(painterResource(R.drawable.ic_brand_whatsapp), null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            AppLanguage.text("ابدئي المحادثة على واتساب", "Start the chat on WhatsApp"),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (hasWhatsApp && messengerUrl != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        HorizontalDivider(Modifier.weight(1f), color = Divider)
                        Text(
                            AppLanguage.text("أو", "or"),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                        HorizontalDivider(Modifier.weight(1f), color = Divider)
                    }
                }

                if (messengerUrl != null) {
                    OutlinedButton(
                        onClick = { open(messengerUrl) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("chat_messenger")
                    ) {
                        Icon(painterResource(R.drawable.ic_brand_messenger), null, tint = MessengerBlue, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            AppLanguage.text("كلمينا على ماسنجر", "Message us on Messenger"),
                            fontWeight = FontWeight.Bold,
                            color = Ink
                        )
                    }
                }
            }
        }
    }
}
