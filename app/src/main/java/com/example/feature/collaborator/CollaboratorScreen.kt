package com.example.feature.collaborator

import com.posthog.android.replay.PostHogMaskModifier.postHogMask
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.AppLanguage
import com.example.core.Site
import com.example.core.formatPrice
import com.example.ui.theme.*
import kotlinx.coroutines.launch

/**
 * The website's collaboration page: what the programme is, then either the application form
 * or, for someone already in, where they stand. The copy is the website's own.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CollaboratorScreen(
    viewModel: CollaboratorViewModel,
    isLoggedIn: Boolean,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    LaunchedEffect(isLoggedIn) { if (isLoggedIn) viewModel.load() else viewModel.reset() }
    val scope = rememberCoroutineScope()
    val form = remember { BringIntoViewRequester() }

    Column(modifier.fillMaxSize().background(Color.White).verticalScroll(rememberScrollState()).testTag("collaborator_screen")) {
        Hero(
            // The website's hero button: straight to signing in, or down to the form.
            onApply = when {
                !isLoggedIn -> onSignIn
                state.canApply -> ({ scope.launch { form.bringIntoView() }; Unit })
                else -> null
            }
        )
        // Someone already in cares about their own figures more than the pitch.
        val member = isLoggedIn && state.loaded && !state.canApply
        if (member) Membership(state)
        if (!member) {
            Steps()
            Benefits()
        }
        Column(Modifier.padding(16.dp).bringIntoViewRequester(form)) {
            when {
                !isLoggedIn -> {
                    Text(
                        AppLanguage.text(
                            "ملفك كمتعاونة مرتبط بحسابك على صفصافة. سجّلي الدخول للتقديم.",
                            "Your collaborator profile is attached to your Safsafah account. Sign in to apply."
                        ),
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton(AppLanguage.text("سجّلي الدخول وقدّمي طلبك", "Sign in to apply"), "collab_sign_in", onClick = onSignIn)
                }
                state.isLoading && !state.loaded ->
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                state.loadError != null -> {
                    Text(state.loadError!!, color = MaterialTheme.colorScheme.error)
                    PrimaryButton(AppLanguage.text("إعادة المحاولة", "Try again"), "collab_retry", onClick = viewModel::load)
                }
                state.canApply -> ApplicationForm(state, viewModel)
            }
        }
        Promise()
        Questions()
    }
}

@Composable
private fun Hero(onApply: (() -> Unit)?) {
    Column(Modifier.fillMaxWidth().background(Ink).padding(16.dp)) {
        Text(
            AppLanguage.text("شاركي ما تحبينه، واربحي من كل طلب.", "Share what you love. Earn on every order."),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White
        )
        Spacer(Modifier.height(8.dp))
        Text(
            AppLanguage.text(
                "انضمي إلى برنامج التعاون مع صفصافة. تحصلين على كود خصم باسمك تشاركينه مع متابعيك. يوفّرون في طلباتهم، وأنتِ تربحين عمولة على كل طلب يتم بكودك.",
                "Join the Safsafah collaboration program. You get a personal promo code to share with your followers. They save on their order, and you earn a commission on every order placed with your code."
            ),
            color = Color.White.copy(alpha = 0.85f)
        )
        if (onApply != null) {
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onApply,
                modifier = Modifier.height(48.dp).testTag("collab_hero_apply"),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Ink)
            ) { Text(AppLanguage.text("قدّمي طلب الانضمام", "Apply to join"), fontWeight = FontWeight.Bold) }
        }
        Spacer(Modifier.height(16.dp))
        Image(
            painterResource(R.drawable.banner_collaborate),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 10f).clip(RoundedCornerShape(20.dp))
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = Ink)
    Spacer(Modifier.height(12.dp))
}

@Composable
private fun Titled(title: String, body: String, marker: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(marker, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = Primary)
        Column {
            Text(title, fontWeight = FontWeight.Bold)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
    }
}

@Composable
private fun Steps() {
    val steps = listOf(
        AppLanguage.text("قدّمي طلبك", "Apply") to AppLanguage.text(
            "سجّلي الدخول واملئي طلباً قصيراً: أين يتابعك جمهورك وما الكود الذي تفضّلينه.",
            "Log in and fill in a short application: where your audience follows you and the code you would like."
        ),
        AppLanguage.text("احصلي على كودك", "Get your code") to AppLanguage.text(
            "بعد الموافقة ننشئ لك كود الخصم الخاص بك ونتفق معك على نسبة العمولة.",
            "Once we approve you, we create your personal promo code and agree your commission rate with you."
        ),
        AppLanguage.text("شاركيه", "Share it") to AppLanguage.text(
            "كل من يكتبه عند إتمام الطلب يحصل على الخصم، ويُسجَّل الطلب باسمك.",
            "Anyone who enters it at checkout gets the discount, and the order is linked to you."
        ),
        AppLanguage.text("اربحي واستلمي أرباحك", "Earn and get paid") to AppLanguage.text(
            "عند تسليم الطلب تُضاف عمولتك إلى رصيدك. الطلبات الملغاة والمستردة لا تحقق شيئاً.",
            "When an order is delivered, your commission is added to your balance. Canceled and refunded orders earn nothing."
        )
    )
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionTitle(AppLanguage.text("طريقة العمل", "How it works"))
        steps.forEachIndexed { index, (title, body) -> Titled(title, body, "${index + 1}") }
    }
}

@Composable
private fun Benefits() {
    val items = listOf(
        AppLanguage.text("كود يحمل اسمك", "A code with your name on it") to AppLanguage.text(
            "يحصل متابعوك على خصم حقيقي، فيسهل عليهم أن يستجيبوا لترشيحك.",
            "Your followers get a real discount, so recommending Safsafah is easy to say yes to."
        ),
        AppLanguage.text("عمولة على كل طلب مكتمل", "Commission on every completed order") to AppLanguage.text(
            "تربحين نسبة من قيمة الطلب بعد الخصم، دون احتساب الشحن.",
            "You earn a percentage of the order value after the discount, with shipping excluded."
        ),
        AppLanguage.text("متابعة كل شيء", "See everything") to AppLanguage.text(
            "ترين كودك وأرباحك والطلبات التي تمت به.",
            "Your code, your earnings and the orders made with it."
        )
    )
    Column(Modifier.fillMaxWidth().background(PrimaryLight).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionTitle(AppLanguage.text("ماذا تحصلين عليه", "What you get"))
        items.forEach { (title, body) -> Titled(title, body, "•") }
    }
}

@Composable
private fun Promise() {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        shape = RoundedCornerShape(20.dp),
        color = PrimaryLight,
        border = BorderStroke(1.dp, Primary.copy(alpha = 0.25f))
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(AppLanguage.text("ما نطلبه منك", "What we ask in return"), fontWeight = FontWeight.Bold, color = Ink)
            Spacer(Modifier.height(4.dp))
            Text(
                AppLanguage.text(
                    "رشّحي المنتجات بصدق وقولي لجمهورك ما ترينه حقاً. نرجو ألا تَعِدي بنتائج طبية، وألا تقدّمي منتجاً تجميلياً على أنه علاج.",
                    "Recommend products honestly and tell your audience what you really think. Please do not promise medical results or present a cosmetic product as a treatment."
                ),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun Questions() {
    val questions = listOf(
        AppLanguage.text("هل الانضمام مجاني؟", "Does it cost anything to join?") to AppLanguage.text(
            "نعم. الانضمام مجاني، ولا يوجد حد أدنى من الطلبات.",
            "No. Joining is free, and there is no minimum number of orders."
        ),
        AppLanguage.text("متى يُحتسب الطلب؟", "When does an order count?") to AppLanguage.text(
            "بعد تسليمه. الطلبات الملغاة أو المستردة أو الفاشلة لا تحقق عمولة.",
            "Once it has been delivered. Canceled, refunded or failed orders earn no commission."
        ),
        AppLanguage.text("كيف أستلم أرباحي؟", "How do I get paid?") to AppLanguage.text(
            "نحوّل أرباحك إلى الحساب الذي زوّدتنا به، مثل محفظة إلكترونية أو حساب بنكي.",
            "We transfer your earnings to the account you gave us, such as a mobile wallet or a bank account."
        )
    )
    Column(Modifier.padding(16.dp)) {
        SectionTitle(AppLanguage.text("أسئلة قد تخطر لك", "Questions you may have"))
        questions.forEach { (question, answer) ->
            var open by rememberSaveable(question) { mutableStateOf(false) }
            Row(
                Modifier.fillMaxWidth().clickable { open = !open }.heightIn(min = 52.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(question, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Icon(if (open) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown, null, tint = Primary)
            }
            if (open) Text(answer, color = TextSecondary, modifier = Modifier.padding(bottom = 12.dp))
            HorizontalDivider(color = Divider)
        }
    }
}

@Composable
private fun PrimaryButton(text: String, tag: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag(tag),
        colors = ButtonDefaults.buttonColors(containerColor = Ink)
    ) { Text(text, fontWeight = FontWeight.Bold) }
}

@Composable
private fun ApplicationForm(state: CollaboratorUiState, viewModel: CollaboratorViewModel) {
    @Composable
    fun field(field: ApplicationField, label: String, keyboard: KeyboardType = KeyboardType.Text, latin: Boolean = true) {
        val error = state.errors[field]
        OutlinedTextField(
            value = state.values[field].orEmpty(),
            onValueChange = { viewModel.setValue(field, it) },
            label = { Text(label) },
            singleLine = true,
            isError = error != null,
            supportingText = error?.let { { Text(it) } },
            keyboardOptions = KeyboardOptions(keyboardType = keyboard),
            // Links and codes read left to right even in Arabic.
            textStyle = LocalTextStyle.current.copy(textDirection = if (latin) TextDirection.Ltr else TextDirection.Content),
            modifier = Modifier.fillMaxWidth().testTag("collab_${field.name.lowercase()}").postHogMask()
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(AppLanguage.text("قدّمي طلب الانضمام", "Apply to join"))
        if (state.profile?.status == "REJECTED") {
            Text(
                AppLanguage.text(
                    "لم نتمكن من قبول طلبك السابق. يمكنك التقديم مرة أخرى بروابط محدّثة.",
                    "We could not approve your last application. You are welcome to apply again with updated links."
                ),
                color = DiscountRed
            )
        }
        Text(AppLanguage.text("أضيفي رابطاً واحداً على الأقل لحسابك أو صفحتك.", "Add at least one link to your profile or page."), color = TextSecondary)
        field(ApplicationField.INSTAGRAM, AppLanguage.text("رابط إنستجرام", "Instagram link"), KeyboardType.Uri)
        field(ApplicationField.TIKTOK, AppLanguage.text("رابط تيك توك", "TikTok link"), KeyboardType.Uri)
        field(ApplicationField.FACEBOOK, AppLanguage.text("رابط فيسبوك", "Facebook link"), KeyboardType.Uri)
        field(ApplicationField.YOUTUBE, AppLanguage.text("رابط يوتيوب", "YouTube link"), KeyboardType.Uri)
        field(ApplicationField.CODE, AppLanguage.text("الكود الذي تفضّلينه (اختياري)", "Code you would like (optional)"))
        field(ApplicationField.METHOD, AppLanguage.text("طريقة استلام الأرباح (اختياري)", "Payout method (optional)"), latin = false)
        field(ApplicationField.DETAILS, AppLanguage.text("الرقم أو الحساب (اختياري)", "Number or account (optional)"))
        state.formError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        PrimaryButton(
            if (state.isSubmitting) AppLanguage.text("جارٍ الإرسال…", "Sending…") else AppLanguage.text("أرسلي الطلب", "Send application"),
            "collab_submit",
            enabled = !state.isSubmitting,
            onClick = viewModel::submit
        )
    }
}

@Composable
private fun Membership(state: CollaboratorUiState) {
    val profile = state.profile ?: return
    val clipboard = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current
    Column(Modifier.padding(16.dp).testTag("collab_status_${profile.status}").postHogMask(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val (title, body) = when (profile.status) {
            "ACTIVE" -> AppLanguage.text("أنتِ متعاونة معنا", "You are a collaborator") to
                AppLanguage.text("شاركي كودك واربحي من كل طلب يتم تسليمه.", "Share your code and earn on every delivered order.")
            "SUSPENDED" -> AppLanguage.text("حسابك متوقف مؤقتاً", "Your account is paused") to
                AppLanguage.text(
                    "لا تُحتسب عمولة على الطلبات الجديدة أثناء التوقف. تواصلي معنا لمعرفة المزيد.",
                    "New orders do not earn commission while it is paused. Contact us to know more."
                )
            else -> AppLanguage.text(
                if (state.justApplied) "استلمنا طلبك" else "طلبك قيد المراجعة",
                if (state.justApplied) "We received your application" else "Your application is under review"
            ) to AppLanguage.text(
                "عند الموافقة سيظهر هنا الكود الخاص بك ونسبة عمولتك.",
                "Once you are approved, your code and commission appear here."
            )
        }
        Surface(shape = RoundedCornerShape(20.dp), color = PrimaryLight, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Ink)
                Text(body, style = MaterialTheme.typography.bodyMedium)
            }
        }
        profile.promoCodes.forEach { code ->
            Surface(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, Primary), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(code.code, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, color = Primary)
                        code.discount?.let {
                            Text(
                                if (code.isPercent) AppLanguage.text("خصم ${it.toInt()}% لمتابعيك", "${it.toInt()}% off for your followers")
                                else AppLanguage.text("خصم ${formatPrice(it)} لمتابعيك", "${formatPrice(it)} off for your followers"),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (!code.active) Text(AppLanguage.text("غير مفعّل", "Not active"), color = DiscountRed)
                    }
                    TextButton(onClick = { clipboard.setText(AnnotatedString(code.code)) }) {
                        Text(AppLanguage.text("انسخي الكود", "Copy code"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        if (profile.status != "PENDING") {
            profile.commissionRate?.let {
                Text(AppLanguage.text("عمولتك: $it% من كل طلب يتم تسليمه", "Your commission: $it% of each delivered order"))
            }
            state.stats?.let { stats ->
                Figure(AppLanguage.text("طلبات تم تسليمها هذا الشهر", "Delivered this month"), "${stats.monthDeliveredOrders}")
                Figure(AppLanguage.text("أرباح هذا الشهر", "Earned this month"), formatPrice(stats.monthEarned))
                Figure(AppLanguage.text("في انتظار التحويل", "Waiting to be paid"), formatPrice(stats.balanceOwed))
                Figure(AppLanguage.text("ما تم تحويله إليك", "Paid to you so far"), formatPrice(stats.totalPaid))
                Figure(AppLanguage.text("طلبات في الطريق", "Orders on the way"), "${stats.pendingOrders}")
            }
            OutlinedButton(
                onClick = { uriHandler.openUri(Site.url(Site.COLLABORATOR_DASHBOARD)) },
                modifier = Modifier.fillMaxWidth()
            ) { Text(AppLanguage.text("الطلبات والتحويلات على الموقع", "Orders and payments on the website")) }
        }
    }
}

@Composable
private fun Figure(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, color = TextSecondary, modifier = Modifier.weight(1f))
        Text(value, fontWeight = FontWeight.Bold)
    }
}
