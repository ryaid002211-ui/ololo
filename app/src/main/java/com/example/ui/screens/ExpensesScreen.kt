package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.AndroidActions
import com.example.ui.DayGroupAndDaySelector
import com.example.ui.EmptyPlaceholder
import com.example.ui.GoldBorderCard
import com.example.ui.LpBoxButton
import com.example.ui.LpBoxDialog
import com.example.ui.PrintHtmlBusinessTemplates
import com.example.ui.SummaryStatCard
import com.example.ui.YafaceDropdown
import com.example.ui.theme.GreenSuccess
import com.example.ui.theme.LpPressHighlight
import com.example.ui.theme.RedDanger

@Composable
fun ExpenseInvoiceScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val store by StoreRepository.store.collectAsState()
    val base = store.settings.currency
    val selectableTypes = store.expenseAccounts.filter { it.fixed == null }

    var date by remember { mutableStateOf(todayIso()) }
    var selectedDayId by remember { mutableStateOf(store.warehouses.firstOrNull()?.id ?: 1L) }
    var selectedType by remember { mutableStateOf(selectableTypes.firstOrNull()) }
    var selectedOwner by remember { mutableStateOf(store.expenseOwners.firstOrNull()) }
    var note by remember { mutableStateOf("") }
    var amountStr by remember { mutableStateOf("") }
    val draft = remember { mutableStateListOf<ExpenseInvoiceLine>() }

    val draftTotal = round2(draft.sumOf { it.amount })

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
                    label = "تاريخ الفاتورة",
                    dateIso = date,
                    onDateSelected = { date = it },
                    useCreamStyle = false,
                    testTag = "expense_invoice_date"
                )
                DayGroupAndDaySelector(store.dayGroups, store.warehouses, selectedDayId, { selectedDayId = it })
                HorizontalDivider()

                if (store.expenseOwners.isEmpty()) {
                    Text(
                        "تنبيه: أضف حساباً واحداً على الأقل من «حسابات المصروفات للعمال والمواد» أولاً.",
                        color = RedDanger,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    YafaceDropdown(
                        label = "نوع المصروف",
                        items = selectableTypes,
                        selected = selectedType,
                        itemLabel = { it.name },
                        onSelect = { selectedType = it },
                        modifier = Modifier.weight(1f)
                    )
                    YafaceDropdown(
                        label = "اختيار الحساب",
                        items = store.expenseOwners,
                        selected = selectedOwner,
                        itemLabel = { it.name },
                        onSelect = { selectedOwner = it },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = note, onValueChange = { note = it.toEnglishDigits() },
                        label = { Text("البيان") }, modifier = Modifier.weight(1.2f), singleLine = true
                    )
                    OutlinedTextField(
                        value = amountStr, onValueChange = { amountStr = it.toEnglishDigits() },
                        label = { Text("المبلغ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(0.9f), singleLine = true
                    )
                }
                Button(
                    onClick = {
                        val acc = selectedType ?: run { StoreRepository.showToast("أضف نوع مصروف أولاً"); return@Button }
                        val owner = selectedOwner ?: run { StoreRepository.showToast("أضف حساباً من حسابات العمال والمواد أولاً"); return@Button }
                        val amt = amountStr.toDoubleOrNull() ?: 0.0
                        if (amt <= 0.0) { StoreRepository.showToast("أدخل مبلغاً صحيحاً"); return@Button }
                        draft.add(ExpenseInvoiceLine(acc.id, acc.name, owner.id, owner.name, note.trim(), amt))
                        amountStr = ""; note = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("＋ إضافة البند") }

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
                                Text("${idx + 1}. ${line.category} — ${line.ownerName}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                if (line.note.isNotBlank()) Text(line.note, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(StoreRepository.fmtAmount(line.amount, base), fontWeight = FontWeight.Bold, fontSize = 12.sp)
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
                        Text("إجمالي فاتورة المصروفات (${draft.size})", fontWeight = FontWeight.Bold)
                        Text(StoreRepository.fmtAmount(draftTotal, base), fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { draft.clear() }, modifier = Modifier.weight(1f)) { Text("تفريغ البنود") }
                    Button(
                        onClick = {
                            if (draft.isEmpty()) { StoreRepository.showToast("أضف بنداً واحداً على الأقل"); return@Button }
                            val id = "EXI-${System.currentTimeMillis().toString().takeLast(6)}"
                            StoreRepository.update { st ->
                                st.expenseInvoices.add(
                                    ExpenseInvoice(id, "", date, selectedDayId, draftTotal, draft.map { it.copy() }.toMutableList())
                                )
                                draft.forEach { l ->
                                    st.expenseOwners.find { it.id == l.ownerId }?.let { o ->
                                        o.balance = round2(o.balance + l.amount)
                                        o.transactions.add(
                                            AccountTxn(id, date, "فاتورة مصروفات", l.note.ifBlank { l.category }, l.amount, 0.0, o.balance, "")
                                        )
                                    }
                                }
                            }
                            draft.clear()
                            StoreRepository.showToast("تم حفظ فاتورة المصروفات وترحيلها للحسابات")
                        },
                        modifier = Modifier.weight(1.5f),
                        colors = ButtonDefaults.buttonColors(containerColor = GreenSuccess)
                    ) { Text("حفظ فاتورة المصروفات كاملة", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ExpensesScreen(
    onOpenExpenseInvoice: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val store by StoreRepository.store.collectAsState()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val base = store.settings.currency

    var showAddAcc by remember { mutableStateOf(false) }
    var openDayId by remember { mutableStateOf<Long?>(null) }
    var lpExpAcc by remember { mutableStateOf<ExpenseAccount?>(null) }
    var lpExpMode by remember { mutableStateOf("menu") } // "menu", "rename", "delete"

    val totalExp = round2(store.expenseInvoices.sumOf { it.total })
    val groupedByDay = store.expenseInvoices.groupBy { it.dayId }
    val editableAccounts = store.expenseAccounts.filter { it.fixed == null }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { showAddAcc = true }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                Text("＋ حساب مصروف", fontSize = 11.sp)
            }
            Button(onClick = onOpenExpenseInvoice, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                Text("＋ فاتورة مصروفات", fontSize = 11.sp)
            }
            OutlinedButton(
                onClick = {
                    val html = PrintHtmlBusinessTemplates.buildExpenseAccountsSummaryHtml(store)
                    AndroidActions.printHtml(context, "كشف حسابات المصروفات", html, store.settings)
                },
                modifier = Modifier.heightIn(min = 48.dp).testTag("expenses_print_summary_button")
            ) {
                Text("🖨️", fontSize = 15.sp)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SummaryStatCard("إجمالي الأرصدة", StoreRepository.fmtAmount(totalExp, base), RedDanger, Modifier.weight(1f))
            SummaryStatCard("عدد الفواتير", "${store.expenseInvoices.size}", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item { Text("الأرصدة حسب الحساب (اضغط مطولاً للتعديل/المسح)", fontWeight = FontWeight.Bold, fontSize = 13.sp) }
            items(editableAccounts, key = { it.id }) { acc ->
                val allLines = store.expenseInvoices.flatMap { it.lines }.filter { it.accountId == acc.id }
                val sum = round2(allLines.sumOf { it.amount })
                val isHl = lpExpAcc?.id == acc.id
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(
                            onClick = {},
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                lpExpMode = "menu"
                                lpExpAcc = acc
                            }
                        ),
                    shape = MaterialTheme.shapes.medium,
                    color = if (isHl) LpPressHighlight else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = 2.dp
                ) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(acc.name, fontWeight = FontWeight.Bold)
                        Text("${allLines.size} بند", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(StoreRepository.fmtAmount(sum, base), fontWeight = FontWeight.ExtraBold, color = RedDanger)
                    }
                }
            }
            if (editableAccounts.isNotEmpty()) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("الإجمالي", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
                            Text("${store.expenseInvoices.size}", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
                            Text(StoreRepository.fmtAmount(totalExp, base), fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(6.dp))
                Text("سجل فواتير المصروفات حسب اليوم", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            if (groupedByDay.isEmpty()) {
                item { EmptyPlaceholder("💵", "لا توجد فواتير مصروفات") }
            } else {
                items(groupedByDay.entries.toList()) { (dayId, invs) ->
                    val dayTotal = round2(invs.sumOf { it.total })
                    val countLines = invs.sumOf { it.lines.size }
                    GoldBorderCard(onClick = { openDayId = dayId }) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(StoreRepository.dayName(store, dayId), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("عدد المعاملات: $countLines", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(StoreRepository.fmtAmount(dayTotal, base), fontWeight = FontWeight.ExtraBold, color = RedDanger)
                        }
                    }
                }
            }
        }
    }

    if (showAddAcc) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddAcc = false },
            title = { Text("إضافة حساب مصروف") },
            text = { OutlinedTextField(value = name, onValueChange = { name = it.toEnglishDigits() }, label = { Text("اسم الحساب *") }) },
            confirmButton = {
                Button(onClick = {
                    if (name.isBlank()) return@Button
                    StoreRepository.update { st ->
                        if (st.expenseAccounts.none { it.name == name.trim() }) {
                            st.expenseAccounts.add(ExpenseAccount(System.currentTimeMillis(), name.trim(), null))
                        }
                    }
                    showAddAcc = false
                    StoreRepository.showToast("تمت إضافة الحساب")
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showAddAcc = false }) { Text("إلغاء") } }
        )
    }

    if (openDayId != null) {
        val invs = groupedByDay[openDayId].orEmpty()
        AlertDialog(
            onDismissRequest = { openDayId = null },
            title = { Text("كشف مصروفات: ${StoreRepository.dayName(store, openDayId!!)}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    invs.flatMap { inv -> inv.lines.map { inv.date to it } }.forEach { (d, l) ->
                        Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${l.category} — ${l.ownerName}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Text(StoreRepository.fmt(l.amount), color = RedDanger, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                                Text("$d ${if (l.note.isNotBlank()) "— ${l.note}" else ""}", fontSize = 11.sp)
                            }
                        }
                    }
                    HorizontalDivider()
                    Text("الإجمالي: ${StoreRepository.fmtAmount(invs.sumOf { it.total }, base)}", fontWeight = FontWeight.ExtraBold)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val dayId = openDayId ?: return@Button
                        val html = PrintHtmlBusinessTemplates.buildExpenseDayHtml(store, dayId, invs)
                        AndroidActions.printHtml(context, "كشف مصروفات ${StoreRepository.dayName(store, dayId)}", html, store.settings)
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("expense_day_print_button")
                ) { Text("🖨️ طباعة") }
            },
            dismissButton = {
                TextButton(
                    onClick = { openDayId = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("إغلاق") }
            }
        )
    }

    // Long-press #lpBox menu for Expense Accounts (ui.js lines 214-229)
    lpExpAcc?.let { acc ->
        when (lpExpMode) {
            "menu" -> LpBoxDialog(
                title = acc.name,
                onDismiss = { lpExpAcc = null },
                buttons = listOf(
                    LpBoxButton("🖨️ طباعة كشف الحساب", "primary") {
                        val html = PrintHtmlBusinessTemplates.buildExpenseAccountDetailHtml(store, acc)
                        AndroidActions.printHtml(context, "كشف حساب المصروفات — ${acc.name}", html, store.settings)
                        lpExpAcc = null
                    },
                    LpBoxButton("تعديل اسم الحساب", "primary") { lpExpMode = "rename" },
                    LpBoxButton("مسح الحساب", "secondary") {
                        val used = store.expenseInvoices.any { i -> i.lines.any { it.accountId == acc.id } } ||
                            store.operatingExpenses.any { it.accountId == acc.id }
                        if (used) {
                            StoreRepository.showToast("لا يمكن مسح الحساب لأنه يحمل سندات")
                            lpExpAcc = null
                        } else {
                            lpExpMode = "delete"
                        }
                    }
                )
            )
            "rename" -> {
                var newName by remember(acc.id) { mutableStateOf(acc.name) }
                LpBoxDialog(
                    title = "تعديل اسم الحساب",
                    onDismiss = { lpExpAcc = null },
                    buttons = listOf(
                        LpBoxButton("حفظ", "green") {
                            val err = StoreRepository.renameExpenseAccount(acc.id, newName)
                            if (err != null) StoreRepository.showToast(err)
                            else {
                                StoreRepository.showToast("تم تعديل اسم الحساب")
                                lpExpAcc = null
                            }
                        }
                    )
                ) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it.toEnglishDigits() },
                        label = { Text("اسم الحساب") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            "delete" -> LpBoxDialog(
                title = "تأكيد مسح: ${acc.name}",
                onDismiss = { lpExpAcc = null },
                buttons = listOf(
                    LpBoxButton("نعم، امسح", "danger") {
                        val err = StoreRepository.deleteExpenseAccount(acc.id)
                        if (err != null) StoreRepository.showToast(err)
                        else StoreRepository.showToast("تم مسح الحساب")
                        lpExpAcc = null
                    }
                )
            )
        }
    }
}

