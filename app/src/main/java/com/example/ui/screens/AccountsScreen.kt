package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import kotlin.math.abs

@Composable
fun AccountsHubScreen(
    onOpenSuppliers: () -> Unit,
    onOpenExpenseOwners: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GoldBorderCard(
                modifier = Modifier.weight(1f).heightIn(min = 150.dp),
                onClick = onOpenSuppliers
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("📦", fontSize = 36.sp)
                    Text("حسابات الموردين", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, textAlign = TextAlign.Center)
                    Text("الأرصدة والسداد وفواتير المشتريات", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                }
            }
            GoldBorderCard(
                modifier = Modifier.weight(1f).heightIn(min = 150.dp),
                onClick = onOpenExpenseOwners
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("👷", fontSize = 36.sp)
                    Text("حسابات المصروفات للعمال والمواد", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, textAlign = TextAlign.Center)
                    Text("تسجيل ومتابعة مصروفات العمال والمواد", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AccountsScreen(
    kind: String, // "customer", "supplier", "expenseOwner", "rentOwner"
    onOpenRemit: (String) -> Unit,
    onOpenTransferBetween: (String) -> Unit,
    onBack: () -> Unit
) {
    val store by StoreRepository.store.collectAsState()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val currencies = store.currencies.ifEmpty { listOf(CurrencyItem(store.settings.currency.ifBlank { "ريال يمني" }, 1.0)) }
    val folders = StoreRepository.folderList(store, kind)
    val accounts = StoreRepository.accountList(store, kind)

    var selectedFolderId by remember { mutableStateOf<String?>(null) }
    var selectedAccountId by remember { mutableStateOf<Long?>(null) }

    // Filters for Folder Account List matching screenshot 7c038df1
    var curIdx by remember { mutableIntStateOf(0) }
    val cur = currencies.getOrElse(curIdx) { currencies.first() }
    val curRate = if (cur.rate > 0.0) cur.rate else 1.0
    val fmtAmt: (Double) -> String = { v -> StoreRepository.fmtAmount(v / curRate, cur.name) }
    var sortMode by remember { mutableStateOf("name") } // "name", "balanceHigh", "balanceLow"
    var dateFrom by remember { mutableStateOf("") }
    var dateTo by remember { mutableStateOf("") }

    // Dialog states
    var showAddFolder by remember { mutableStateOf(false) }
    var showAddAccount by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<Account?>(null) }
    var addTxnMode by remember { mutableStateOf<String?>(null) }
    var showRentDistribute by remember { mutableStateOf(false) }

    // Long-press menus
    var lpFolder by remember { mutableStateOf<Folder?>(null) }
    var renameFolderTarget by remember { mutableStateOf<Folder?>(null) }
    var lpAccount by remember { mutableStateOf<Account?>(null) }
    var folderPickRequest by remember { mutableStateOf<Pair<String, Account>?>(null) } // "copy"/"move" to account
    var deleteAccountConfirm by remember { mutableStateOf<Account?>(null) }

    val pageTitle = when (kind) {
        "customer" -> "حسابات البياعين"
        "supplier" -> "حسابات الموردين"
        "expenseOwner" -> "حسابات المصروفات للعمال والمواد"
        "rentOwner" -> "حسابات الاجارات جديد"
        else -> "الحسابات"
    }
    val selectedFolder = folders.find { it.id == selectedFolderId }
    val selectedAccount = accounts.find { it.id == selectedAccountId }

    BackHandler {
        when {
            selectedAccount != null -> selectedAccountId = null
            selectedFolder != null -> selectedFolderId = null
            else -> onBack()
        }
    }

    // LEVEL 3: Seller Branches System (#accountBranches & #controlPage) for customers, or Ledger View for others
    if (selectedAccount != null) {
        if (kind == "customer") {
            SellerBranchesScreen(
                customer = selectedAccount,
                onBack = { selectedAccountId = null }
            )
        } else {
            AccountLedgerView(
                kind = kind,
                account = selectedAccount,
                pageTitle = pageTitle,
                onBack = { selectedAccountId = null },
                onOpenRemit = onOpenRemit,
                onOpenTransferBetween = onOpenTransferBetween,
                onOpenEditAccount = { editingAccount = it },
                onOpenAddTxn = { mode -> addTxnMode = mode },
                onOpenRentDistribute = { showRentDistribute = true }
            )
        }
    } else {
        // LEVEL 1 (Folders) & LEVEL 2 (Folder Account List matching screenshot 7c038df1)
        Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header unified with active app theme
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(themeHeaderBrush())
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                ) {
                    IconButton(
                        onClick = {
                            if (selectedFolder != null) selectedFolderId = null else onBack()
                        },
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.14f))
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع",
                            tint = Color.White
                        )
                    }
                    Text(
                        text = selectedFolder?.name ?: pageTitle,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.align(Alignment.Center).padding(horizontal = 56.dp)
                    )
                }

                if (selectedFolder != null) {
                    // ===== LEVEL 2: Folder Account List matching screenshot 7c038df1 =====
                    val folderAccounts = accounts.filter { it.folderId == selectedFolder.id }
                    val effectiveAccounts = remember(folderAccounts, dateFrom, dateTo, sortMode) {
                        val list = folderAccounts.map { acc ->
                            val bal = if (dateFrom.isBlank() && dateTo.isBlank()) acc.balance
                            else acc.transactions
                                .filter { (dateFrom.isBlank() || it.date >= dateFrom) && (dateTo.isBlank() || it.date <= dateTo) }
                                .sumOf { it.debit - it.credit }
                            acc to bal
                        }
                        when (sortMode) {
                            "balanceHigh" -> list.sortedByDescending { it.second }
                            "balanceLow" -> list.sortedBy { it.second }
                            else -> list.sortedBy { it.first.name }
                        }
                    }

                    val sumForYou = round2(effectiveAccounts.sumOf { if (it.second < 0) -it.second else 0.0 })
                    val sumOnYou = round2(effectiveAccounts.sumOf { if (it.second > 0) it.second else 0.0 })
                    val remaining = round2(sumOnYou - sumForYou)

                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Currency selector gold-bordered card
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("العملة", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                    CompactDropdownBox(
                                        selectedLabel = cur.name,
                                        items = currencies.mapIndexed { i, c -> i to c.name },
                                        onSelect = { curIdx = it.first },
                                        borderColor = MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        // 3 compact pill summary cards
                        item {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FolderPillTotal("المبالغ لكم", fmtAmt(sumForYou), CashboxGreenText, Modifier.weight(1f))
                                FolderPillTotal("المبالغ عليكم", fmtAmt(sumOnYou), CashboxRedText, Modifier.weight(1f))
                                FolderPillTotal("الباقي عليكم", fmtAmt(abs(remaining)), if (remaining >= 0) CashboxRedText else CashboxGreenText, Modifier.weight(1f))
                            }
                        }

                        // Sort card + إعادة الترتيب button
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("ترتيب حسب", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                    val sorts = listOf("name" to "الاسم", "balanceHigh" to "الأعلى رصيداً", "balanceLow" to "الأقل رصيداً")
                                    CompactDropdownBox(
                                        selectedLabel = sorts.find { it.first == sortMode }?.second ?: "الاسم",
                                        items = sorts,
                                        onSelect = { sortMode = it.first },
                                        borderColor = MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clickable { sortMode = "name" },
                                        shape = RoundedCornerShape(9.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Box(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                                            Text("إعادة الترتيب", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                        }
                                    }
                                }
                            }
                        }

                        // Date range filter card
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text("فلترة التواريخ", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                    CompactDateField(dateFrom, "سنة/شهر/يوم", { dateFrom = it }, Modifier.weight(1f))
                                    Text("إلى", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    CompactDateField(dateTo, "سنة/شهر/يوم", { dateTo = it }, Modifier.weight(1f))
                                }
                            }
                        }

                        // Account Rows matching screenshot 7c038df1
                        if (effectiveAccounts.isEmpty()) {
                            item {
                                EmptyPlaceholder("👥", "لا توجد حسابات في هذا المجلد", "اضغط زر ＋ لإضافة حساب جديد")
                            }
                        } else {
                            items(effectiveAccounts, key = { it.first.id }) { (acc, displayBal) ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .combinedClickable(
                                            onClick = { selectedAccountId = acc.id },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                lpAccount = acc
                                            }
                                        ),
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    shadowElevation = 2.dp
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(MaterialTheme.colorScheme.primary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = acc.name.trim().take(1).ifBlank { "؟" },
                                                color = Color.White,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 18.sp
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = acc.name,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 16.sp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = acc.phone.ifBlank { "بدون هاتف" },
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = fmtAmt(abs(displayBal)),
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 15.sp,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text("الرصيد", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // ===== LEVEL 1: Folders Home with Long-Press =====
                    val totalBalance = round2(accounts.sumOf { it.balance })
                    val totalDebit = round2(accounts.sumOf { if (it.balance > 0) it.balance else 0.0 })
                    val totalCredit = round2(accounts.sumOf { if (it.balance < 0) -it.balance else 0.0 })
                    Column(
                        modifier = Modifier.weight(1f).padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SummaryStatCard("عليكم", StoreRepository.fmt(totalDebit), RedDanger, Modifier.weight(1f))
                            SummaryStatCard("لكم", StoreRepository.fmt(totalCredit), GreenSuccess, Modifier.weight(1f))
                            SummaryStatCard("الصافي", StoreRepository.fmt(totalBalance), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                        }
                        if (folders.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(bottom = 84.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                EmptyPlaceholder("📁", "لا توجد مجلدات حسابات", "اضغط زر ＋ لإضافة مجلد جديد")
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 84.dp)
                            ) {
                                items(folders, key = { it.id }) { folder ->
                                    val cnt = accounts.count { it.folderId == folder.id }
                                    Surface(
                                        modifier = Modifier
                                            .heightIn(min = 120.dp)
                                            .combinedClickable(
                                                onClick = { selectedFolderId = folder.id },
                                                onLongClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    lpFolder = folder
                                                }
                                            ),
                                        shape = MaterialTheme.shapes.medium,
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        shadowElevation = 2.dp
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text("📁", fontSize = 24.sp)
                                            }
                                            Text(folder.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurface)
                                            Text("$cnt حساب", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Floating '+' FAB unified with active app theme
            FloatingActionButton(
                onClick = {
                    if (selectedFolder != null) {
                        showAddAccount = true
                    } else {
                        showAddFolder = true
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(18.dp)
                    .navigationBarsPadding(),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = if (selectedFolder != null) "إضافة حساب" else "إضافة مجلد",
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }

    // ===== Long-Press Menu for Folder =====
    lpFolder?.let { folder ->
        LongPressSheetDialog(
            title = folder.name,
            items = listOf(
                LpSheetItem("✏️", "تعديل اسم المجلد") { renameFolderTarget = folder },
                LpSheetItem("🗑️", "حذف المجلد", danger = true) {
                    val err = StoreRepository.deleteFolder(kind, folder.id)
                    if (err != null) StoreRepository.showToast(err)
                    else {
                        if (selectedFolderId == folder.id) selectedFolderId = null
                        StoreRepository.showToast("تم حذف المجلد")
                    }
                }
            ),
            onDismiss = { lpFolder = null }
        )
    }

    renameFolderTarget?.let { folder ->
        var name by remember(folder.id) { mutableStateOf(folder.name) }
        AlertDialog(
            onDismissRequest = { renameFolderTarget = null },
            title = { Text("تعديل اسم المجلد") },
            text = { OutlinedTextField(value = name, onValueChange = { name = it.toEnglishDigits() }, label = { Text("اسم المجلد") }, singleLine = true) },
            confirmButton = {
                Button(onClick = {
                    if (name.isBlank()) return@Button
                    StoreRepository.renameFolder(kind, folder.id, name)
                    renameFolderTarget = null
                    StoreRepository.showToast("تم تعديل اسم المجلد")
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { renameFolderTarget = null }) { Text("إلغاء") } }
        )
    }

    // ===== Long-Press Menu for Account Row (data.js line 1416) =====
    lpAccount?.let { acc ->
        val sheetItems = buildList {
            add(LpSheetItem("✎", "تعديل الحساب") { editingAccount = acc })
            if (kind != "customer") {
                add(LpSheetItem("🗑️", "حذف الحساب", danger = true) { deleteAccountConfirm = acc })
            }
            add(LpSheetItem("🖨️", "طباعة كشف للفترة المحددة") {
                val html = PrintHtmlTemplates.buildAccountLedgerHtml(
                    store = store,
                    account = acc,
                    transactions = acc.transactions,
                    currencyName = store.settings.currency.ifBlank { "العملة المحلية" },
                    currencyRate = 1.0,
                    title = "كشف حساب"
                )
                AndroidActions.printHtml(context, "كشف حساب ${acc.name}", html, store.settings)
            })
            add(LpSheetItem("✔", "طباعة مصادقة حساب للفترة المحددة") {
                val html = PrintHtmlTemplates.buildAccountLedgerHtml(
                    store = store,
                    account = acc,
                    transactions = acc.transactions,
                    currencyName = store.settings.currency.ifBlank { "العملة المحلية" },
                    currencyRate = 1.0,
                    title = "مصادقة حساب"
                )
                AndroidActions.printHtml(context, "مصادقة حساب ${acc.name}", html, store.settings)
            })
            if (kind != "customer") {
                add(LpSheetItem("⎘", "نسخ الحساب إلى مجلد آخر") { folderPickRequest = "copy" to acc })
                add(LpSheetItem("📁", "نقل الحساب إلى مجلد آخر") { folderPickRequest = "move" to acc })
            }
        }
        LongPressSheetDialog(title = acc.name, items = sheetItems, onDismiss = { lpAccount = null })
    }

    folderPickRequest?.let { (mode, acc) ->
        val others = folders.filter { it.id != acc.folderId }
        if (others.isEmpty()) {
            StoreRepository.showToast("لا توجد مجلدات أخرى")
            folderPickRequest = null
        } else {
            LongPressSheetDialog(
                title = if (mode == "copy") "نسخ الحساب إلى مجلد" else "نقل الحساب إلى مجلد",
                items = others.map { f ->
                    LpSheetItem("📁", f.name) {
                        StoreRepository.moveOrCopyAccountToFolder(kind, acc.id, f.id, isCopy = mode == "copy")
                        StoreRepository.showToast(if (mode == "move") "تم نقل الحساب" else "تم نسخ الحساب")
                    }
                },
                onDismiss = { folderPickRequest = null }
            )
        }
    }

    deleteAccountConfirm?.let { acc ->
        AlertDialog(
            onDismissRequest = { deleteAccountConfirm = null },
            title = { Text("تأكيد حذف الحساب") },
            text = { Text("حذف الحساب \"${acc.name}\" وكل معاملاته؟") },
            confirmButton = {
                Button(
                    onClick = {
                        StoreRepository.deleteAccount(kind, acc.id)
                        if (selectedAccountId == acc.id) selectedAccountId = null
                        deleteAccountConfirm = null
                        StoreRepository.showToast("تم حذف الحساب")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedDanger)
                ) { Text("حذف") }
            },
            dismissButton = { TextButton(onClick = { deleteAccountConfirm = null }) { Text("إلغاء") } }
        )
    }

    // ===== Add Folder Dialog =====
    if (showAddFolder) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddFolder = false },
            title = { Text("إضافة مجلد جديد") },
            text = { OutlinedTextField(value = name, onValueChange = { name = it.toEnglishDigits() }, label = { Text("اسم المجلد") }, singleLine = true) },
            confirmButton = {
                Button(onClick = {
                    if (name.isBlank()) return@Button
                    StoreRepository.update { st ->
                        StoreRepository.folderList(st, kind).add(Folder("f-${System.currentTimeMillis()}", name.trim()))
                    }
                    showAddFolder = false
                    StoreRepository.showToast("تمت إضافة المجلد")
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showAddFolder = false }) { Text("إلغاء") } }
        )
    }

    // ===== Add / Edit Account Dialog =====
    if (showAddAccount || editingAccount != null) {
        val editing = editingAccount
        var name by remember(editing) { mutableStateOf(editing?.name ?: "") }
        var phone by remember(editing) { mutableStateOf(editing?.phone ?: "") }
        var opening by remember(editing) { mutableStateOf("0") }
        var limit by remember(editing) { mutableStateOf(editing?.creditLimit?.toString() ?: "0") }
        AlertDialog(
            onDismissRequest = { showAddAccount = false; editingAccount = null },
            title = { Text(if (editing == null) "إضافة حساب جديد" else "تعديل الحساب") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it.toEnglishDigits() }, label = { Text("الاسم *") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it.toEnglishDigits() }, label = { Text("رقم الهاتف") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true)
                    if (editing == null) {
                        OutlinedTextField(value = opening, onValueChange = { opening = it.toEnglishDigits() }, label = { Text("الرصيد الافتتاحي") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    }
                    OutlinedTextField(value = limit, onValueChange = { limit = it.toEnglishDigits() }, label = { Text("سقف المديونية") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isBlank()) { StoreRepository.showToast("أدخل الاسم"); return@Button }
                    if (editing != null) {
                        StoreRepository.editAccount(kind, editing.id, name, phone, limit.toDoubleOrNull() ?: 0.0)
                        editingAccount = null
                        StoreRepository.showToast("تم تعديل الحساب")
                    } else {
                        val targetFolder = selectedFolderId ?: folders.firstOrNull()?.id
                        if (targetFolder.isNullOrBlank()) {
                            StoreRepository.showToast("أضف مجلداً أولاً")
                            return@Button
                        }
                        val op = opening.toDoubleOrNull() ?: 0.0
                        StoreRepository.update { st ->
                            val acc = Account(
                                id = System.currentTimeMillis(),
                                name = name.trim(),
                                phone = phone.trim(),
                                balance = op,
                                folderId = targetFolder,
                                creditLimit = limit.toDoubleOrNull() ?: 0.0
                            )
                            if (op != 0.0) {
                                acc.transactions.add(AccountTxn("OP", todayIso(), "رصيد افتتاحي", "رصيد بداية المدة", if (op > 0) op else 0.0, if (op < 0) -op else 0.0, op))
                            }
                            StoreRepository.accountList(st, kind).add(acc)
                        }
                        showAddAccount = false
                        StoreRepository.showToast("تم حفظ الحساب")
                    }
                }) { Text("💾 حفظ") }
            },
            dismissButton = { TextButton(onClick = { showAddAccount = false; editingAccount = null }) { Text("إلغاء") } }
        )
    }

    // ===== Add Transaction Dialog =====
    if (addTxnMode != null && selectedAccount != null) {
        var txnType by remember(addTxnMode) { mutableStateOf(addTxnMode!!) }
        var amount by remember { mutableStateOf("") }
        var date by remember { mutableStateOf(todayIso()) }
        var note by remember { mutableStateOf("") }
        var selectedBox by remember { mutableStateOf(store.cashboxes.firstOrNull()) }
        AlertDialog(
            onDismissRequest = { addTxnMode = null },
            title = { Text("إضافة معاملة — ${selectedAccount.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = txnType == "debit", onClick = { txnType = "debit" }, label = { Text("مديونية") })
                        FilterChip(selected = txnType == "credit", onClick = { txnType = "credit" }, label = { Text("تسديد") })
                    }
                    OutlinedTextField(value = amount, onValueChange = { amount = it.toEnglishDigits() }, label = { Text("المبلغ") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    VoucherDatePickerField(
                        label = "التاريخ",
                        dateIso = date,
                        onDateSelected = { date = it },
                        useCreamStyle = false,
                        testTag = "account_txn_date"
                    )
                    YafaceDropdown("الصندوق", store.cashboxes, selectedBox, { it.name }, { selectedBox = it })
                    OutlinedTextField(value = note, onValueChange = { note = it.toEnglishDigits() }, label = { Text("البيان") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = amount.toDoubleOrNull() ?: 0.0
                    if (amt <= 0.0) { StoreRepository.showToast("أدخل مبلغاً صحيحاً"); return@Button }
                    StoreRepository.update { st ->
                        val acc = StoreRepository.accountList(st, kind).find { it.id == selectedAccount.id } ?: return@update
                        val isDebit = txnType == "debit"
                        acc.balance = round2(acc.balance + if (isDebit) amt else -amt)
                        val tid = "TX-${System.currentTimeMillis().toString().takeLast(6)}"
                        acc.transactions.add(
                            AccountTxn(
                                id = tid,
                                date = date,
                                type = if (isDebit) "مديونية" else "تسديد",
                                note = note,
                                debit = if (isDebit) amt else 0.0,
                                credit = if (isDebit) 0.0 else amt,
                                balance = acc.balance,
                                ref = tid
                            )
                        )
                        if (!isDebit && selectedBox != null) {
                            val cashAmt = if (kind == "customer") amt else -amt
                            st.cash.add(CashTransaction(date, if (kind == "customer") "قبض عميل" else "صرف", "${acc.name} — $note", cashAmt, selectedBox!!.id, st.settings.currency))
                        }
                    }
                    addTxnMode = null
                    StoreRepository.showToast("تم حفظ المعاملة")
                }) { Text("حفظ المعاملة") }
            },
            dismissButton = { TextButton(onClick = { addTxnMode = null }) { Text("إلغاء") } }
        )
    }

    // ===== Rent Distribution Dialog =====
    if (showRentDistribute && selectedAccount != null) {
        var selectedGroup by remember { mutableStateOf(store.dayGroups.firstOrNull()) }
        var rentType by remember { mutableStateOf("ship") }
        var totalStr by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showRentDistribute = false },
            title = { Text("معاملة خرج للحسابات") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    YafaceDropdown("المجموعة (الأيام)", store.dayGroups, selectedGroup, { it.name }, { selectedGroup = it })
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = rentType == "ship", onClick = { rentType = "ship" }, label = { Text("خرج القهوه") })
                        FilterChip(selected = rentType == "rada", onClick = { rentType = "rada" }, label = { Text("خرج رداع") })
                    }
                    OutlinedTextField(value = totalStr, onValueChange = { totalStr = it.toEnglishDigits() }, label = { Text("المبلغ الكلي للخرج") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    Text("يتم التوزيع بالتناسب حسب كمية الحبات المباعة لكل بياع في أيام المجموعة.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val g = selectedGroup ?: return@Button
                    val total = totalStr.toDoubleOrNull() ?: 0.0
                    if (total <= 0.0) { StoreRepository.showToast("أدخل المبلغ الكلي"); return@Button }
                    StoreRepository.update { st ->
                        val dayIds = st.warehouses.filter { it.groupId == g.id }.map { it.id }.toSet()
                        val qtyByCust = mutableMapOf<Long, Double>()
                        st.sales.filter { it.warehouse in dayIds }.forEach { s ->
                            val q = s.items.sumOf { it.qty }
                            qtyByCust[s.customerId] = (qtyByCust[s.customerId] ?: 0.0) + q
                        }
                        val sumQty = qtyByCust.values.sum()
                        val note = if (sumQty > 0) {
                            qtyByCust.entries.joinToString("، ") { (cid, q) ->
                                val cname = st.customers.find { it.id == cid }?.name ?: "عميل"
                                val share = round2(total * (q / sumQty))
                                val cu = st.customers.find { it.id == cid }
                                if (cu != null) {
                                    val tr = cu.transfers.getOrPut(g.id) { BranchTransfer() }
                                    if (rentType == "rada") tr.rentRada = round2(tr.rentRada + share)
                                    else tr.rentShip = round2(tr.rentShip + share)
                                }
                                "$cname ${StoreRepository.fmt(q)} حبة (${StoreRepository.fmt(share)})"
                            }
                        } else "${g.name} — مبلغ إجمالي ${StoreRepository.fmt(total)}"
                        val acc = st.rentOwners.find { it.id == selectedAccount.id } ?: return@update
                        acc.balance = round2(acc.balance + total)
                        acc.transactions.add(
                            AccountTxn("RE-${System.currentTimeMillis()}", todayIso(), if (rentType == "rada") "خرج رداع" else "خرج القهوه", note, total, 0.0, acc.balance, groupId = g.id, field = rentType)
                        )
                    }
                    showRentDistribute = false
                    StoreRepository.showToast("تم تسجيل المعاملة وتوزيعها على الحسابات")
                }) { Text("حفظ وتوزيع") }
            },
            dismissButton = { TextButton(onClick = { showRentDistribute = false }) { Text("إلغاء") } }
        )
    }
}

@Composable
private fun FolderPillTotal(label: String, value: String, valueColor: Color, modifier: Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = "$label ",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CompactDateField(value: String, placeholder: String, onValueChange: (String) -> Unit, modifier: Modifier) {
    var openDialog by remember { mutableStateOf(false) }
    Surface(
        modifier = modifier
            .heightIn(min = 38.dp)
            .clickable { openDialog = true },
        shape = RoundedCornerShape(9.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = value.ifBlank { placeholder },
                fontSize = 11.sp,
                color = if (value.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(Icons.Default.CalendarToday, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
        }
    }
    if (openDialog) {
        EnglishDatePickerDialog(
            initialDateIso = value.ifBlank { todayIso() },
            onDateSelected = {
                onValueChange(it.toEnglishDigits())
                openDialog = false
            },
            onDismiss = { openDialog = false },
            onClear = {
                onValueChange("")
                openDialog = false
            }
        )
    }
}
