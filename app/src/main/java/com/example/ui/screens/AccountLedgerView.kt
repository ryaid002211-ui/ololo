package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.*
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AccountLedgerView(
    kind: String,
    account: Account,
    pageTitle: String,
    onBack: () -> Unit,
    onOpenRemit: (String) -> Unit,
    onOpenTransferBetween: (String) -> Unit,
    onOpenEditAccount: (Account) -> Unit,
    onOpenAddTxn: (String) -> Unit, // "debit" or "credit"
    onOpenRentDistribute: () -> Unit
) {
    val store by StoreRepository.store.collectAsState()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    val currencies = store.currencies.ifEmpty { listOf(CurrencyItem(store.settings.currency.ifBlank { "ريال يمني" }, 1.0)) }
    var selectedCurIdx by remember { mutableIntStateOf(0) }
    val cur = currencies.getOrElse(selectedCurIdx) { currencies.first() }
    val curRate = if (cur.rate > 0.0) cur.rate else 1.0
    val fmtAmt: (Double) -> String = { v -> StoreRepository.fmtAmount(v / curRate, cur.name) }

    var sortField by remember { mutableStateOf("date") } // "date", "amount", "type"
    var sortDir by remember { mutableStateOf("desc") } // "desc", "asc"
    var period by remember { mutableStateOf("all") } // "all", "month", "year"
    var periodOffset by remember { mutableIntStateOf(0) }
    var showCarryPrior by remember { mutableStateOf(false) }

    var showManageCurrencies by remember { mutableStateOf(false) }
    var showAddSheet by remember { mutableStateOf(false) }
    var selectedIndices by remember { mutableStateOf(setOf<Int>()) }
    var longPressedTxnIdx by remember { mutableStateOf<Int?>(null) }
    var editTxnIdx by remember { mutableStateOf<Int?>(null) }
    var deleteConfirmIndices by remember { mutableStateOf<Set<Int>?>(null) }
    var transferTargetRequest by remember { mutableStateOf<Pair<String, Set<Int>>?>(null) } // "move"/"copy" to indices

    val typeLabelOf: (AccountTxn) -> String = { t ->
        val raw = t.type.ifBlank { if (t.credit > 0.0) "تسديد" else "مديونية" }
        when {
            kind == "customer" && (raw == "حوالات المبيعات" || t.kind == "sales") -> "لكم"
            kind != "customer" && (raw == "فاتورة شراء" || raw == "مديونية" || raw == "إضافة مبلغ" || raw == "فاتورة مصروفات") -> "لكم"
            kind != "customer" && raw == "تسديد" -> "عليكم"
            else -> raw
        }
    }
    val amtOf: (AccountTxn) -> Double = { t ->
        if (t.type == "فاتورة شراء" || t.type == "فاتورة بيع") t.debit else abs(t.debit - t.credit)
    }

    val periodRange = remember(period, periodOffset) {
        if (period == "all") null
        else {
            val cal = Calendar.getInstance()
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            if (period == "month") {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.add(Calendar.MONTH, periodOffset)
                val start = sdf.format(cal.time)
                val lbl = SimpleDateFormat("yyyy-MM", Locale.US).format(cal.time)
                cal.add(Calendar.MONTH, 1)
                val end = sdf.format(cal.time)
                Triple(start, end, lbl)
            } else {
                cal.add(Calendar.YEAR, periodOffset)
                val y = cal.get(Calendar.YEAR)
                Triple("$y-01-01", "${y + 1}-01-01", "$y")
            }
        }
    }

    val allTxns = account.transactions
    val totalNet = remember(allTxns) { allTxns.sumOf { it.debit - it.credit } }
    val opening = remember(account.balance, totalNet) { account.balance - totalNet }

    val filteredRows = remember(allTxns, periodRange, sortField, sortDir) {
        val base = allTxns.mapIndexed { idx, t -> idx to t }.filter { (_, t) ->
            periodRange == null || (t.date >= periodRange.first && t.date < periodRange.second)
        }
        val sign = if (sortDir == "asc") 1 else -1
        base.sortedWith { a, b ->
            val cmp = when (sortField) {
                "amount" -> amtOf(a.second).compareTo(amtOf(b.second))
                "type" -> typeLabelOf(a.second).compareTo(typeLabelOf(b.second))
                else -> a.second.date.compareTo(b.second.date)
            }
            (if (cmp != 0) cmp else a.first.compareTo(b.first)) * sign
        }
    }

    val priorBalance = remember(allTxns, opening, periodRange, showCarryPrior) {
        if (periodRange != null && showCarryPrior) {
            opening + allTxns.filter { it.date < periodRange.first }.sumOf { it.debit - it.credit }
        } else null
    }

    val sumDebit = remember(filteredRows) { filteredRows.sumOf { it.second.debit } }
    val sumCredit = remember(filteredRows) { filteredRows.sumOf { it.second.credit } }
    val isVerified = account.verifiedAt.isNotBlank()

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // ===== Top Header unified with active app theme =====
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primary.darken(0.72f),
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Right side in RTL: Back button + Account name
                    LedgerHeaderIconBtn(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        desc = "رجوع",
                        onClick = onBack,
                        filledGold = true
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = account.name,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 17.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isVerified) {
                            Text("✓ مصادق ${formatDmyDash(account.verifiedAt)}", color = LedgerBottomGreen, fontSize = 10.sp)
                        }
                    }
                    // Left side in RTL: 5 gold-bordered icon buttons
                    LedgerHeaderIconBtn(Icons.Default.Edit, "تعديل الحساب") {
                        onOpenEditAccount(account)
                    }
                    LedgerHeaderIconBtn(
                        icon = Icons.Default.Check,
                        desc = "مصادقة الحساب",
                        activeBg = if (isVerified) LedgerVerifiedGreen else null
                    ) {
                        val v = StoreRepository.toggleAccountVerified(kind, account.id)
                        StoreRepository.showToast(if (v) "تمت مصادقة الحساب" else "تم إلغاء المصادقة")
                    }
                    LedgerHeaderIconBtn(Icons.Default.Print, "طباعة الكشف") {
                        val html = PrintHtmlTemplates.buildAccountLedgerHtml(
                            store = store,
                            account = account,
                            transactions = filteredRows.map { it.second },
                            currencyName = cur.name,
                            currencyRate = curRate,
                            title = "كشف حساب"
                        )
                        AndroidActions.printHtml(context, "كشف حساب ${account.name}", html, store.settings)
                    }
                    LedgerHeaderIconBtn(Icons.Default.SwapHoriz, "تحويل") {
                        val prefix = when (kind) {
                            "customer" -> "cus"
                            "supplier" -> "sup"
                            "expenseOwner" -> "eo"
                            else -> "ro"
                        }
                        onOpenTransferBetween("$prefix:${account.id}")
                    }
                    LedgerHeaderIconBtn(Icons.Default.CurrencyExchange, "حوالة / صرف") {
                        onOpenRemit(if (kind == "expenseOwner") "expense" else kind)
                    }
                }
            }

            // ===== Filter Cards + Tabular Ledger =====
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 148.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Card 1: Currency + إدارة العملات
                item {
                    LedgerFilterCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CompactDropdownBox(
                                selectedLabel = cur.name,
                                items = currencies.mapIndexed { i, c -> i to c.name },
                                onSelect = { selectedCurIdx = it.first },
                                borderColor = MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 42.dp)
                                    .clickable { showManageCurrencies = true },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Box(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                                    Text("إدارة العملات", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                }
                            }
                        }
                    }
                }

                // Card 2: ترتيب حسب + تنازلي / تصاعدي
                item {
                    LedgerFilterCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("ترتيب حسب:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            val sortOptions = listOf("date" to "التاريخ", "amount" to "المبلغ", "type" to "النوع")
                            CompactDropdownBox(
                                selectedLabel = sortOptions.find { it.first == sortField }?.second ?: "التاريخ",
                                items = sortOptions,
                                onSelect = { sortField = it.first },
                                borderColor = MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier.weight(1f)
                            )
                            LedgerToggleChip("تنازلي", sortDir == "desc") { sortDir = "desc" }
                            LedgerToggleChip("تصاعدي", sortDir == "asc") { sortDir = "asc" }
                        }
                    }
                }

                // Card 3: رصيد سابق checkbox + الكل / شهري / سنوي
                item {
                    LedgerFilterCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { showCarryPrior = !showCarryPrior }
                            ) {
                                Checkbox(
                                    checked = showCarryPrior,
                                    onCheckedChange = { showCarryPrior = it },
                                    colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary),
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("رصيد سابق", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                            }
                            Spacer(Modifier.weight(1f))
                            LedgerToggleChip("سنوي", period == "year") { period = "year"; periodOffset = 0 }
                            LedgerToggleChip("شهري", period == "month") { period = "month"; periodOffset = 0 }
                            LedgerToggleChip("الكل", period == "all") { period = "all"; periodOffset = 0 }
                        }
                        if (periodRange != null) {
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                TextButton(onClick = { periodOffset -= 1 }) { Text("السابق ›") }
                                Text(periodRange.third, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                                TextButton(onClick = { periodOffset += 1 }) { Text("‹ التالي") }
                            }
                        }
                    }
                }

                // Selection bulk bar if any rows are selected
                if (selectedIndices.isNotEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = LedgerPriorBg,
                            border = BorderStroke(1.dp, Color(0xFFD9A441))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("محدد: ${selectedIndices.size}", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = Color(0xFF5A3500))
                                Spacer(Modifier.weight(1f))
                                TextButton(onClick = { selectedIndices = filteredRows.map { it.first }.toSet() }) { Text("الكل", fontSize = 11.sp) }
                                TextButton(onClick = { transferTargetRequest = "move" to selectedIndices }) { Text("نقل", fontSize = 11.sp) }
                                TextButton(onClick = { transferTargetRequest = "copy" to selectedIndices }) { Text("نسخ", fontSize = 11.sp) }
                                TextButton(onClick = { deleteConfirmIndices = selectedIndices }) { Text("حذف", fontSize = 11.sp, color = RedDanger) }
                                TextButton(onClick = { selectedIndices = emptySet() }) { Text("إلغاء", fontSize = 11.sp) }
                            }
                        }
                    }
                }

                // Tabular Ledger matching screenshot 3996d166
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 2.dp
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // Header row unified with active app theme
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.primary)
                                    .padding(vertical = 10.dp, horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LedgerHeaderCell("النوع", Modifier.weight(0.20f))
                                LedgerHeaderCell("المبلغ", Modifier.weight(0.20f))
                                LedgerHeaderCell("التفصيل", Modifier.weight(0.38f))
                                LedgerHeaderCell("الرصيد التراكمي", Modifier.weight(0.22f))
                            }

                            if (priorBalance != null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(LedgerPriorBg)
                                        .padding(vertical = 10.dp, horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("رصيد سابق", fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(0.20f))
                                    Spacer(Modifier.weight(0.58f))
                                    Text(fmtAmt(priorBalance), fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(0.22f))
                                }
                                HorizontalDivider(color = Color(0xFFE6ECF2))
                            }

                            if (filteredRows.isEmpty()) {
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(28.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("لا توجد معاملات مسجلة في هذه الفترة", color = TextMutedLight, fontSize = 13.sp)
                                }
                            } else {
                                filteredRows.forEachIndexed { visualIdx, (origIdx, t) ->
                                    val isSelected = origIdx in selectedIndices
                                    val rowBg = when {
                                        isSelected -> LpRowSelectedBg
                                        visualIdx % 2 == 1 -> Color(0xFFF6F9FC)
                                        else -> Color.White
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(rowBg)
                                            .combinedClickable(
                                                onClick = {
                                                    if (selectedIndices.isNotEmpty()) {
                                                        selectedIndices = if (isSelected) selectedIndices - origIdx else selectedIndices + origIdx
                                                    }
                                                },
                                                onLongClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    longPressedTxnIdx = origIdx
                                                }
                                            )
                                            .padding(vertical = 10.dp, horizontal = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(0.20f),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = typeLabelOf(t),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF1E293B),
                                                textAlign = TextAlign.Center
                                            )
                                            Text(
                                                text = formatDmyDash(t.date),
                                                fontSize = 10.sp,
                                                color = Color(0xFF8792A1),
                                                textAlign = TextAlign.Center,
                                                maxLines = 1
                                            )
                                        }
                                        Text(
                                            text = fmtAmt(amtOf(t)),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF1E293B),
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.weight(0.20f).padding(horizontal = 2.dp)
                                        )
                                        Text(
                                            text = t.note.ifBlank { t.ref.ifBlank { "—" } },
                                            fontSize = 11.sp,
                                            color = Color(0xFF334155),
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.weight(0.38f).padding(horizontal = 3.dp)
                                        )
                                        Text(
                                            text = fmtAmt(t.balance),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF1E293B),
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.weight(0.22f).padding(horizontal = 2.dp)
                                        )
                                    }
                                    if (visualIdx < filteredRows.lastIndex) {
                                        HorizontalDivider(color = Color(0xFFE7ECF2))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // ===== Floating Blue '+' FAB (bottom-left in RTL) =====
        if (kind == "rentOwner") {
            ExtendedFloatingActionButton(
                onClick = onOpenRentDistribute,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 70.dp)
                    .navigationBarsPadding(),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                shape = RoundedCornerShape(999.dp)
            ) {
                Text("＋ معاملة خرج", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        } else {
            FloatingActionButton(
                onClick = { showAddSheet = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 70.dp)
                    .navigationBarsPadding(),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "معاملة جديدة", modifier = Modifier.size(28.dp))
            }
        }

        // ===== Sticky Bottom Summary Bar unified with active app theme =====
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            color = MaterialTheme.colorScheme.primary.darken(0.72f),
            shadowElevation = 8.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "لكم: ${fmtAmt(sumDebit)}",
                    color = LedgerBottomRed,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "عليكم: ${fmtAmt(sumCredit)}",
                    color = LedgerBottomGreen,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "الرصيد: ${fmtAmt(account.balance)}",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    // ===== Long-Press Action Sheet for Ledger Transaction Row =====
    longPressedTxnIdx?.let { idx ->
        val txn = account.transactions.getOrNull(idx)
        if (txn != null) {
            val title = "${typeLabelOf(txn)} — ${fmtAmt(amtOf(txn))}"
            LongPressSheetDialog(
                title = title,
                items = listOf(
                    LpSheetItem("🖨️", "طباعة سند المعاملة") {
                        val html = PrintHtmlTemplates.buildTxnVoucherHtml(
                            store = store,
                            accountName = account.name,
                            typeLabel = typeLabelOf(txn),
                            amountText = fmtAmt(amtOf(txn)),
                            noteText = txn.note.ifBlank { txn.ref },
                            dateText = formatDmyDash(txn.date),
                            balanceAfterText = fmtAmt(txn.balance)
                        )
                        AndroidActions.printHtml(context, "سند معاملة — ${account.name}", html, store.settings)
                    },
                    LpSheetItem("✏️", "تعديل المعاملة") { editTxnIdx = idx },
                    LpSheetItem("☑️", "تحديد المعاملة") { selectedIndices = selectedIndices + idx },
                    LpSheetItem("▣", "تحديد الكل في الحساب الحالي") { selectedIndices = filteredRows.map { it.first }.toSet() },
                    LpSheetItem("📂", "نقل المعاملة إلى حساب آخر") { transferTargetRequest = "move" to setOf(idx) },
                    LpSheetItem("⎘", "نسخ المعاملة إلى حساب آخر") { transferTargetRequest = "copy" to setOf(idx) },
                    LpSheetItem("🗑️", "حذف المعاملة", danger = true) { deleteConfirmIndices = setOf(idx) }
                ),
                onDismiss = { longPressedTxnIdx = null }
            )
        }
    }

    if (showAddSheet) {
        LongPressSheetDialog(
            title = "معاملة جديدة",
            items = listOf(
                LpSheetItem("＋", "مديونية") { onOpenAddTxn("debit") },
                LpSheetItem("💵", "تسديد") { onOpenAddTxn("credit") }
            ),
            onDismiss = { showAddSheet = false }
        )
    }

    editTxnIdx?.let { idx ->
        val txn = account.transactions.getOrNull(idx)
        if (txn != null) {
            var dateStr by remember(idx) { mutableStateOf(txn.date) }
            var noteStr by remember(idx) { mutableStateOf(txn.note) }
            AlertDialog(
                onDismissRequest = { editTxnIdx = null },
                title = { Text("تعديل المعاملة (التاريخ والبيان)") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        VoucherDatePickerField(
                            label = "التاريخ",
                            dateIso = dateStr,
                            onDateSelected = { dateStr = it },
                            useCreamStyle = false,
                            testTag = "edit_txn_date"
                        )
                        OutlinedTextField(value = noteStr, onValueChange = { noteStr = it.toEnglishDigits() }, label = { Text("البيان") })
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        val err = StoreRepository.editAccountTxn(kind, account.id, idx, dateStr, noteStr)
                        if (err != null) StoreRepository.showToast(err)
                        else {
                            editTxnIdx = null
                            StoreRepository.showToast("تم تعديل المعاملة")
                        }
                    }) { Text("حفظ التعديل") }
                },
                dismissButton = { TextButton(onClick = { editTxnIdx = null }) { Text("إلغاء") } }
            )
        }
    }

    deleteConfirmIndices?.let { indices ->
        AlertDialog(
            onDismissRequest = { deleteConfirmIndices = null },
            title = { Text("تأكيد الحذف") },
            text = { Text(if (indices.size == 1) "حذف هذه المعاملة؟" else "حذف ${indices.size} معاملة؟") },
            confirmButton = {
                Button(
                    onClick = {
                        StoreRepository.deleteAccountTxns(kind, account.id, indices)
                        selectedIndices = emptySet()
                        deleteConfirmIndices = null
                        StoreRepository.showToast("تم حذف المعاملة")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedDanger)
                ) { Text("حذف") }
            },
            dismissButton = { TextButton(onClick = { deleteConfirmIndices = null }) { Text("إلغاء") } }
        )
    }

    transferTargetRequest?.let { (op, indices) ->
        val others = StoreRepository.accountList(store, kind).filter { it.id != account.id }
        if (others.isEmpty()) {
            StoreRepository.showToast("لا توجد حسابات أخرى")
            transferTargetRequest = null
        } else {
            LongPressSheetDialog(
                title = if (op == "copy") "نسخ إلى حساب" else "نقل إلى حساب",
                items = others.map { target ->
                    LpSheetItem("👤", target.name) {
                        StoreRepository.transferAccountTxns(kind, account.id, target.id, indices, isCopy = op == "copy")
                        selectedIndices = emptySet()
                        StoreRepository.showToast(if (op == "copy") "تم نسخ المعاملة" else "تم نقل المعاملة")
                    }
                },
                onDismiss = { transferTargetRequest = null }
            )
        }
    }

    if (showManageCurrencies) {
        var newName by remember { mutableStateOf("") }
        var newRate by remember { mutableStateOf("1") }
        AlertDialog(
            onDismissRequest = { showManageCurrencies = false },
            title = { Text("إدارة العملات") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    store.currencies.forEach { c ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(c.name, fontWeight = FontWeight.Bold)
                            Text("السعر: ${StoreRepository.fmt(c.rate)}", color = TextMutedLight, fontSize = 12.sp)
                        }
                    }
                    HorizontalDivider()
                    OutlinedTextField(value = newName, onValueChange = { newName = it.toEnglishDigits() }, label = { Text("اسم العملة") }, singleLine = true)
                    OutlinedTextField(value = newRate, onValueChange = { newRate = it.toEnglishDigits() }, label = { Text("سعر الصرف") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val r = newRate.toDoubleOrNull() ?: 0.0
                    if (newName.isNotBlank() && r > 0.0) {
                        StoreRepository.update { st ->
                            val existing = st.currencies.find { it.name == newName.trim() }
                            if (existing != null) existing.rate = r
                            else st.currencies.add(CurrencyItem(newName.trim(), r))
                        }
                        newName = ""; newRate = "1"
                        StoreRepository.showToast("تم حفظ العملة")
                    }
                }) { Text("إضافة / تحديث") }
            },
            dismissButton = { TextButton(onClick = { showManageCurrencies = false }) { Text("إغلاق") } }
        )
    }
}

