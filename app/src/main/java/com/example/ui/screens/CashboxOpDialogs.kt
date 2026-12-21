package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.*
import com.example.ui.LongPressSheetDialog
import com.example.ui.LpSheetItem
import kotlin.math.abs
import kotlin.math.min

/**
 * Exact clone of HTML openHawalaChoice (data.js line 1199).
 */
@Composable
fun HawalaChoiceDialog(
    onSelectKind: (String) -> Unit,
    onDismiss: () -> Unit
) {
    LongPressSheetDialog(
        title = "حوالة",
        items = listOf(
            LpSheetItem("🧾", "تسديد مصروف") { onSelectKind("expense") },
            LpSheetItem("🏠", "تسديد اجارات خرج") { onSelectKind("rentOwner") },
            LpSheetItem("🏭", "تسديد مورد") { onSelectKind("supplier") }
        ),
        onDismiss = onDismiss
    )
}

/**
 * Exact visual & functional clone of HTML openTransferDialog / #cbOpDialog
 * (data.js lines 398-416, style.css lines 288-296).
 * Multi-currency transfer between two cashboxes of the SAME scope.
 */
@Composable
fun BoxTransferDialog(
    srcBoxId: Long,
    onDismiss: () -> Unit
) {
    val store by StoreRepository.store.collectAsState()
    val srcBox = store.cashboxes.find { it.id == srcBoxId }
    if (srcBox == null) {
        LaunchedEffect(Unit) {
            StoreRepository.showToast("افتح الصندوق أولاً")
            onDismiss()
        }
        return
    }
    val others = store.cashboxes.filter { it.id != srcBox.id && it.scope == srcBox.scope }
    val base = StoreRepository.boxBase(store, srcBox.id)
    val currencies = remember(store.currencies, base) {
        buildList {
            add(base)
            store.currencies.forEach { c -> if (c.name.isNotBlank() && c.name != base && c.name !in this) add(c.name) }
        }
    }

    var date by remember { mutableStateOf(todayIso()) }
    var dstBox by remember(others) { mutableStateOf(others.firstOrNull()) }
    val amounts = remember { mutableStateMapOf<String, String>() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 520.dp)
                .heightIn(max = 680.dp),
            shape = RoundedCornerShape(14.dp),
            color = Color.White,
            shadowElevation = 10.dp
        ) {
            Column {
                CbOpGradientHeader(
                    title = "سند ترحيل إلى صندوق آخر",
                    closeTestTag = "box_transfer_close_button",
                    onClose = onDismiss
                )

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (others.isEmpty()) {
                        Surface(shape = RoundedCornerShape(10.dp), color = VoucherStyle.PreviewOutBg, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "لا يوجد صندوق آخر في نفس النطاق للترحيل إليه",
                                color = VoucherStyle.PreviewOutText,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        VoucherDatePickerField(
                            label = "التاريخ",
                            dateIso = date,
                            onDateSelected = { date = it },
                            useCreamStyle = false,
                            modifier = Modifier.weight(1f),
                            testTag = "box_transfer_date"
                        )
                        VoucherLabeledField(
                            label = "من صندوق",
                            value = srcBox.name,
                            onValueChange = {},
                            readOnly = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    VoucherDropdownField(
                        label = "إلى صندوق",
                        items = others,
                        selected = dstBox,
                        itemLabel = { it.name },
                        onSelect = { dstBox = it },
                        placeholder = "لا يوجد صندوق آخر",
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "box_transfer_to_box"
                    )

                    // Multi-currency table
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, VoucherStyle.CbOpBorder),
                        color = Color.White,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFE8EDF5))
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("العملة", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = Color(0xFF172536), modifier = Modifier.weight(1.2f))
                                Text("المبلغ المرحّل", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = Color(0xFF172536), textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                            }
                            currencies.forEachIndexed { idx, cur ->
                                val bal = if (cur == base) StoreRepository.baseCashOf(store, srcBox.id)
                                else StoreRepository.boxCurrencyBalance(store, srcBox.id, cur)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1.2f)) {
                                        Text(cur, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF172536))
                                        Text("الرصيد: ${StoreRepository.fmtAmount(bal, cur)}", fontSize = 11.sp, color = Color(0xFF64748B))
                                    }
                                    VoucherTableInput(
                                        value = amounts[cur] ?: "",
                                        onValueChange = { amounts[cur] = it.toEnglishDigits() },
                                        placeholder = "0",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (idx < currencies.lastIndex) HorizontalDivider(color = Color(0xFFEDF0F4))
                            }
                        }
                    }
                }

                HorizontalDivider(color = Color(0xFFEDF0F4))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("box_transfer_cancel")
                    ) { Text("إلغاء", fontWeight = FontWeight.Bold) }
                    Button(
                        onClick = {
                            val dst = dstBox ?: run { StoreRepository.showToast("اختر صندوقاً مختلفاً"); return@Button }
                            val moves = currencies.map { cur -> cur to (amounts[cur]?.toDoubleOrNull() ?: 0.0) }
                            val err = StoreRepository.saveBoxTransfer(srcBox.id, dst.id, date, moves)
                            if (err != null) StoreRepository.showToast(err)
                            else {
                                StoreRepository.showToast("تم تسجيل الترحيل بين الصندوقين")
                                onDismiss()
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = VoucherStyle.SaveGreen),
                        modifier = Modifier.weight(1.2f).heightIn(min = 48.dp).testTag("box_transfer_save")
                    ) { Text("حفظ السند", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

/**
 * Exact visual & functional clone of HTML openExchangeDialog / #cbOpDialog
 * (data.js lines 419-451, style.css lines 288-296).
 * - Defaults to "sell"
 * - Foreign currencies ONLY
 * - Manual rate starts blank ("اكتب السعر")
 * - In "buy" mode, input is paid base amount & units are computed automatically (a / r)
 * - Live 3-color preview (.out / .in / .info) with balance, cashier cost & FX gain/loss!
 */
@Composable
fun ExchangeWindowDialog(
    initialBoxId: Long? = null,
    onDismiss: () -> Unit
) {
    val store by StoreRepository.store.collectAsState()
    var mode by remember { mutableStateOf("sell") } // Default "sell" matching HTML
    var selectedBox by remember {
        mutableStateOf(initialBoxId?.let { id -> store.cashboxes.find { it.id == id } } ?: store.cashboxes.firstOrNull())
    }
    val base = selectedBox?.let { StoreRepository.boxBase(store, it.id) } ?: store.settings.currency
    val foreignCurrencies = remember(store.currencies, base) {
        store.currencies.filter { it.name != base }
    }
    var selectedCurrency by remember(base, foreignCurrencies) {
        mutableStateOf(foreignCurrencies.firstOrNull())
    }
    var date by remember { mutableStateOf(todayIso()) }
    var amount by remember { mutableStateOf("") }
    var rate by remember(selectedCurrency?.name) { mutableStateOf("") } // Blank manual input matching HTML

    val a = amount.toDoubleOrNull() ?: 0.0
    val r = rate.toDoubleOrNull() ?: 0.0
    val curName = selectedCurrency?.name.orEmpty()
    val boxId = selectedBox?.id ?: -1L
    val lot = if (selectedBox != null && curName.isNotBlank()) StoreRepository.currencyLotsFor(store, boxId, curName) else CurrencyLotInfo(0.0, 0.0, 0.0)
    val baseCash = if (selectedBox != null) StoreRepository.baseCashOf(store, boxId) else 0.0

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 520.dp)
                .heightIn(max = 700.dp),
            shape = RoundedCornerShape(14.dp),
            color = Color.White,
            shadowElevation = 10.dp
        ) {
            Column {
                CbOpGradientHeader(
                    title = "سند صرف العملة (بيع وشراء)",
                    closeTestTag = "exchange_close_button",
                    onClose = onDismiss
                )

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (foreignCurrencies.isEmpty()) {
                        Surface(shape = RoundedCornerShape(10.dp), color = VoucherStyle.PreviewOutBg, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "أضف عملة أجنبية من الإعدادات أولاً",
                                color = VoucherStyle.PreviewOutText,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    // .cbop-mode-row radio cards
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("sell" to "💱 بيع عملة (سعر البيع)", "buy" to "💚 شراء عملة (سعر الشراء)").forEach { (m, lbl) ->
                            val isOn = mode == m
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clickable { mode = m }
                                    .testTag("exchange_mode_$m"),
                                shape = RoundedCornerShape(12.dp),
                                color = if (isOn) Color(0xFFF1F5FB) else Color.White,
                                border = BorderStroke(if (isOn) 1.8.dp else 1.dp, if (isOn) VoucherStyle.CbOpHeadEnd else VoucherStyle.CbOpBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    RadioButton(selected = isOn, onClick = { mode = m })
                                    Text(lbl, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF172536), maxLines = 2)
                                }
                            }
                        }
                    }

                    VoucherDropdownField(
                        label = "الصندوق",
                        items = store.cashboxes,
                        selected = selectedBox,
                        itemLabel = { it.name },
                        onSelect = { selectedBox = it },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "exchange_box_dropdown"
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        VoucherDatePickerField(
                            label = "التاريخ",
                            dateIso = date,
                            onDateSelected = { date = it },
                            useCreamStyle = false,
                            modifier = Modifier.weight(1f)
                        )
                        VoucherDropdownField(
                            label = "العملة الأجنبية",
                            items = foreignCurrencies,
                            selected = selectedCurrency,
                            itemLabel = { it.name },
                            onSelect = { selectedCurrency = it; rate = "" },
                            placeholder = "لا توجد عملات أجنبية",
                            modifier = Modifier.weight(1f),
                            testTag = "exchange_currency_dropdown"
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        VoucherLabeledField(
                            label = if (mode == "sell") "المبلغ المباع (وحدات العملة)" else "المبلغ المدفوع ($base)",
                            value = amount,
                            onValueChange = { amount = it.toEnglishDigits() },
                            placeholder = "0",
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(1f),
                            testTag = "exchange_amount_input"
                        )
                        VoucherLabeledField(
                            label = if (mode == "sell") "سعر البيع ($base)" else "سعر الشراء ($base لكل وحدة)",
                            value = rate,
                            onValueChange = { rate = it.toEnglishDigits() },
                            placeholder = "اكتب السعر",
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(1f),
                            testTag = "exchange_rate_input"
                        )
                    }

                    // .cbop-preview (exact 3-color HTML boxes!)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (mode == "sell") {
                            val cost = lot.rate * min(a, lot.units)
                            val received = a * r
                            val gain = received - cost
                            PreviewBox(
                                bg = VoucherStyle.PreviewOutBg,
                                fg = VoucherStyle.PreviewOutText,
                                text = "عليكم – صرف (مباع): −${StoreRepository.fmtAmount(a, curName)}   (الرصيد: ${StoreRepository.fmt(lot.units)})"
                            )
                            PreviewBox(
                                bg = VoucherStyle.PreviewInBg,
                                fg = VoucherStyle.PreviewInText,
                                text = "لكم – إضافة (مستلم من البيع): +${StoreRepository.fmtAmount(received, base)}"
                            )
                            PreviewBox(
                                bg = VoucherStyle.PreviewInfoBg,
                                fg = VoucherStyle.PreviewInfoText,
                                text = "تكلفة الكاشير: ${StoreRepository.fmtAmount(cost, base)} — فارق الصرف: ${if (gain >= 0) "لكم" else "عليكم"} ${StoreRepository.fmtAmount(abs(gain), base)}"
                            )
                        } else {
                            val units = if (r > 0.0) a / r else 0.0
                            PreviewBox(
                                bg = VoucherStyle.PreviewOutBg,
                                fg = VoucherStyle.PreviewOutText,
                                text = "عليكم – دفع من الصندوق: −${StoreRepository.fmtAmount(a, base)}   (رصيد النقد: ${StoreRepository.fmtAmount(baseCash, base)})"
                            )
                            PreviewBox(
                                bg = VoucherStyle.PreviewInBg,
                                fg = VoucherStyle.PreviewInText,
                                text = "لكم – إضافة عملة: +${StoreRepository.fmtAmount(units, curName)}"
                            )
                        }
                    }
                }

                HorizontalDivider(color = Color(0xFFEDF0F4))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("إلغاء", fontWeight = FontWeight.Bold) }
                    Button(
                        onClick = {
                            val box = selectedBox ?: run { StoreRepository.showToast("اختر الصندوق"); return@Button }
                            val cur = selectedCurrency ?: run { StoreRepository.showToast("أضف عملة أجنبية أولاً"); return@Button }
                            val err = StoreRepository.saveExchange(
                                mode = mode,
                                boxId = box.id,
                                date = date,
                                currency = cur.name,
                                amount = a,
                                rate = r,
                                amountIsBaseWhenBuying = true
                            )
                            if (err != null) StoreRepository.showToast(err)
                            else {
                                StoreRepository.showToast("تم حفظ سند الصرف")
                                onDismiss()
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = VoucherStyle.SaveGreen),
                        modifier = Modifier.weight(1.2f).heightIn(min = 48.dp).testTag("exchange_save_button")
                    ) { Text("حفظ السند", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
private fun PreviewBox(bg: Color, fg: Color, text: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bg,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            color = fg,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp)
        )
    }
}

