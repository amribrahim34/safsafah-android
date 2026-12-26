package com.example.feature.giftbox

import com.posthog.android.replay.PostHogMaskModifier.postHogMask
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.AppLanguage
import com.example.core.formatPrice
import com.example.ui.theme.*

private val EgyptMobile = Regex("^(\\+?20|0)?1[0125]\\d{8}$")

/** Every box on sale, with a skin type switch. */
@Composable
fun GiftBoxesScreen(
    state: GiftBoxState,
    onOpen: (GiftBox) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isArabic = AppLanguage.isArabic
    var skinType by rememberSaveable { mutableStateOf<Int?>(null) }
    val types = state.boxes.mapNotNull { it.skinType }.distinctBy { it.id }
    val shown = state.boxes.filter { skinType == null || it.skinType?.id == skinType }

    LazyColumn(
        modifier = modifier.fillMaxSize().background(SectionBg).testTag("gift_boxes_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item("intro") {
            Text(
                AppLanguage.text(
                    "اختار البوكس واكتب رسالتك، وإحنا نغلفه ونوصله. احجز قبل المناسبة بـ${state.meta.minLeadDays} أيام على الأقل.",
                    "Pick a box and write your message. We wrap it and deliver it. Order at least ${state.meta.minLeadDays} days before the occasion."
                ),
                color = TextSecondary
            )
        }
        if (types.isNotEmpty()) {
            item("types") {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = skinType == null, onClick = { skinType = null }, label = { Text(AppLanguage.text("الكل", "All")) })
                    types.forEach { type ->
                        FilterChip(selected = skinType == type.id, onClick = { skinType = type.id }, label = { Text(type.name(isArabic)) })
                    }
                }
            }
        }
        when {
            state.isLoading && state.boxes.isEmpty() -> item("loading") {
                Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            }
            state.failed && state.boxes.isEmpty() -> item("failed") {
                Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(AppLanguage.text("معرفناش نحمّل البوكسات.", "We could not load the boxes."), color = TextSecondary)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onRetry) { Text(AppLanguage.text("جرّب تاني", "Try again")) }
                }
            }
            shown.isEmpty() -> item("empty") {
                Text(
                    AppLanguage.text("البوكسات مش متاحة دلوقتي.", "Gift boxes are not available right now."),
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(32.dp)
                )
            }
            else -> items(shown, key = { it.id }) { box ->
                Surface(
                    onClick = { onOpen(box) },
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White,
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth().testTag("gift_box_${box.id}")
                ) {
                    Column {
                        BoxPicture(box, Modifier.fillMaxWidth().aspectRatio(16f / 10f))
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(box.name(isArabic), fontWeight = FontWeight.ExtraBold, color = Ink)
                                box.skinType?.let { Text(it.name(isArabic), style = MaterialTheme.typography.bodySmall, color = TextSecondary) }
                                if (!box.available) {
                                    Text(AppLanguage.text("غير متوفر دلوقتي", "Out of stock right now"), color = Terracotta, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            Text(formatPrice(box.price), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = Primary)
                        }
                    }
                }
            }
        }
    }
}

