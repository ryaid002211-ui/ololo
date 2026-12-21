package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.*

/**
 * Exact visual & functional clone of HTML #remitModal
 * (style.css lines 157-179, app.js lines 60-133, data.js lines 1201-1289).
 */
@Composable
fun RemitDialog(
    kind: String, // "customer", "supplier", "expense", "rentOwner"
    initialBoxId: Long? = null,
    onDismiss: () -> Unit
) {
    val store by StoreRepository.store.collectAsState()
    val isPay = kind != "customer"
    val accKind = if (kind == "expense") "expenseOwner" else kind
    val accounts = StoreRepository.accountList(store, accKind)
    val title = when (kind) {
        "supplier" -> "سند إرسال حوالة تسديد مورد"
        "rentOwner" -> "سند ارسال حواله تسديد اجارات"
        "customer" -> "سند استلام من بياع"
        else -> "سند ارسال حواله تسديد مخروجات"
    }

    val initialBox = initialBoxId?.let { id -> store.cashboxes.find { it.id == id } }
    var scope by remember {
        mutableStateOf(
            initialBox?.scope ?: if (kind == "customer" || kind == "rentOwner") "south" else "main"
        )
    }
    val scopeBoxes = store.cashboxes.filter { it.scope == scope }
    val base = StoreRepository.scopeBase(store, scope)

    var selectedAccount by remember { mutableStateOf(accounts.firstOrNull()) }
    var selectedBox by remember(scope) {
        mutableStateOf(
            if (initialBox != null && initialBox.scope == scope) initialBox else scopeBoxes.firstOrNull()
        )
    }
    var date by remember { mutableStateOf(todayIso()) }
    var sender by remember { mutableStateOf("") }
    var receiver by remember { mutableStateOf("") }
    var ref by remember { mutableStateOf("") }
    var dest by remember { mutableStateOf("") }
    var receiptDataUrl by remember { mutableStateOf<String?>(null) }
    var pickedCurrency by remember(scope) { mutableStateOf(base) }
    val amounts = remember(scope) { mutableStateMapOf<String, String>() }
    val rates = remember(scope) { mutableStateMapOf<String, String>() }

    val currencies = store.currencies.ifEmpty { listOf(CurrencyItem(base, 1.0)) }
    val total = round2(
        currencies.filter { it.name == pickedCurrency }.sumOf { c ->
            val amt = amounts[c.name]?.toDoubleOrNull() ?: 0.0
            val rt = if (c.name == base) 1.0 else (rates[c.name]?.toDoubleOrNull() ?: 0.0)
            amt * rt
        }
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .widthIn(max = 560.dp)
                .fillMaxHeight(0.92f),
            shape = RoundedCornerShape(0.dp),
            color = VoucherStyle.SheetCream
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                VoucherBlackHeader(
                    title = title,
                    closeTestTag = "remit_close_button",
                    onClose = onDismiss
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (accounts.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = VoucherStyle.PreviewOutBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = when (kind) {
                                    "expense" -> "لا توجد حسابات للعمال والمواد بعد. أضف حساباً أولاً."
                                    "customer" -> "لا توجد حسابات بياعين بعد."
                                    "rentOwner" -> "لا توجد حسابات اجارات خرج بعد."
                                    else -> "لا توجد حسابات موردين بعد."
                                },
                                color = VoucherStyle.PreviewOutText,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    // .remit-scope (North/South black/white switcher)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "main" to "الصرافين شمال (${StoreRepository.scopeBase(store, "main")})",
                            "south" to "الصرافين جنوب (${StoreRepository.scopeBase(store, "south")})"
                        ).forEach { (sc, lbl) ->
                            val active = scope == sc
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clickable { scope = sc }
                                    .testTag("remit_scope_$sc"),
                                shape = RoundedCornerShape(14.dp),
                                color = if (active) VoucherStyle.Black else Color.White,
                                border = BorderStroke(1.dp, if (active) VoucherStyle.Black else VoucherStyle.FieldBorder)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = lbl,
                                        color = if (active) Color.White else VoucherStyle.Black,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // .remit-grid (2 columns)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        VoucherDropdownField(
                            label = "الحساب",
                            items = accounts,
                            selected = selectedAccount,
                            itemLabel = { it.name },
                            onSelect = { selectedAccount = it },
                            placeholder = "اختر الحساب",
                            modifier = Modifier.weight(1f),
                            testTag = "remit_account_dropdown"
                        )
                        VoucherDropdownField(
                            label = "الصندوق",
                            items = scopeBoxes,
                            selected = selectedBox,
                            itemLabel = { it.name },
                            onSelect = { selectedBox = it },
                            placeholder = "لا توجد صناديق",
                            modifier = Modifier.weight(1f),
                            testTag = "remit_box_dropdown"
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        VoucherLabeledField("اسم المرسل", sender, { sender = it }, modifier = Modifier.weight(1f), testTag = "remit_sender")
                        VoucherLabeledField("اسم المستلم", receiver, { receiver = it }, modifier = Modifier.weight(1f), testTag = "remit_receiver")
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        VoucherLabeledField("رقم الحوالة", ref, { ref = it }, modifier = Modifier.weight(1f), testTag = "remit_ref")
                        VoucherLabeledField("جهة الحوالة", dest, { dest = it }, modifier = Modifier.weight(1f), testTag = "remit_dest")
                    }

                    // .remit-top: Photo button (pink border) + DatePicker
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        VoucherPhotoPickerButton(
                            hasPhoto = !receiptDataUrl.isNullOrBlank(),
                            onPhotoEncoded = { receiptDataUrl = it },
                            testTag = "remit_photo_button"
                        )
                        VoucherDatePickerField(
                            label = "التاريخ",
                            dateIso = date,
                            onDateSelected = { date = it },
                            modifier = Modifier.weight(1f),
                            testTag = "remit_date_button"
                        )
                    }
                    if (!receiptDataUrl.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("✔ الصورة مرفقة", fontSize = 12.sp, color = VoucherStyle.SaveGreen, fontWeight = FontWeight.Bold)
                            Text(
                                "إزالة",
                                fontSize = 11.sp,
                                color = VoucherStyle.PreviewOutText,
                                modifier = Modifier.clickable { receiptDataUrl = null }.padding(4.dp)
                            )
                        }
                    }

                    // Currency selector
                    VoucherDropdownField(
                        label = "العملة المحول فيها",
                        items = currencies,
                        selected = currencies.find { it.name == pickedCurrency },
                        itemLabel = { it.name },
                        onSelect = { pickedCurrency = it.name },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "remit_currency_dropdown"
                    )

                    // .remit-table with black header
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, VoucherStyle.FieldBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(VoucherStyle.Black)
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("العملة", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1.1f))
                                Text("المبلغ", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                                Text(
                                    if (isPay) "سعر البيع ($base)" else "سعر الشراء ($base)",
                                    color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)
                                )
                            }
                            val boxBal = selectedBox?.let { StoreRepository.boxCurrencyBalance(store, it.id, pickedCurrency) } ?: 0.0
                            val isBase = pickedCurrency == base
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Column(modifier = Modifier.weight(1.1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(pickedCurrency, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF171717), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("الرصيد: ${StoreRepository.fmt(boxBal)}", fontSize = 10.sp, color = Color(0xFF6B7280), maxLines = 1)
                                }
                                VoucherTableInput(
                                    value = amounts[pickedCurrency] ?: "",
                                    onValueChange = { amounts[pickedCurrency] = it.toEnglishDigits() },
                                    placeholder = "0",
                                    modifier = Modifier.weight(1f),
                                    testTag = "remit_amount_input"
                                )
                                if (isBase) {
                                    Text("1", color = Color(0xFF6B7280), fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                                } else {
                                    VoucherTableInput(
                                        value = rates[pickedCurrency] ?: "",
                                        onValueChange = { rates[pickedCurrency] = it.toEnglishDigits() },
                                        placeholder = "اكتب السعر",
                                        modifier = Modifier.weight(1f),
                                        testTag = "remit_rate_input"
                                    )
                                }
                            }
                        }
                    }

                    // .remit-total
                    Text(
                        text = "الإجمالي: ${StoreRepository.fmtAmount(total, base)}",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        color = VoucherStyle.Black,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                    )
                }

                // .remit-foot
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(VoucherStyle.SheetCream)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .clickable(onClick = onDismiss)
                            .testTag("remit_cancel_button"),
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, VoucherStyle.FieldBorder)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("إلغاء", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = VoucherStyle.Black)
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .clickable {
                                val acc = selectedAccount ?: run { StoreRepository.showToast("اختر الحساب"); return@clickable }
                                val box = selectedBox ?: run { StoreRepository.showToast("اختر الصندوق من الموقع المحدد"); return@clickable }
                                if (date.isBlank()) { StoreRepository.showToast("اختر التاريخ"); return@clickable }
                                val amt = amounts[pickedCurrency]?.toDoubleOrNull() ?: 0.0
                                val rt = if (pickedCurrency == base) 1.0 else (rates[pickedCurrency]?.toDoubleOrNull() ?: 0.0)
                                val err = StoreRepository.saveRemit(
                                    kind = kind,
                                    scope = scope,
                                    accountId = acc.id,
                                    boxId = box.id,
                                    date = date,
                                    sender = sender,
                                    receiver = receiver,
                                    ref = ref,
                                    dest = dest,
                                    lines = listOf(RemitLineInput(pickedCurrency, amt, rt)),
                                    receipt = receiptDataUrl
                                )
                                if (err != null) StoreRepository.showToast(err)
                                else {
                                    StoreRepository.showToast("تم حفظ السند")
                                    onDismiss()
                                }
                            }
                            .testTag("remit_save_button"),
                        shape = RoundedCornerShape(14.dp),
                        color = VoucherStyle.Black
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("حفظ", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Exact visual & functional clone of HTML #xferModal
 * (style.css lines 332-354, app.js lines 138-229).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun XferDialog(
    initialBoxId: Long? = null,
    onDismiss: () -> Unit
) {
    val store by StoreRepository.store.collectAsState()
    val initBox = initialBoxId?.let { id -> store.cashboxes.find { it.id == id } }
    var dir by remember { mutableStateOf(if (initBox?.scope == "south") "sn" else "ns") }
    val fromScope = if (dir == "ns") "main" else "south"
    val toScope = if (dir == "ns") "south" else "main"
    val fromBoxes = store.cashboxes.filter { it.scope == fromScope }
    val toBoxes = store.cashboxes.filter { it.scope == toScope }
    val bf = StoreRepository.scopeBase(store, fromScope)
    val bt = StoreRepository.scopeBase(store, toScope)

    var fromBox by remember(dir, initialBoxId) {
        mutableStateOf(
            if (initBox != null && initBox.scope == fromScope) initBox else fromBoxes.firstOrNull()
        )
    }
    var toBox by remember(dir) { mutableStateOf(toBoxes.firstOrNull()) }
    var date by remember { mutableStateOf(todayIso()) }
    var sender by remember { mutableStateOf("") }
    var receiver by remember { mutableStateOf("") }
    var ref by remember { mutableStateOf("") }
    var dest by remember { mutableStateOf("") }
    var fee by remember { mutableStateOf("") }
    var receiptDataUrl by remember { mutableStateOf<String?>(null) }

    val currencies = store.currencies.ifEmpty { listOf(CurrencyItem(bf, 1.0)) }
    val picked = remember(dir) { mutableStateListOf(bf) }
    val amounts = remember(dir) { mutableStateMapOf<String, String>() }
    val rates = remember(dir) { mutableStateMapOf<String, String>() }

    val sendTotal = round2(
        picked.sumOf { cur ->
            val amt = amounts[cur]?.toDoubleOrNull() ?: 0.0
            if (cur == bf) amt else (fromBox?.let { StoreRepository.currencyLotsFor(store, it.id, cur).rate * amt } ?: 0.0)
        }
    )
    val recvTotal = round2(
        picked.sumOf { cur ->
            val amt = amounts[cur]?.toDoubleOrNull() ?: 0.0
            if (cur == bt) amt else amt * (rates[cur]?.toDoubleOrNull() ?: 0.0)
        }
    )
    val feeVal = fee.toDoubleOrNull() ?: 0.0

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .widthIn(max = 560.dp)
                .fillMaxHeight(0.93f),
            shape = RoundedCornerShape(0.dp),
            color = VoucherStyle.SheetCream
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                VoucherBlackHeader(
                    title = "سند تحويل بين صرافين الشمال والجنوب",
                    closeTestTag = "xfer_close_button",
                    onClose = onDismiss
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // .remit-scope direction buttons
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("ns" to "من شمال إلى جنوب", "sn" to "من جنوب إلى شمال").forEach { (d, lbl) ->
                            val active = dir == d
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clickable { dir = d }
                                    .testTag("xfer_dir_$d"),
                                shape = RoundedCornerShape(14.dp),
                                color = if (active) VoucherStyle.Black else Color.White,
                                border = BorderStroke(1.dp, if (active) VoucherStyle.Black else VoucherStyle.FieldBorder)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        lbl,
                                        color = if (active) Color.White else VoucherStyle.Black,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }

                    // .remit-top: Photo button + DatePicker
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        VoucherPhotoPickerButton(
                            hasPhoto = !receiptDataUrl.isNullOrBlank(),
                            onPhotoEncoded = { receiptDataUrl = it },
                            testTag = "xfer_photo_button"
                        )
                        VoucherDatePickerField(
                            label = "التاريخ",
                            dateIso = date,
                            onDateSelected = { date = it },
                            modifier = Modifier.weight(1f),
                            testTag = "xfer_date_button"
                        )
                    }
                    if (!receiptDataUrl.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("✔ الصورة مرفقة", fontSize = 12.sp, color = VoucherStyle.SaveGreen, fontWeight = FontWeight.Bold)
                            Text(
                                "إزالة",
                                fontSize = 11.sp,
                                color = VoucherStyle.PreviewOutText,
                                modifier = Modifier.clickable { receiptDataUrl = null }.padding(4.dp)
                            )
                        }
                    }

                    // .remit-grid
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        VoucherDropdownField(
                            label = "من صندوق (${if (dir == "ns") "شمال" else "جنوب"} — $bf)",
                            items = fromBoxes,
                            selected = fromBox,
                            itemLabel = { it.name },
                            onSelect = { fromBox = it },
                            placeholder = "لا توجد صناديق",
                            modifier = Modifier.weight(1f),
                            testTag = "xfer_from_box"
                        )
                        VoucherDropdownField(
                            label = "إلى صندوق (${if (dir == "ns") "جنوب" else "شمال"} — $bt)",
                            items = toBoxes,
                            selected = toBox,
                            itemLabel = { it.name },
                            onSelect = { toBox = it },
                            placeholder = "لا توجد صناديق",
                            modifier = Modifier.weight(1f),
                            testTag = "xfer_to_box"
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        VoucherLabeledField("اسم المرسل", sender, { sender = it }, modifier = Modifier.weight(1f))
                        VoucherLabeledField("اسم المستلم", receiver, { receiver = it }, modifier = Modifier.weight(1f))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        VoucherLabeledField("رقم الحوالة", ref, { ref = it }, modifier = Modifier.weight(1f))
                        VoucherLabeledField("جهة الحوالة", dest, { dest = it }, modifier = Modifier.weight(1f))
                    }

                    // Single currency dropdown (HTML xferCurrency)
                    VoucherDropdownField(
                        label = "اختيار العملة",
                        items = currencies,
                        selected = if (picked.size == 1) currencies.find { it.name == picked.first() } else null,
                        itemLabel = { it.name },
                        onSelect = { c ->
                            picked.clear()
                            picked.add(c.name)
                        },
                        placeholder = "— اختر العملة —",
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "xfer_currency_dropdown"
                    )

                    // Multi-currency chips (.remit-chips / .remit-chip)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        currencies.forEach { c ->
                            val isOn = c.name in picked
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 40.dp)
                                    .clickable {
                                        if (isOn) picked.remove(c.name) else picked.add(c.name)
                                    },
                                shape = CircleShape,
                                color = if (isOn) VoucherStyle.Black else Color.White,
                                border = BorderStroke(1.dp, if (isOn) VoucherStyle.Black else VoucherStyle.FieldBorder)
                            ) {
                                Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                                    Text(
                                        c.name,
                                        color = if (isOn) Color.White else VoucherStyle.Black,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // .remit-table with black header
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, VoucherStyle.FieldBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(VoucherStyle.Black)
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("العملة", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1.1f))
                                Text("المبلغ", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                                Text("سعر الاستلام ($bt)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 10.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                            }
                            if (picked.isEmpty()) {
                                Text(
                                    "اختر عملة واحدة على الأقل",
                                    fontSize = 12.sp,
                                    color = Color(0xFF6B7280),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth().padding(14.dp)
                                )
                            } else {
                                picked.forEachIndexed { idx, cur ->
                                    val bal = fromBox?.let { StoreRepository.boxCurrencyBalance(store, it.id, cur) } ?: 0.0
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1.1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(cur, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF171717), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("الرصيد: ${StoreRepository.fmt(bal)}", fontSize = 10.sp, color = Color(0xFF6B7280), maxLines = 1)
                                        }
                                        VoucherTableInput(
                                            value = amounts[cur] ?: "",
                                            onValueChange = { amounts[cur] = it.toEnglishDigits() },
                                            placeholder = "0",
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (cur == bt) {
                                            Text("—", color = Color(0xFF6B7280), textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                                        } else {
                                            VoucherTableInput(
                                                value = rates[cur] ?: "",
                                                onValueChange = { rates[cur] = it.toEnglishDigits() },
                                                placeholder = "اكتب السعر",
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                    if (idx < picked.lastIndex) HorizontalDivider(color = VoucherStyle.TableDivider)
                                }
                            }
                        }
                    }

                    // Bottom grid: fee + live summary
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        VoucherLabeledField(
                            label = "مبلغ العمولة ($bf) — من المرسِل",
                            value = fee,
                            onValueChange = { fee = it.toEnglishDigits() },
                            placeholder = "0",
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = VoucherStyle.HintGoldBg,
                            border = BorderStroke(1.dp, VoucherStyle.HintGoldBorder),
                            modifier = Modifier.weight(1.1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("عند المرسِل: ${StoreRepository.fmtAmount(sendTotal, bf)}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF171717), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("عند المستلِم: ${StoreRepository.fmtAmount(recvTotal, bt)}", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = VoucherStyle.SaveGreen, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (feeVal > 0.0) {
                                    Text("العمولة: ${StoreRepository.fmtAmount(feeVal, bf)}", fontSize = 10.sp, color = VoucherStyle.HintGoldText)
                                }
                            }
                        }
                    }
                }

                // .remit-foot
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(VoucherStyle.SheetCream)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .clickable(onClick = onDismiss)
                            .testTag("xfer_cancel_button"),
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, VoucherStyle.FieldBorder)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("إلغاء", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = VoucherStyle.Black)
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .clickable {
                                val fb = fromBox ?: run { StoreRepository.showToast("اختر الصندوق المرسِل"); return@clickable }
                                val tb = toBox ?: run { StoreRepository.showToast("اختر الصندوق المستلِم"); return@clickable }
                                if (date.isBlank()) { StoreRepository.showToast("اختر التاريخ"); return@clickable }
                                val lines = picked.map { cur ->
                                    RemitLineInput(cur, amounts[cur]?.toDoubleOrNull() ?: 0.0, rates[cur]?.toDoubleOrNull() ?: 0.0)
                                }
                                val err = StoreRepository.saveXfer(dir, fb.id, tb.id, date, sender, receiver, ref, dest, feeVal, lines, receiptDataUrl)
                                if (err != null) StoreRepository.showToast(err)
                                else {
                                    StoreRepository.showToast("تم حفظ سند التحويل بين الصرافين")
                                    onDismiss()
                                }
                            }
                            .testTag("xfer_save_button"),
                        shape = RoundedCornerShape(14.dp),
                        color = VoucherStyle.Black
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("حفظ", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}