/**
 * Exact clone of HTML openTransferBetween (data.js lines 1470-1478) with currency selector & #cbOpDialog header.
 */
@Composable
fun TransferBetweenDialog(
    initialFromKey: String? = null,
    onDismiss: () -> Unit
) {
    val store by StoreRepository.store.collectAsState()
    data class End(val key: String, val label: String, val kind: String, val id: Long)

    val ends = buildList {
        store.customers.forEach { add(End("cus:${it.id}", "عميل: ${it.name}", "customer", it.id)) }
        store.suppliers.forEach { add(End("sup:${it.id}", "مورد: ${it.name}", "supplier", it.id)) }
        store.expenseOwners.forEach { add(End("eo:${it.id}", "صاحب حساب: ${it.name}", "expenseOwner", it.id)) }
        store.rentOwners.forEach { add(End("ro:${it.id}", "حساب إجار: ${it.name}", "rentOwner", it.id)) }
        store.cashboxes.forEach { add(End("box:${it.id}", "صندوق: ${it.name}${if (it.scope == "south") " (جنوب)" else " (شمال)"}", "box", it.id)) }
    }
    val currencies = store.currencies.ifEmpty { listOf(CurrencyItem(store.settings.currency.ifBlank { "ريال يمني" }, 1.0)) }

    var fromEnd by remember { mutableStateOf(ends.find { it.key == initialFromKey } ?: ends.firstOrNull()) }
    var toEnd by remember { mutableStateOf(ends.firstOrNull { it.key != fromEnd?.key } ?: ends.firstOrNull()) }
    var selectedCur by remember { mutableStateOf(currencies.firstOrNull()) }
    var amount by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(todayIso()) }
    var note by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 520.dp)
                .heightIn(max = 680.dp),
            shape = RoundedCornerShape(14.dp),
            color = Color.White,
            shadowElevation = 10.dp
        ) {
            Column {
                CbOpGradientHeader(
                    title = "تحويل بين الحسابات والصناديق",
                    closeTestTag = "transfer_between_close",
                    onClose = onDismiss
                )

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    VoucherDropdownField(
                        label = "من (يُسجَل عليكم)",
                        items = ends,
                        selected = fromEnd,
                        itemLabel = { it.label },
                        onSelect = { fromEnd = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        OutlinedButton(
                            onClick = { val tmp = fromEnd; fromEnd = toEnd; toEnd = tmp },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.SwapVert, contentDescription = "عكس")
                            Spacer(Modifier.width(4.dp))
                            Text("عكس الاتجاه")
                        }
                    }
                    VoucherDropdownField(
                        label = "إلى (يُسجَل لكم)",
                        items = ends,
                        selected = toEnd,
                        itemLabel = { it.label },
                        onSelect = { toEnd = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        VoucherDropdownField(
                            label = "العملة",
                            items = currencies,
                            selected = selectedCur,
                            itemLabel = { it.name },
                            onSelect = { selectedCur = it },
                            modifier = Modifier.weight(1f)
                        )
                        VoucherLabeledField(
                            label = "المبلغ",
                            value = amount,
                            onValueChange = { amount = it.toEnglishDigits() },
                            placeholder = "0",
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    VoucherDatePickerField(
                        label = "التاريخ",
                        dateIso = date,
                        onDateSelected = { date = it },
                        useCreamStyle = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                    VoucherLabeledField(
                        label = "ملاحظة",
                        value = note,
                        onValueChange = { note = it.toEnglishDigits() },
                        placeholder = "تحويل",
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                HorizontalDivider(color = Color(0xFFEDF0F4))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("إلغاء", fontWeight = FontWeight.Bold) }
                    Button(
                        onClick = {
                            val f = fromEnd ?: run { StoreRepository.showToast("اختر الطرفين"); return@Button }
                            val t = toEnd ?: run { StoreRepository.showToast("اختر الطرفين"); return@Button }
                            val amt = amount.toDoubleOrNull() ?: 0.0
                            if (amt <= 0.0 || f.key == t.key) {
                                StoreRepository.showToast("اختر طرفين مختلفين وأدخل مبلغاً صحيحاً")
                                return@Button
                            }
                            val cur = selectedCur ?: currencies.first()
                            val rate = if (cur.rate > 0.0) cur.rate else 1.0
                            val baseAmt = round2(amt * rate)
                            if (f.kind == "box" && StoreRepository.baseCashOf(store, f.id) < baseAmt) {
                                StoreRepository.showToast("رصيد الصندوق غير كافٍ")
                                return@Button
                            }
                            val noteText = note.trim().ifBlank { "تحويل" }
                            val vid = "TB${System.currentTimeMillis()}"
                            StoreRepository.update { st ->
                                if (f.kind == "box") {
                                    st.cash.add(CashTransaction(date, "تحويل إلى ${t.label}", noteText, -baseAmt, f.id, StoreRepository.boxBase(st, f.id), vid = vid))
                                } else {
                                    StoreRepository.accountList(st, f.kind).find { it.id == f.id }?.let { acc ->
                                        acc.balance = round2(acc.balance + baseAmt)
                                        acc.transactions.add(AccountTxn(vid, date, "تحويل إلى ${t.label}", noteText, baseAmt, 0.0, acc.balance, vid))
                                    }
                                }
                                if (t.kind == "box") {
                                    st.cash.add(CashTransaction(date, "تحويل من ${f.label}", noteText, baseAmt, t.id, StoreRepository.boxBase(st, t.id), vid = vid))
                                } else {
                                    StoreRepository.accountList(st, t.kind).find { it.id == t.id }?.let { acc ->
                                        acc.balance = round2(acc.balance - baseAmt)
                                        acc.transactions.add(AccountTxn(vid, date, "تحويل من ${f.label}", noteText, 0.0, baseAmt, acc.balance, vid))
                                    }
                                }
                            }
                            StoreRepository.showToast("تم تنفيذ التحويل")
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = VoucherStyle.SaveGreen),
                        modifier = Modifier.weight(1.2f).heightIn(min = 48.dp)
                    ) { Text("تنفيذ التحويل", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}
