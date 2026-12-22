package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.DayGroupAndDaySelector
import com.example.ui.YafaceDropdown
import com.example.ui.theme.CreamCardBg
import com.example.ui.theme.GreenSuccess
import com.example.ui.theme.RedDanger
import kotlin.math.max

data class PurchaseDraftLine(
    val supplierId: Long?,
    val supplierName: String,
    val itemId: Long,
    val itemName: String,
    val qty: Double,
    val cost: Double
) {
    val total: Double get() = round2(qty * cost)
}

@Composable
fun PurchasesScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val store by StoreRepository.store.collectAsState()
    val base = store.settings.currency

    var date by remember { mutableStateOf(todayIso()) }
    var selectedDayId by remember { mutableStateOf(store.warehouses.firstOrNull()?.id ?: 1L) }
    var selectedSupplier by remember { mutableStateOf(store.suppliers.firstOrNull()) }
    var selectedItem by remember { mutableStateOf(store.items.firstOrNull()) }
    var lineQty by remember { mutableStateOf("1") }
    var lineCost by remember { mutableStateOf(selectedItem?.cost?.toString() ?: "0") }

    val draft = remember { mutableStateListOf<PurchaseDraftLine>() }
    val fxLines = remember { mutableStateListOf<FxPurchaseLine>() }

    var payOpen by remember { mutableStateOf(false) }
    var payType by remember { mutableStateOf("credit") }
    var fxOpen by remember { mutableStateOf(false) }
    var selectedFxCurrency by remember { mutableStateOf(store.currencies.firstOrNull { it.name != base } ?: store.currencies.firstOrNull()) }
    var fxUnitsStr by remember { mutableStateOf("") }
    var fxRateStr by remember { mutableStateOf(selectedFxCurrency?.rate?.toString() ?: "") }

    var paidStr by remember { mutableStateOf("0") }
    var selectedBox by remember { mutableStateOf(store.cashboxes.firstOrNull { it.scope == "main" } ?: store.cashboxes.firstOrNull()) }
    var returnsOpen by remember { mutableStateOf(false) }
    var showReturnDialog by remember { mutableStateOf(false) }

    val draftTotal = round2(draft.sumOf { it.total })
    val fxTotal = round2(fxLines.sumOf { it.baseValue })
    val cashPaidInput = when (payType) {
        "credit" -> 0.0
        "cash" -> max(0.0, round2(draftTotal - fxTotal))
        else -> (paidStr.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    }
    val totalPaid = round2(cashPaidInput + fxTotal)
    val dueAmount = round2(max(0.0, draftTotal - totalPaid))
    val statusLabel = when {
        totalPaid <= 0.0 -> "غير مدفوعة"
        dueAmount <= 0.01 -> "مدفوعة بالكامل"
        else -> "مدفوعة جزئياً"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                VoucherDatePickerField(
                    label = "تاريخ فاتورة الشراء",
                    dateIso = date,
                    onDateSelected = { date = it },
                    useCreamStyle = false,
                    testTag = "purchase_invoice_date"
                )
                DayGroupAndDaySelector(
                    dayGroups = store.dayGroups,
                    days = store.warehouses,
                    selectedDayId = selectedDayId,
                    onSelectDay = { selectedDayId = it }
                )
                HorizontalDivider()

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    YafaceDropdown(
                        label = "المورد (الرعوي)",
                        items = store.suppliers,
                        selected = selectedSupplier,
                        itemLabel = { it.name },
                        onSelect = { selectedSupplier = it },
                        modifier = Modifier.weight(1f)
                    )
                    YafaceDropdown(
                        label = "الصنف",
                        items = store.items,
                        selected = selectedItem,
                        itemLabel = { it.name },
                        onSelect = { selectedItem = it; lineCost = it.cost.toString() },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = lineQty, onValueChange = { lineQty = it.toEnglishDigits() },
                        label = { Text("الكمية") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f), singleLine = true
                    )
                    OutlinedTextField(
                        value = lineCost, onValueChange = { lineCost = it.toEnglishDigits() },
                        label = { Text("تكلفة الوحدة") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f), singleLine = true
                    )
                    Button(
                        onClick = {
                            val itm = selectedItem ?: run { StoreRepository.showToast("اختر الصنف"); return@Button }
                            val q = lineQty.toDoubleOrNull() ?: 0.0
                            val c = lineCost.toDoubleOrNull() ?: 0.0
                            if (q <= 0.0 || c < 0.0) {
                                StoreRepository.showToast("أدخل كمية وتكلفة صحيحة")
                                return@Button
                            }
                            draft.add(
                                PurchaseDraftLine(
                                    selectedSupplier?.id,
                                    selectedSupplier?.name ?: "نقدي",
                                    itm.id, itm.name, q, c
                                )
                            )
                            lineQty = "1"
                        },
                        modifier = Modifier.height(52.dp)
                    ) { Text("＋ إضافة") }
                }

                // Draft lines
                if (draft.isNotEmpty()) {
                    HorizontalDivider()
                    draft.forEachIndexed { idx, line ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${idx + 1}. ${line.itemName} — ${line.supplierName}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text("${line.qty} × ${StoreRepository.fmt(line.cost)} = ${StoreRepository.fmtAmount(line.total, base)}", fontSize = 11.sp)
                            }
                            IconButton(onClick = { draft.removeAt(idx) }) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف", tint = RedDanger)
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("الإجمالي (${draft.size} بنود)", fontWeight = FontWeight.Bold)
                        Text(StoreRepository.fmtAmount(draftTotal, base), fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                    }
                }

                // Collapsible payment type matching ui.js patch
                val typeText = when (payType) { "cash" -> "نقد"; "partial" -> "جزئي"; else -> "آجل" }
                OutlinedButton(onClick = { payOpen = !payOpen }, modifier = Modifier.fillMaxWidth()) {
                    Text("💳 نوع الدفع: $typeText")
                }
                if (payOpen) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("credit" to "آجل", "cash" to "نقد", "partial" to "جزئي").forEach { (code, lbl) ->
                            FilterChip(
                                selected = payType == code,
                                onClick = {
                                    payType = code
                                    if (code == "credit") { fxLines.clear(); fxOpen = false; paidStr = "0" }
                                },
                                label = { Text(lbl) }
                            )
                        }
                    }
                    if (payType != "credit") {
                        OutlinedButton(onClick = { fxOpen = !fxOpen }, modifier = Modifier.fillMaxWidth()) {
                            Text("💱 الدفع بالعملات (${fxLines.size})")
                        }
                        if (fxOpen) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = CreamCardBg,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    YafaceDropdown(
                                        label = "العملة",
                                        items = store.currencies.filter { it.name != base },
                                        selected = selectedFxCurrency,
                                        itemLabel = { it.name },
                                        onSelect = { selectedFxCurrency = it; fxRateStr = it.rate.toString() }
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedTextField(
                                            value = fxUnitsStr, onValueChange = { fxUnitsStr = it.toEnglishDigits() },
                                            label = { Text("الكمية") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            modifier = Modifier.weight(1f), singleLine = true
                                        )
                                        OutlinedTextField(
                                            value = fxRateStr, onValueChange = { fxRateStr = it.toEnglishDigits() },
                                            label = { Text("سعر البيع") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            modifier = Modifier.weight(1f), singleLine = true
                                        )
                                    }
                                    Button(onClick = {
                                        val cur = selectedFxCurrency ?: return@Button
                                        val box = selectedBox ?: return@Button
                                        val u = fxUnitsStr.toDoubleOrNull() ?: 0.0
                                        val r = fxRateStr.toDoubleOrNull() ?: 0.0
                                        if (u <= 0.0 || r <= 0.0) {
                                            StoreRepository.showToast("أدخل كمية وسعر بيع صحيح")
                                            return@Button
                                        }
                                        val bal = StoreRepository.boxCurrencyBalance(store, box.id, cur.name)
                                        if (u > bal + 1e-9) {
                                            StoreRepository.showToast("رصيد ${cur.name} في الصندوق غير كافٍ ($bal)")
                                            return@Button
                                        }
                                        val lot = StoreRepository.currencyLotsFor(store, box.id, cur.name)
                                        val baseVal = round2(u * r)
                                        val costVal = round2(u * lot.rate)
                                        fxLines.add(FxPurchaseLine(cur.name, u, r, baseVal, costVal, round2(baseVal - costVal)))
                                        fxUnitsStr = ""
                                    }, modifier = Modifier.fillMaxWidth()) { Text("＋ إضافة دفعة عملة") }
                                    fxLines.forEachIndexed { idx, fx ->
                                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                "${fx.currency}: ${fx.units} × ${fx.saleRate} = ${StoreRepository.fmt(fx.baseValue)} (فرق: ${StoreRepository.fmt(fx.diff)})",
                                                fontSize = 11.sp, modifier = Modifier.weight(1f)
                                            )
                                            IconButton(onClick = { fxLines.removeAt(idx) }) {
                                                Icon(Icons.Default.Delete, contentDescription = "حذف", tint = RedDanger)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = if (payType == "cash") cashPaidInput.toString() else paidStr,
                                onValueChange = { paidStr = it.toEnglishDigits() },
                                readOnly = payType == "cash",
                                label = { Text("المدفوع نقداً") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f), singleLine = true
                            )
                            YafaceDropdown(
                                label = "الصندوق",
                                items = store.cashboxes,
                                selected = selectedBox,
                                itemLabel = { it.name },
                                onSelect = { selectedBox = it },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("المتبقي (دين للمورد): ${StoreRepository.fmt(dueAmount)}", fontSize = 12.sp, color = RedDanger)
                            Text("الحالة: $statusLabel", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { draft.clear(); fxLines.clear(); payType = "credit"; payOpen = false }, modifier = Modifier.weight(1f)) {
                        Text("تفريغ")
                    }
                    Button(
                        onClick = {
                            if (draft.isEmpty()) { StoreRepository.showToast("أضف صنفاً واحداً على الأقل"); return@Button }
                            val ref = "PUR-${System.currentTimeMillis().toString().takeLast(6)}"
                            val boxId = selectedBox?.id ?: store.cashboxes.firstOrNull()?.id ?: 1L
                            StoreRepository.update { st ->
                                val nowId = System.currentTimeMillis()
                                draft.forEachIndexed { idx, line ->
                                    val itm = st.items.find { it.id == line.itemId } ?: return@forEachIndexed
                                    itm.stock[selectedDayId] = round2((itm.stock[selectedDayId] ?: 0.0) + line.qty)
                                    itm.cost = line.cost
                                    itm.price = StoreRepository.calcSalePrice(line.cost, itm.margin)
                                    st.purchases.add(
                                        PurchaseItem(
                                            id = nowId + idx,
                                            date = date,
                                            ref = ref,
                                            itemId = line.itemId,
                                            wh = selectedDayId,
                                            qty = line.qty,
                                            cost = line.cost,
                                            total = line.total,
                                            supplierId = line.supplierId,
                                            boxId = boxId,
                                            invoiceTotal = draftTotal,
                                            paidAmount = totalPaid,
                                            dueAmount = dueAmount,
                                            remainingQty = line.qty
                                        )
                                    )
                                    StoreRepository.addMovement(st, "شراء", line.itemId, selectedDayId, line.qty, 0.0, ref)
                                }
                                // Post supplier debt
                                val supId = draft.firstOrNull()?.supplierId
                                if (supId != null && dueAmount > 0.0) {
                                    st.suppliers.find { it.id == supId }?.let { sup ->
                                        sup.balance = round2(sup.balance + dueAmount)
                                        sup.transactions.add(
                                            AccountTxn(ref, date, "فاتورة شراء", "مرجع $ref (إجمالي ${StoreRepository.fmt(draftTotal)}، مدفوع ${StoreRepository.fmt(totalPaid)})", dueAmount, 0.0, sup.balance, ref)
                                        )
                                    }
                                }
                                // Post cash payment
                                if (cashPaidInput > 0.0) {
                                    st.cash.add(CashTransaction(date, "صرف", "سداد مشتريات $ref", -cashPaidInput, boxId, base))
                                }
                                // Post FX payment lines
                                fxLines.forEach { fx ->
                                    st.cash.add(CashTransaction(date, "صرف", "دفع مشتريات $ref (${fx.currency})", -fx.costValue, boxId, fx.currency, units = -fx.units, rate = fx.saleRate, cost = fx.costValue))
                                    if (kotlin.math.abs(fx.diff) >= 0.01) {
                                        st.cash.add(CashTransaction(date, if (fx.diff >= 0) "فارق صرف ربح" else "فارق صرف خسارة", "مشتريات $ref", fx.diff, boxId, base))
                                    }
                                }
                            }
                            draft.clear(); fxLines.clear(); payType = "credit"; payOpen = false; fxOpen = false; paidStr = "0"
                            StoreRepository.showToast("تم حفظ فاتورة الشراء $ref")
                        },
                        modifier = Modifier.weight(1.5f),
                        colors = ButtonDefaults.buttonColors(containerColor = GreenSuccess)
                    ) { Text("حفظ فاتورة الشراء كاملة", fontWeight = FontWeight.Bold) }
                }
            }
        }

        // Collapsible purchase returns
        OutlinedButton(onClick = { returnsOpen = !returnsOpen }, modifier = Modifier.fillMaxWidth()) {
            Text("↩ مرتجع مشتريات (${store.purchaseReturns.size})")
        }
        if (returnsOpen) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("مرتجعات المشتريات", fontWeight = FontWeight.Bold)
                        Button(onClick = { showReturnDialog = true }) { Text("＋ مرتجع جديد") }
                    }
                    if (store.purchaseReturns.isEmpty()) {
                        Text("لا توجد مرتجعات مشتريات", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        store.purchaseReturns.reversed().forEach { r ->
                            Text("${r.id} | ${r.date} | ${r.supplier} | ${StoreRepository.fmtAmount(r.total, base)}", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }

    if (showReturnDialog) {
        var selectedPur by remember { mutableStateOf(store.purchases.lastOrNull()) }
        var qtyStr by remember { mutableStateOf("1") }
        AlertDialog(
            onDismissRequest = { showReturnDialog = false },
            title = { Text("مرتجع مشتريات") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (store.purchases.isEmpty()) Text("لا توجد فواتير شراء.")
                    else {
                        YafaceDropdown(
                            label = "السطر المراد إرجاعه",
                            items = store.purchases.reversed(),
                            selected = selectedPur,
                            itemLabel = { p -> "${p.ref} — ${store.items.find { it.id == p.itemId }?.name ?: ""} (${p.remainingQty})" },
                            onSelect = { selectedPur = it }
                        )
                        OutlinedTextField(value = qtyStr, onValueChange = { qtyStr = it.toEnglishDigits() }, label = { Text("الكمية المرتجعة") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    }
                }
            },
            confirmButton = {
                Button(enabled = selectedPur != null, onClick = {
                    val p = selectedPur ?: return@Button
                    val q = qtyStr.toDoubleOrNull() ?: 0.0
                    if (q <= 0.0 || q > p.remainingQty) {
                        StoreRepository.showToast("كمية غير صالحة")
                        return@Button
                    }
                    val total = round2(q * p.cost)
                    val retId = "PR-${System.currentTimeMillis().toString().takeLast(6)}"
                    StoreRepository.update { st ->
                        val target = st.purchases.find { it.id == p.id } ?: return@update
                        target.remainingQty = round2(target.remainingQty - q)
                        st.items.find { it.id == target.itemId }?.let { itm ->
                            itm.stock[target.wh] = round2(max(0.0, (itm.stock[target.wh] ?: 0.0) - q))
                        }
                        val supName = st.suppliers.find { it.id == target.supplierId }?.name ?: "نقدي"
                        st.purchaseReturns.add(PurchaseReturn(retId.toLongOrNull() ?: System.currentTimeMillis(), todayIso(), target.ref, supName, total, debtPart = total, cashPart = 0.0, items = mutableListOf(PurchaseReturnItem(target.itemId, q, target.cost))))
                        target.supplierId?.let { sid ->
                            st.suppliers.find { it.id == sid }?.let { sup ->
                                sup.balance = round2(sup.balance - total)
                                sup.transactions.add(AccountTxn(retId, todayIso(), "مرتجع مشتريات", target.ref, 0.0, total, sup.balance, retId))
                            }
                        }
                        StoreRepository.addMovement(st, "مرتجع شراء", target.itemId, target.wh, 0.0, q, retId)
                    }
                    showReturnDialog = false
                    StoreRepository.showToast("تم حفظ مرتجع المشتريات")
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showReturnDialog = false }) { Text("إلغاء") } }
        )
    }
}