@Composable
private fun LedgerHeaderIconBtn(
    icon: ImageVector,
    desc: String,
    filledGold: Boolean = false,
    activeBg: Color? = null,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = activeBg ?: if (filledGold) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, activeBg ?: Color.White.copy(alpha = 0.35f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = desc,
                tint = Color.White,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun LedgerFilterCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
        content = { Column(modifier = Modifier.padding(10.dp), content = content) }
    )
}

@Composable
private fun LedgerToggleChip(label: String, active: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
    ) {
        Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp), contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (active) Color.White else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun LedgerHeaderCell(text: String, modifier: Modifier) {
    Text(
        text = text,
        color = Color.White,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 12.sp,
        textAlign = TextAlign.Center,
        maxLines = 1,
        modifier = modifier
    )
}

@Composable
fun <T> CompactDropdownBox(
    selectedLabel: String,
    items: List<T>,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    labelOf: (T) -> String = { if (it is Pair<*, *>) it.second.toString() else it.toString() },
    borderColor: Color = Color(0xFFCBD5E1)
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 42.dp)
                .clickable(enabled = items.isNotEmpty()) { expanded = true },
            shape = RoundedCornerShape(10.dp),
            color = Color.White,
            border = BorderStroke(1.dp, borderColor)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = selectedLabel,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF1E293B),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = Color(0xFF475569), modifier = Modifier.size(20.dp))
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            items.forEach { item ->
                DropdownMenuItem(
                    text = { Text(labelOf(item)) },
                    onClick = { onSelect(item); expanded = false }
                )
            }
        }
    }
}