/** A box's own photo, or its brand logo over the products standing side by side. */
@Composable
private fun BoxPicture(box: GiftBox, modifier: Modifier = Modifier) {
    val isArabic = AppLanguage.isArabic
    val label = box.name(isArabic)
    if (!box.image.isNullOrBlank()) {
        AsyncImage(box.image, label, modifier, contentScale = ContentScale.Crop)
        return
    }
    Column(modifier.background(Color.White).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        val logo = box.brand?.logo
        if (!logo.isNullOrBlank()) {
            AsyncImage(logo, box.brand?.name(isArabic), Modifier.height(34.dp).width(130.dp), contentScale = ContentScale.Fit)
        } else {
            Text(box.brand?.name(isArabic).orEmpty(), fontWeight = FontWeight.ExtraBold, color = Ink)
        }
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            box.items.forEach { item ->
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    AsyncImage(item.product.image, item.product.name(isArabic), Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                    if (item.quantity > 1) {
                        Text("×${item.quantity}", Modifier.align(Alignment.BottomEnd).background(PrimaryLight).padding(horizontal = 6.dp), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/**
 * One box: what is inside, the card to write, and where it goes. [editing] is the cart line being
 * changed; null when the box is new.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GiftBoxDetailScreen(
    box: GiftBox?,
    meta: BoxMeta,
    isLoading: Boolean,
    editing: GiftLine?,
    onBack: () -> Unit,
    onSave: (GiftBox, BoxCard) -> Unit,
    onShare: (GiftBox) -> Unit,
    onOpenProduct: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isArabic = AppLanguage.isArabic
    Scaffold(
        modifier = modifier.testTag("gift_box_screen"),
        topBar = {
            TopAppBar(
                title = { Text(box?.name(isArabic).orEmpty(), fontWeight = FontWeight.Bold, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, AppLanguage.text("رجوع", "Back"))
                    }
                },
                actions = {
                    if (box != null) IconButton(onClick = { onShare(box) }) {
                        Icon(Icons.Default.Share, AppLanguage.text("مشاركة", "Share"))
                    }
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = Color.White
    ) { padding ->
        if (box == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                if (isLoading) CircularProgressIndicator()
                else Text(AppLanguage.text("البوكس ده مش متاح دلوقتي.", "This box is not available right now."), color = TextSecondary)
            }
            return@Scaffold
        }

        val start = editing?.card ?: BoxCard()
        var message by rememberSaveable(box.id) { mutableStateOf(start.cardMessage) }
        var to by rememberSaveable(box.id) { mutableStateOf(start.cardTo) }
        var from by rememberSaveable(box.id) { mutableStateOf(start.cardFrom) }
        var date by rememberSaveable(box.id) { mutableStateOf(start.neededBy) }
        var toRecipient by rememberSaveable(box.id) { mutableStateOf(start.shipsToRecipient) }
        var phone by rememberSaveable(box.id) { mutableStateOf(start.recipientPhone.orEmpty()) }
        var recipient by rememberSaveable(box.id) { mutableStateOf<Recipient?>(null) }
        var tried by rememberSaveable(box.id) { mutableStateOf(false) }
        var picking by remember { mutableStateOf(false) }

        // Without transfer details there is nowhere to pay in advance, so there is no choice to make.
        val shipsToRecipient = toRecipient && meta.prepayDetails != null
        val dateTooEarly = date.isNotEmpty() && date < meta.earliestDate
        val phoneWrong = shipsToRecipient && !phone.trim().matches(EgyptMobile)
        val valid = message.isNotBlank() && to.isNotBlank() && from.isNotBlank() &&
            date.isNotEmpty() && !dateTooEarly && !phoneWrong
        val required = AppLanguage.text("الخانة دي مطلوبة", "This field is required")

        Column(Modifier.fillMaxSize().padding(padding)) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                BoxPicture(box, Modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(RoundedCornerShape(24.dp)))
                Text(box.name(isArabic), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = Ink)
                Column {
                    Text(formatPrice(box.price), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, color = Primary)
                    Text(
                        AppLanguage.text("السعر شامل علبة الهدية والكارت والتغليف", "The price includes the gift box, the card and the wrapping"),
                        style = MaterialTheme.typography.bodySmall, color = TextSecondary
                    )
                }
                val description = box.description(isArabic)
                if (description.isNotBlank()) Text(description, color = TextSecondary)

                SectionTitle(AppLanguage.text("جوه البوكس", "Inside the box"))
                box.items.forEach { item ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onOpenProduct(item.product.id.toString()) }.heightIn(min = 56.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(item.product.image, null, Modifier.size(56.dp), contentScale = ContentScale.Fit)
                        Spacer(Modifier.width(12.dp))
                        Text(item.product.name(isArabic), Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                        if (item.quantity > 1) Text("×${item.quantity}", color = TextSecondary)
                    }
                    HorizontalDivider(color = Divider)
                }

                SectionTitle(AppLanguage.text("الهدية لمين؟", "Who is the gift for?"))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Recipient.values().forEach { person ->
                        FilterChip(
                            selected = recipient == person,
                            onClick = {
                                recipient = person
                                // What the shopper typed themselves is never replaced.
                                if (message.isBlank() || Recipient.values().any { message in it.messages }) {
                                    message = person.messages.first()
                                }
                            },
                            label = { Text(person.label) }
                        )
                    }
                }
                recipient?.let { person ->
                    val index = person.messages.indexOf(message)
                    fun step(by: Int) {
                        message = person.messages[((index.coerceAtLeast(0) + by) + person.messages.size) % person.messages.size]
                    }
                    // Only offered while the card holds a ready message, so nothing typed is lost.
                    if (index >= 0) Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { step(-1) }) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, AppLanguage.text("الرسالة اللي قبلها", "Previous message"))
                        }
                        Text(AppLanguage.text("رسالة ${index + 1} من ${person.messages.size}", "Message ${index + 1} of ${person.messages.size}"), color = TextSecondary)
                        IconButton(onClick = { step(1) }) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, AppLanguage.text("الرسالة اللي بعدها", "Next message"))
                        }
                    }
                }
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it.take(CARD_MESSAGE_MAX) },
                    label = { Text(AppLanguage.text("رسالة الكارت", "Card message")) },
                    minLines = 3,
                    isError = tried && message.isBlank(),
                    supportingText = { Text("${message.length}/$CARD_MESSAGE_MAX") },
                    modifier = Modifier.fillMaxWidth().postHogMask().testTag("card_message")
                )
                OutlinedTextField(
                    value = to,
                    onValueChange = { to = it.take(CARD_NAME_MAX) },
                    label = { Text(AppLanguage.text("لمين (الاسم على الكارت)", "To (name on the card)")) },
                    singleLine = true,
                    isError = tried && to.isBlank(),
                    supportingText = if (tried && to.isBlank()) { { Text(required) } } else null,
                    modifier = Modifier.fillMaxWidth().postHogMask().testTag("card_to")
                )
                OutlinedTextField(
                    value = from,
                    onValueChange = { from = it.take(CARD_NAME_MAX) },
                    label = { Text(AppLanguage.text("من (اسمك)", "From (your name)")) },
                    singleLine = true,
                    isError = tried && from.isBlank(),
                    supportingText = if (tried && from.isBlank()) { { Text(required) } } else null,
                    modifier = Modifier.fillMaxWidth().postHogMask().testTag("card_from")
                )
                OutlinedButton(
                    onClick = { picking = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("card_date")
                ) {
                    Icon(Icons.Default.DateRange, null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (date.isEmpty()) AppLanguage.text("تاريخ المناسبة", "Date of the occasion")
                        else AppLanguage.text("المناسبة: $date", "Occasion: $date")
                    )
                }
                if (dateTooEarly || (tried && date.isEmpty())) {
                    Text(
                        AppLanguage.text("أقرب تاريخ نقدر نوصل قبله هو ${meta.earliestDate}", "The earliest date we can deliver before is ${meta.earliestDate}"),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                if (meta.prepayDetails != null) {
                    SectionTitle(AppLanguage.text("التوصيل", "Delivery"))
                    DeliveryChoice(
                        selected = !toRecipient,
                        title = AppLanguage.text("ابعتوها لي", "Send it to me"),
                        note = AppLanguage.text("تقدر تدفع عند الاستلام.", "You can pay cash on delivery.")
                    ) { toRecipient = false }
                    DeliveryChoice(
                        selected = toRecipient,
                        title = AppLanguage.text("ابعتوها على عنوانها", "Send it to her address"),
                        note = AppLanguage.text("الدفع بتحويل مقدم، عشان المندوب ميطلبش منها فلوس.", "Paid in advance by transfer, so the courier never asks her for money.")
                    ) { toRecipient = true }
                    if (toRecipient) {
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text(AppLanguage.text("رقم موبايلها", "Her mobile number")) },
                            singleLine = true,
                            isError = tried && phoneWrong,
                            supportingText = { Text(AppLanguage.text("للمندوب بس. مش هنبعتلها رسايل ولا هتعرف السعر.", "For the courier only. We send her no messages and she never sees the price.")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.fillMaxWidth().postHogMask()
                        )
                    }
                }
            }

            Surface(shadowElevation = 8.dp, color = Color.White) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(formatPrice(box.price), fontWeight = FontWeight.Black, color = Ink)
                    Spacer(Modifier.width(16.dp))
                    Button(
                        onClick = {
                            tried = true
                            if (valid) onSave(
                                box,
                                BoxCard(
                                    cardFrom = from.trim(),
                                    cardTo = to.trim(),
                                    cardMessage = message.trim(),
                                    neededBy = date,
                                    shipsToRecipient = shipsToRecipient,
                                    recipientPhone = phone.trim().takeIf { shipsToRecipient }
                                )
                            )
                        },
                        enabled = box.available,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(52.dp).testTag("gift_add")
                    ) {
                        Text(
                            when {
                                !box.available -> AppLanguage.text("البوكس غير متوفر دلوقتي", "Out of stock right now")
                                tried && !valid -> AppLanguage.text("كمّل بيانات الكارت", "Finish the card")
                                editing != null -> AppLanguage.text("احفظ", "Save")
                                else -> AppLanguage.text("ضيف البوكس للسلة", "Add box to cart")
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (picking) {
            val earliest = dayToMillis(meta.earliestDate) ?: 0L
            val pickerState = rememberDatePickerState(
                initialSelectedDateMillis = dayToMillis(date) ?: earliest.takeIf { it > 0 },
                selectableDates = object : SelectableDates {
                    override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis >= earliest
                }
            )
            DatePickerDialog(
                onDismissRequest = { picking = false },
                confirmButton = {
                    TextButton(onClick = {
                        pickerState.selectedDateMillis?.let { date = millisToDay(it) }
                        picking = false
                    }) { Text(AppLanguage.text("تمام", "OK")) }
                },
                dismissButton = {
                    TextButton(onClick = { picking = false }) { Text(AppLanguage.text("إلغاء", "Cancel")) }
                }
            ) {
                DatePicker(state = pickerState)
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Ink)
}

@Composable
private fun DeliveryChoice(selected: Boolean, title: String, note: String, onSelect: () -> Unit) {
    Surface(
        onClick = onSelect,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) PrimaryLight else Color.White,
        border = BorderStroke(1.dp, if (selected) Primary else Divider),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = selected, onClick = onSelect)
            Column {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(note, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }
    }
}
