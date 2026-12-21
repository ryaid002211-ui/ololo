package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.*
import com.example.ui.*
import com.example.ui.theme.*
import kotlin.math.max

private sealed class DayLpState {
    data class PurchaseMenu(val p: PurchaseItem, val label: String) : DayLpState()
    data class PurchaseEdit(val p: PurchaseItem, val label: String) : DayLpState()
    data class PurchaseSupplier(val p: PurchaseItem) : DayLpState()
    data class PurchaseDeleteConfirm(val p: PurchaseItem, val label: String) : DayLpState()

    data class ExpenseMenu(val inv: ExpenseInvoice, val lineIdx: Int, val label: String) : DayLpState()
    data class ExpenseEdit(val inv: ExpenseInvoice, val lineIdx: Int, val label: String) : DayLpState()
    data class ExpenseOwner(val inv: ExpenseInvoice, val lineIdx: Int) : DayLpState()
    data class ExpenseDeleteConfirm(val inv: ExpenseInvoice, val lineIdx: Int, val label: String) : DayLpState()

    data class SaleMenu(val sale: SaleInvoice, val lineIdx: Int, val label: String) : DayLpState()
    data class SaleEdit(val sale: SaleInvoice, val lineIdx: Int, val label: String) : DayLpState()
    data class SaleDeleteConfirm(val sale: SaleInvoice, val lineIdx: Int, val label: String) : DayLpState()
}

private data class DistRowData(
    val sale: SaleInvoice,
    val lineIdx: Int,
    val itemName: String,
    val customerName: String,
    val qty: Double,
    val buyPerUnit: Double,
    val expPerUnit: Double,
    val total: Double
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DayDetailModal(
    dayId: Long,
    onDismiss: () -> Unit
) {
    val store by StoreRepository.store.collectAsState()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val base = store.settings.currency.ifBlank { "ريال يمني" }

    val dayTitle = StoreRepository.dayName(store, dayId)
    val dPurchases = store.purchases.filter { it.wh == dayId }
    val dExpenses = store.expenseInvoices.filter { it.dayId == dayId }
    val dExpenseRows = dExpenses.flatMap { inv ->
        inv.lines.mapIndexed { idx, line -> Triple(inv, idx, line) }
    }
    val dSales = store.sales.filter { it.warehouse == dayId }

    val boughtQty = dPurchases.sumOf { it.qty }
    val purTotal = round2(dPurchases.sumOf { it.total })
    val expTotal = round2(dExpenses.sumOf { it.total })
    val sharePerUnit = if (boughtQty > 0.0) expTotal / boughtQty else 0.0

    val distRows = remember(store, dayId, sharePerUnit) {
        dSales.flatMap { s ->
            s.items.mapIndexed { k, line ->
                var q = 0.0
                var v = 0.0
                line.lotAllocations.forEach { a ->
                    val p = store.purchases.find { it.id == a.purchaseId }
                    if (p != null) {
                        q += a.qty
                        v += a.qty * p.cost
                    }
                }
                val n = line.qty
                val buyUnit = if (n > 0.0) (v + max(0.0, n - q) * line.cost) / n else 0.0
                val rowTotal = (buyUnit + sharePerUnit) * n
                DistRowData(s, k, line.name, s.customer.ifBlank { "—" }, n, buyUnit, sharePerUnit, rowTotal)
            }
        }
    }
    val distQtySum = round2(distRows.sumOf { it.qty })
    val distTotalSum = round2(distRows.sumOf { it.total })

    var lpState by remember { mutableStateOf<DayLpState?>(null) }
    var highlightedKey by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(lpState) {
        if (lpState == null) highlightedKey = null
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .fillMaxHeight(0.92f),
            shape = RoundedCornerShape(18.dp),
            color = Color.White,
            shadowElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp)
            ) {
                // Header matching video 00:00
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = dayTitle,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            color = Color(0xFF172536),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "عدد فواتير الشراء: ${dPurchases.size} | عدد المخروجات: ${dExpenseRows.size}",
                            fontSize = 11.sp,
                            color = TextMutedLight
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 42.dp)
                            .clickable(onClick = onDismiss),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Box(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                            Text("إغلاق", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 42.dp)
                            .clickable {
                                val html = PrintHtmlTemplates.buildDayDetailHtml(store, dayId)
                                AndroidActions.printHtml(context, dayTitle, html, store.settings)
                            },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Box(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                            Text("🖨️ طباعة الكشف", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                Text(
                    text = "اضغط مطولاً على أي صف للتعديل أو تغيير الحساب أو المسح",
                    fontSize = 10.sp,
                    color = TextMutedLight
                )
                Spacer(Modifier.height(8.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // ===== SECTION 1: مشتريات اليوم =====
                    Text("مشتريات اليوم", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = Color(0xFF172536))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFDCE3EC)),
                        color = Color.White
                    ) {
                        Column {
                            val hScroll = rememberScrollState()
                            Column(modifier = Modifier.horizontalScroll(hScroll)) {
                                DayTableHeader(
                                    listOf("التاريخ" to 86.dp, "المورد" to 105.dp, "الصنف" to 115.dp, "الكمية" to 60.dp, "التكلفة" to 85.dp, "الإجمالي" to 96.dp)
                                )
                                if (dPurchases.isEmpty()) {
                                    Text(
                                        "لا توجد مشتريات في هذا اليوم",
                                        modifier = Modifier.padding(16.dp),
                                        color = TextMutedLight,
                                        fontSize = 12.sp
                                    )
                                } else {
                                    dPurchases.forEachIndexed { idx, p ->
                                        val rowKey = "p-${p.id}"
                                        val supName = store.suppliers.find { it.id == p.supplierId }?.name ?: "نقدي"
                                        val itemName = store.items.find { it.id == p.itemId }?.name ?: "—"
                                        val label = "$itemName (${StoreRepository.fmt(p.qty)})"
                                        val bg = when {
                                            highlightedKey == rowKey -> LpPressHighlight
                                            idx % 2 == 1 -> Color(0xFFF6F9FC)
                                            else -> Color.White
                                        }
                                        Row(
                                            modifier = Modifier
                                                .background(bg)
                                                .combinedClickable(
                                                    onClick = {},
                                                    onLongClick = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        highlightedKey = rowKey
                                                        lpState = DayLpState.PurchaseMenu(p, label)
                                                    }
                                                )
                                                .padding(vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            DayTableCell(formatDmySlash(p.date), 86.dp)
                                            DayTableCell(supName, 105.dp)
                                            DayTableCell(itemName, 115.dp, bold = true)
                                            DayTableCell(StoreRepository.fmt(p.qty), 60.dp)
                                            DayTableCell(StoreRepository.fmtAmount(p.cost, base), 85.dp)
                                            DayTableCell(StoreRepository.fmtAmount(p.total, base), 96.dp, bold = true)
                                        }
                                        HorizontalDivider(color = LineLight)
                                    }
                                }
                            }
                            DayTotalFooter("إجمالي مشتريات اليوم", StoreRepository.fmtAmount(purTotal, base))
                        }
                    }

                    // ===== SECTION 2: مخروجات اليوم =====
                    Text("مخروجات اليوم", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = Color(0xFF172536))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFDCE3EC)),
                        color = Color.White
                    ) {
                        Column {
                            val hScroll = rememberScrollState()
                            Column(modifier = Modifier.horizontalScroll(hScroll)) {
                                DayTableHeader(
                                    listOf("التاريخ" to 86.dp, "حساب المخروجات" to 120.dp, "نوع المصروف" to 110.dp, "البيان" to 110.dp, "المبلغ" to 100.dp)
                                )
                                if (dExpenseRows.isEmpty()) {
                                    Text(
                                        "لا توجد مخروجات في هذا اليوم",
                                        modifier = Modifier.padding(16.dp),
                                        color = TextMutedLight,
                                        fontSize = 12.sp
                                    )
                                } else {
                                    dExpenseRows.forEachIndexed { idx, (inv, lineIdx, line) ->
                                        val rowKey = "e-${inv.id}-$lineIdx"
                                        val label = "${line.ownerName} - ${line.category}"
                                        val bg = when {
                                            highlightedKey == rowKey -> LpPressHighlight
                                            idx % 2 == 1 -> Color(0xFFF6F9FC)
                                            else -> Color.White
                                        }
                                        Row(
                                            modifier = Modifier
                                                .background(bg)
                                                .combinedClickable(
                                                    onClick = {},
                                                    onLongClick = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        highlightedKey = rowKey
                                                        lpState = DayLpState.ExpenseMenu(inv, lineIdx, label)
                                                    }
                                                )
                                                .padding(vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            DayTableCell(formatDmySlash(inv.date), 86.dp)
                                            DayTableCell(line.ownerName.ifBlank { "—" }, 120.dp, bold = true)
                                            DayTableCell(line.category, 110.dp)
                                            DayTableCell(line.note.ifBlank { "—" }, 110.dp)
                                            DayTableCell(StoreRepository.fmtAmount(line.amount, base), 100.dp, bold = true)
                                        }
                                        HorizontalDivider(color = LineLight)
                                    }
                                }
                            }
                            DayTotalFooter("إجمالي مخروجات اليوم", StoreRepository.fmtAmount(expTotal, base))
                        }
                    }

                    // ===== SECTION 3: توزيع اليوم =====
                    Text("توزيع اليوم", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = Color(0xFF172536))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFDCE3EC)),
                        color = Color.White
                    ) {
                        Column {
                            val hScroll = rememberScrollState()
                            Column(modifier = Modifier.horizontalScroll(hScroll)) {
                                DayTableHeader(
                                    listOf(
                                        "اسم الصنف" to 115.dp,
                                        "البياع" to 105.dp,
                                        "الكمية" to 58.dp,
                                        "قيمة الشراء للحبة" to 96.dp,
                                        "قيمة الخرج للحبة" to 96.dp,
                                        "الإجمالي" to 105.dp
                                    )
                                )
                                if (distRows.isEmpty()) {
                                    Text(
                                        "لا يوجد توزيع في هذا اليوم",
                                        modifier = Modifier.padding(16.dp),
                                        color = TextMutedLight,
                                        fontSize = 12.sp
                                    )
                                } else {
                                    distRows.forEachIndexed { idx, r ->
                                        val rowKey = "s-${r.sale.id}-${r.lineIdx}"
                                        val label = "${r.itemName} - ${r.customerName}"
                                        val bg = when {
                                            highlightedKey == rowKey -> LpPressHighlight
                                            idx % 2 == 1 -> Color(0xFFF6F9FC)
                                            else -> Color.White
                                        }
                                        Row(
                                            modifier = Modifier
                                                .background(bg)
                                                .combinedClickable(
                                                    onClick = {},
                                                    onLongClick = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        highlightedKey = rowKey
                                                        lpState = DayLpState.SaleMenu(r.sale, r.lineIdx, label)
                                                    }
                                                )
                                                .padding(vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            DayTableCell(r.itemName, 115.dp, bold = true)
                                            DayTableCell(r.customerName, 105.dp)
                                            DayTableCell(StoreRepository.fmt(r.qty), 58.dp)
                                            DayTableCell(StoreRepository.fmtAmount(r.buyPerUnit, base), 96.dp)
                                            DayTableCell(StoreRepository.fmtAmount(r.expPerUnit, base), 96.dp)
                                            DayTableCell(StoreRepository.fmtAmount(r.total, base), 105.dp, bold = true)
                                        }
                                        HorizontalDivider(color = LineLight)
                                    }
                                }
                            }
                            DayTotalFooter("إجمالي التوزيع (${StoreRepository.fmt(distQtySum)} حبة)", StoreRepository.fmtAmount(distTotalSum, base))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
        }
    }

    // ===== Long-Press #lpBox Dialogs matching video 00:02-00:08 & ui.js =====
    when (val st = lpState) {
        is DayLpState.PurchaseMenu -> {
            LpBoxDialog(
                title = st.label,
                onDismiss = { lpState = null },
                buttons = listOf(
                    LpBoxButton("تعديل الشراء", "primary") { lpState = DayLpState.PurchaseEdit(st.p, st.label) },
                    LpBoxButton("تعديل الحساب", "primary") { lpState = DayLpState.PurchaseSupplier(st.p) },
                    LpBoxButton("مسح الشراء", "secondary") { lpState = DayLpState.PurchaseDeleteConfirm(st.p, st.label) }
                )
            )
        }
        is DayLpState.PurchaseEdit -> {
            var qStr by remember(st.p.id) { mutableStateOf(st.p.qty.toString()) }
            var cStr by remember(st.p.id) { mutableStateOf(st.p.cost.toString()) }
            LpBoxDialog(
                title = "تعديل: ${st.label}",
                onDismiss = { lpState = null },
                buttons = listOf(
                    LpBoxButton("حفظ التعديل", "green") {
                        val q = qStr.toDoubleOrNull() ?: 0.0
                        val c = cStr.toDoubleOrNull() ?: 0.0
                        val err = StoreRepository.changePurchase(st.p.id, q, c)
                        if (err != null) StoreRepository.showToast(err)
                        else {
                            StoreRepository.showToast("تم تعديل الشراء")
                            lpState = null
                        }
                    }
                )
            ) {
                OutlinedTextField(value = qStr, onValueChange = { qStr = it.toEnglishDigits() }, label = { Text("الكمية") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = cStr, onValueChange = { cStr = it.toEnglishDigits() }, label = { Text("التكلفة") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth(), singleLine = true)
            }
        }
        is DayLpState.PurchaseSupplier -> {
            var selectedSup by remember(st.p.id) {
                mutableStateOf(store.suppliers.find { it.id == st.p.supplierId } ?: store.suppliers.firstOrNull())
            }
            LpBoxDialog(
                title = "حساب المورد",
                onDismiss = { lpState = null },
                buttons = listOf(
                    LpBoxButton("حفظ الحساب", "green") {
                        val sup = selectedSup ?: run { StoreRepository.showToast("لا يوجد موردون"); return@LpBoxButton }
                        val err = StoreRepository.changePurchaseSupplier(st.p.id, sup.id)
                        if (err != null) StoreRepository.showToast(err)
                        else {
                            StoreRepository.showToast("تم تعديل حساب المورد")
                            lpState = null
                        }
                    }
                )
            ) {
                YafaceDropdown("المورد", store.suppliers, selectedSup, { it.name }, { selectedSup = it })
            }
        }
        is DayLpState.PurchaseDeleteConfirm -> {
            LpBoxDialog(
                title = "تأكيد مسح: ${st.label}",
                onDismiss = { lpState = null },
                buttons = listOf(
                    LpBoxButton("نعم، امسح", "danger") {
                        val err = StoreRepository.changePurchase(st.p.id, null, null)
                        if (err != null) StoreRepository.showToast(err)
                        else {
                            StoreRepository.showToast("تم مسح الشراء")
                            lpState = null
                        }
                    }
                )
            )
        }

        is DayLpState.ExpenseMenu -> {
            LpBoxDialog(
                title = st.label,
                onDismiss = { lpState = null },
                buttons = listOf(
                    LpBoxButton("تعديل المصروف", "primary") { lpState = DayLpState.ExpenseEdit(st.inv, st.lineIdx, st.label) },
                    LpBoxButton("تعديل الحساب", "primary") { lpState = DayLpState.ExpenseOwner(st.inv, st.lineIdx) },
                    LpBoxButton("مسح المصروف", "secondary") { lpState = DayLpState.ExpenseDeleteConfirm(st.inv, st.lineIdx, st.label) }
                )
            )
        }
        is DayLpState.ExpenseEdit -> {
            val line = st.inv.lines.getOrNull(st.lineIdx)
            var aStr by remember(st.inv.id, st.lineIdx) { mutableStateOf(line?.amount?.toString() ?: "") }
            LpBoxDialog(
                title = "تعديل: ${st.label}",
                onDismiss = { lpState = null },
                buttons = listOf(
                    LpBoxButton("حفظ التعديل", "green") {
                        val a = aStr.toDoubleOrNull() ?: 0.0
                        val err = StoreRepository.changeExpenseLine(st.inv.id, st.lineIdx, a)
                        if (err != null) StoreRepository.showToast(err)
                        else {
                            StoreRepository.showToast("تم تعديل المصروف")
                            lpState = null
                        }
                    }
                )
            ) {
                OutlinedTextField(value = aStr, onValueChange = { aStr = it.toEnglishDigits() }, label = { Text("المبلغ") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth(), singleLine = true)
            }
        }
        is DayLpState.ExpenseOwner -> {
            val line = st.inv.lines.getOrNull(st.lineIdx)
            val expTypes = store.expenseAccounts.filter { it.fixed == null }
            var selectedOwner by remember(st.inv.id, st.lineIdx) {
                mutableStateOf(store.expenseOwners.find { it.id == line?.ownerId } ?: store.expenseOwners.firstOrNull())
            }
            var selectedType by remember(st.inv.id, st.lineIdx) {
                mutableStateOf(expTypes.find { it.id == line?.accountId } ?: expTypes.firstOrNull())
            }
            LpBoxDialog(
                title = "حساب المصروف",
                onDismiss = { lpState = null },
                buttons = listOf(
                    LpBoxButton("حفظ الحساب", "green") {
                        val o = selectedOwner ?: return@LpBoxButton
                        val t = selectedType ?: return@LpBoxButton
                        StoreRepository.changeExpenseOwner(st.inv.id, st.lineIdx, o.id, t.id)
                        StoreRepository.showToast("تم تعديل الحساب")
                        lpState = null
                    }
                )
            ) {
                YafaceDropdown("حساب المخروجات", store.expenseOwners, selectedOwner, { it.name }, { selectedOwner = it })
                YafaceDropdown("نوع المصروف", expTypes, selectedType, { it.name }, { selectedType = it })
            }
        }
        is DayLpState.ExpenseDeleteConfirm -> {
            LpBoxDialog(
                title = "تأكيد مسح: ${st.label}",
                onDismiss = { lpState = null },
                buttons = listOf(
                    LpBoxButton("نعم، امسح", "danger") {
                        val err = StoreRepository.changeExpenseLine(st.inv.id, st.lineIdx, null)
                        if (err != null) StoreRepository.showToast(err)
                        else {
                            StoreRepository.showToast("تم مسح المصروف")
                            lpState = null
                        }
                    }
                )
            )
        }

        is DayLpState.SaleMenu -> {
            LpBoxDialog(
                title = st.label,
                onDismiss = { lpState = null },
                buttons = listOf(
                    LpBoxButton("تنقيص أو زيادة الكمية", "primary") { lpState = DayLpState.SaleEdit(st.sale, st.lineIdx, st.label) },
                    LpBoxButton("إزالة التوزيع", "secondary") { lpState = DayLpState.SaleDeleteConfirm(st.sale, st.lineIdx, st.label) }
                )
            )
        }
        is DayLpState.SaleEdit -> {
            val line = st.sale.items.getOrNull(st.lineIdx)
            var qStr by remember(st.sale.id, st.lineIdx) { mutableStateOf(line?.qty?.toString() ?: "") }
            LpBoxDialog(
                title = "الكمية: ${st.label}",
                onDismiss = { lpState = null },
                buttons = listOf(
                    LpBoxButton("حفظ الكمية", "green") {
                        val q = qStr.toDoubleOrNull() ?: 0.0
                        val err = StoreRepository.changeSaleLine(st.sale.id, st.lineIdx, q)
                        if (err != null) StoreRepository.showToast(err)
                        else {
                            StoreRepository.showToast("تم تعديل التوزيع")
                            lpState = null
                        }
                    }
                )
            ) {
                OutlinedTextField(value = qStr, onValueChange = { qStr = it.toEnglishDigits() }, label = { Text("الكمية") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth(), singleLine = true)
            }
        }
        is DayLpState.SaleDeleteConfirm -> {
            LpBoxDialog(
                title = "تأكيد إزالة: ${st.label}",
                onDismiss = { lpState = null },
                buttons = listOf(
                    LpBoxButton("نعم، أزل", "danger") {
                        val err = StoreRepository.changeSaleLine(st.sale.id, st.lineIdx, null)
                        if (err != null) StoreRepository.showToast(err)
                        else {
                            StoreRepository.showToast("تمت إزالة التوزيع")
                            lpState = null
                        }
                    }
                )
            )
        }
        null -> {}
    }
}

@Composable
fun WarehouseItemsModal(dayId: Long, onDismiss: () -> Unit) {
    val store by StoreRepository.store.collectAsState()
    val context = LocalContext.current
    val base = store.settings.currency.ifBlank { "ريال يمني" }
    val dayTitle = StoreRepository.dayName(store, dayId)
    var search by remember { mutableStateOf("") }

    data class WhItemRow(val name: String, val farmer: String, val qty: Double, val cost: Double, val share: Double)

    val rows = remember(store, dayId, search) {
        val dayPurch = store.purchases.filter { it.wh == dayId }
        val dayExp = store.expenseInvoices.filter { it.dayId == dayId }.sumOf { it.total }
        val dayQty = dayPurch.sumOf { it.qty }
        val share = if (dayQty > 0.0) dayExp / dayQty else 0.0
        val map = linkedMapOf<String, WhItemRow>()
        dayPurch.forEach { p ->
            val k = "${p.itemId}|${p.supplierId ?: 0L}|${p.cost}"
            val cur = map[k]
            if (cur == null) {
                map[k] = WhItemRow(
                    name = store.items.find { it.id == p.itemId }?.name ?: "—",
                    farmer = store.suppliers.find { it.id == p.supplierId }?.name ?: "—",
                    qty = p.qty,
                    cost = p.cost,
                    share = share
                )
            } else {
                map[k] = cur.copy(qty = cur.qty + p.qty)
            }
        }
        val q = search.trim().lowercase()
        map.values.filter { q.isBlank() || it.name.lowercase().contains(q) || it.farmer.lowercase().contains(q) }
    }
    val totalQty = round2(rows.sumOf { it.qty })

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.95f).heightIn(max = 680.dp),
            shape = RoundedCornerShape(18.dp),
            color = Color.White,
            shadowElevation = 10.dp
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("أصناف $dayTitle", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = {
                        val html = PrintHtmlTemplates.buildWarehouseItemsHtml(
                            store = store,
                            dayId = dayId,
                            items = rows.map { Triple(it.name, it.farmer, Triple(it.qty, it.cost, it.share)) }
                        )
                        AndroidActions.printHtml(context, "أصناف $dayTitle", html, store.settings)
                    }) { Text("🖨️ طباعة") }
                    TextButton(onClick = onDismiss) { Text("إغلاق") }
                }
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it.toEnglishDigits() },
                    label = { Text("بحث باسم الصنف أو الرعوي") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Text(
                    "عدد البنود: ${rows.size} | إجمالي الكميات: ${StoreRepository.fmt(totalQty)}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Surface(shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, Color(0xFFDCE3EC))) {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState()).horizontalScroll(rememberScrollState())) {
                        DayTableHeader(
                            listOf(
                                "اسم الصنف" to 115.dp,
                                "اسم الرعوي" to 105.dp,
                                "الكمية" to 60.dp,
                                "قيمة الشراء للحبة" to 96.dp,
                                "قيمة الخرج للحبة" to 96.dp,
                                "الإجمالي للحبة" to 96.dp
                            )
                        )
                        if (rows.isEmpty()) {
                            Text("لا توجد مشتريات في هذا اليوم", modifier = Modifier.padding(16.dp), color = TextMutedLight, fontSize = 12.sp)
                        } else {
                            rows.forEachIndexed { idx, r ->
                                Row(
                                    modifier = Modifier
                                        .background(if (idx % 2 == 1) Color(0xFFF6F9FC) else Color.White)
                                        .padding(vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    DayTableCell(r.name, 115.dp, bold = true)
                                    DayTableCell(r.farmer, 105.dp)
                                    DayTableCell(StoreRepository.fmt(r.qty), 60.dp, bold = true)
                                    DayTableCell(StoreRepository.fmtAmount(r.cost, base), 96.dp)
                                    DayTableCell(StoreRepository.fmtAmount(r.share, base), 96.dp)
                                    DayTableCell(StoreRepository.fmtAmount(r.cost + r.share, base), 96.dp, bold = true)
                                }
                                HorizontalDivider(color = LineLight)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayTableHeader(columns: List<Pair<String, Dp>>) {
    Row(
        modifier = Modifier.background(Color(0xFFF2F6FA)).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        columns.forEach { (label, w) ->
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF40566C),
                textAlign = TextAlign.Center,
                modifier = Modifier.width(w).padding(horizontal = 4.dp)
            )
        }
    }
}

@Composable
private fun DayTableCell(text: String, width: Dp, bold: Boolean = false) {
    Text(
        text = text,
        fontSize = 11.sp,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        color = Color(0xFF1E293B),
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.width(width).padding(horizontal = 4.dp)
    )
}

@Composable
private fun DayTotalFooter(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFF0F4F9))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = Color(0xFF172536))
        Text(value, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = Color(0xFF172536))
    }
}
