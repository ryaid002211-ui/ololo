package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.AndroidActions
import com.example.ui.PrintHtmlBusinessTemplates
import com.example.ui.formatDmySlash
import com.example.ui.theme.darken
import com.example.ui.theme.themeHeaderBrush
import kotlin.math.abs

private val CtlGreen = Color(0xFF2E7D32)
private val CtlRed = Color(0xFFC0392B)

private val BRANCH_NAMES = mapOf(
    "inv" to "فرع الفواتير",
    "trf" to "فرع تحويل الشراء",
    "ann" to "فرع الكشف السنوي",
    "ctl" to "المتحكم"
)

private fun groupRangeText(g: DayGroup): String {
    return if (g.start.isNotBlank() && g.end.isNotBlank()) {
        "${formatDmySlash(g.start)} ← ${formatDmySlash(g.end)}"
    } else g.start.ifBlank { g.end }
}

@Composable
fun SellerBranchesScreen(
    customer: Account,
    onBack: () -> Unit
) {
    val store by StoreRepository.store.collectAsState()
    val liveCustomer = store.customers.find { it.id == customer.id } ?: customer
    val context = LocalContext.current
    val baseCur = store.settings.currency.ifBlank { "ريال يمني" }
    val money: (Double) -> String = { v -> StoreRepository.fmtAmount(v, baseCur) }

    var activeBranch by remember(customer.id) { mutableStateOf("ctl") } // "ctl", "inv", "trf", "ann"
    var activeBranchGroupId by remember(customer.id) { mutableStateOf<String?>(null) }
    var activeCtl by remember(customer.id) { mutableStateOf<String?>(null) } // "sales", "p1", "p2"
    var refreshTick by remember { mutableIntStateOf(0) }
    var showAddInvDialog by remember { mutableStateOf(false) }

    val copiedGroups = remember(store.dayGroups, liveCustomer.id, refreshTick) {
        StoreRepository.copiedGroupsFor(store, liveCustomer)
    }
    val activeGroup = if (activeBranch != "ctl" && activeBranchGroupId != null) {
        copiedGroups.find { it.id == activeBranchGroupId }
    } else null

    // If user clicked a card in المتحكم, show SellerControlPage full screen
    activeCtl?.let { ctlKind ->
        SellerControlPage(
            customer = liveCustomer,
            store = store,
            kind = ctlKind,
            onBack = { activeCtl = null }
        )
        return
    }

    val handleBack: () -> Unit = {
        when {
            activeGroup != null -> activeBranchGroupId = null
            activeBranch != "ctl" -> {
                activeBranch = "ctl"
                activeBranchGroupId = null
            }
            else -> onBack()
        }
    }
    BackHandler(onBack = handleBack)

    val headerTitle = activeGroup?.name ?: liveCustomer.name
    val headerSub = when {
        activeGroup != null -> "${BRANCH_NAMES[activeBranch] ?: ""} — ${groupRangeText(activeGroup)}"
        activeBranch != "ctl" -> BRANCH_NAMES[activeBranch] ?: ""
        else -> BRANCH_NAMES["ctl"] ?: "فروع الحساب"
    }

    val printCurrentView: () -> Unit = {
        when (activeBranch) {
            "ctl" -> {
                val html = PrintHtmlBusinessTemplates.buildSellerControllerHtml(store, liveCustomer, copiedGroups)
                AndroidActions.printHtml(context, "${liveCustomer.name} — المتحكم", html, store.settings)
            }
            "inv" -> if (activeGroup != null) {
                val rows = StoreRepository.sellerDayInvoicesIn(store, liveCustomer, activeGroup)
                val html = PrintHtmlBusinessTemplates.buildSellerInvoicesHtml(store, liveCustomer, activeGroup, rows)
                AndroidActions.printHtml(context, "${liveCustomer.name} — فرع الفواتير", html, store.settings)
            }
            "trf" -> if (activeGroup != null) {
                val r = StoreRepository.calcSellerTransfer(store, liveCustomer, activeGroup)
                val html = PrintHtmlBusinessTemplates.buildSellerTransferHtml(store, liveCustomer, activeGroup, r)
                AndroidActions.printHtml(context, "${liveCustomer.name} — فرع تحويل الشراء", html, store.settings)
            }
            "ann" -> {
                val rs = copiedGroups.map { it to StoreRepository.calcSellerTransfer(store, liveCustomer, it) }
                val html = PrintHtmlBusinessTemplates.buildSellerAnnualHtml(store, liveCustomer, rs)
                AndroidActions.printHtml(context, "${liveCustomer.name} — الكشف السنوي", html, store.settings)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header unified with active app theme
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = Color.Transparent,
            shadowElevation = 3.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(themeHeaderBrush())
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = handleBack)
                        .testTag("branch_back_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        modifier = Modifier.size(42.dp),
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "رجوع",
                                tint = Color.White
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = headerTitle,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 19.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    if (headerSub.isNotBlank()) {
                        Text(
                            text = headerSub,
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { refreshTick++ }
                        .testTag("branch_refresh_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        modifier = Modifier.size(42.dp),
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Refresh,
                                contentDescription = "تحديث",
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }

        // Top 3 Branch Buttons (only visible on ctl home, matching line 1105)
        if (activeBranch == "ctl" && activeGroup == null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(
                    "inv" to "الفواتير",
                    "trf" to "تحويل الشراء",
                    "ann" to "الكشف السنوي"
                ).forEach { (key, label) ->
                    val isActive = activeBranch == key
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 58.dp)
                            .clickable {
                                activeBranch = key
                                activeBranchGroupId = null
                            }
                            .testTag("branch_tab_$key"),
                        shape = RoundedCornerShape(14.dp),
                        color = Color.Transparent,
                        border = BorderStroke(
                            2.dp,
                            if (isActive) Color.White else MaterialTheme.colorScheme.outlineVariant
                        ),
                        shadowElevation = 2.dp
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(themeHeaderBrush())
                                .padding(horizontal = 6.dp, vertical = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Main Body
        when (activeBranch) {
            "ctl" -> {
                val sumKind: (String) -> Double = { k ->
                    copiedGroups.sumOf { g ->
                        StoreRepository.sellerControlAmount(
                            k,
                            StoreRepository.calcSellerTransfer(store, liveCustomer, g)
                        ).amount
                    }
                }
                BranchControllerCard(
                    salesSum = money(sumKind("sales")),
                    p1Sum = money(sumKind("p1")),
                    p2Sum = money(sumKind("p2")),
                    onPrint = printCurrentView,
                    onOpenCtl = { activeCtl = it }
                )
            }

            "inv" -> {
                if (copiedGroups.isEmpty()) {
                    NoGroupsPanel()
                } else if (activeGroup == null) {
                    CopiedGroupsGrid(
                        groups = copiedGroups,
                        onSelect = { activeBranchGroupId = it.id }
                    )
                } else {
                    val rows = remember(store, liveCustomer, activeGroup, refreshTick) {
                        StoreRepository.sellerDayInvoicesIn(store, liveCustomer, activeGroup)
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GroupSubHeader(
                            rangeText = groupRangeText(activeGroup),
                            onPrint = printCurrentView,
                            extraActionLabel = "＋ فاتورة",
                            onExtraAction = { showAddInvDialog = true }
                        )
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, Color(0xFFDAD4C8))
                        ) {
                            Box(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                Column(modifier = Modifier.widthIn(min = 420.dp)) {
                                    Row(
                                        modifier = Modifier
                                            .background(Color(0xFFF3EFE6))
                                            .padding(horizontal = 10.dp, vertical = 10.dp)
                                    ) {
                                        TableCellHeader("التاريخ", 95.dp)
                                        TableCellHeader("عدد الحبة", 75.dp, TextAlign.Center)
                                        TableCellHeader("سعر الشراء", 105.dp)
                                        TableCellHeader("الخرج", 95.dp)
                                        TableCellHeader("الإجمالي", 105.dp)
                                    }
                                    HorizontalDivider(color = Color(0xFFE0D8C8))
                                    if (rows.isEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(24.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("لا توجد فواتير في هذه المجموعة", color = Color(0xFF64748B), fontSize = 13.sp)
                                        }
                                    } else {
                                        rows.forEachIndexed { idx, row ->
                                            Row(
                                                modifier = Modifier
                                                    .background(if (idx % 2 == 1) Color(0xFFFAF8F3) else Color.White)
                                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(formatDmySlash(row.date), fontSize = 12.sp, modifier = Modifier.width(95.dp))
                                                Text(StoreRepository.fmt(row.qty), fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.width(75.dp))
                                                Text(money(row.buy), fontSize = 12.sp, modifier = Modifier.width(105.dp))
                                                Text(money(row.exp), fontSize = 12.sp, modifier = Modifier.width(95.dp))
                                                Text(
                                                    money(row.buy + row.exp),
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.width(105.dp)
                                                )
                                            }
                                            HorizontalDivider(color = Color(0xFFEDE8DC))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "trf" -> {
                if (copiedGroups.isEmpty()) {
                    NoGroupsPanel()
                } else if (activeGroup == null) {
                    CopiedGroupsGrid(
                        groups = copiedGroups,
                        onSelect = { activeBranchGroupId = it.id }
                    )
                } else {
                    BranchTransferDetail(
                        customer = liveCustomer,
                        group = activeGroup,
                        store = store,
                        money = money,
                        onPrint = printCurrentView,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            "ann" -> {
                if (copiedGroups.isEmpty()) {
                    NoGroupsPanel()
                } else {
                    BranchAnnualView(
                        customer = liveCustomer,
                        groups = copiedGroups,
                        store = store,
                        money = money,
                        onPrint = printCurrentView,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    // Manual Day Invoice Dialog (matches saveBranchInvoice lines 1515-1525)
    if (showAddInvDialog && activeGroup != null) {
        var date by remember(activeGroup.id) { mutableStateOf(activeGroup.start.ifBlank { todayIso() }) }
        var qtyStr by remember { mutableStateOf("") }
        var buyStr by remember { mutableStateOf("") }
        var expStr by remember { mutableStateOf("0") }
        AlertDialog(
            onDismissRequest = { showAddInvDialog = false },
            title = { Text("إضافة فاتورة تقسيم") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VoucherDatePickerField(
                        label = "التاريخ",
                        dateIso = date,
                        onDateSelected = { date = it },
                        useCreamStyle = false,
                        testTag = "seller_branch_inv_date"
                    )
                    OutlinedTextField(
                        value = qtyStr,
                        onValueChange = { qtyStr = it.toEnglishDigits() },
                        label = { Text("عدد الحبة *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = buyStr,
                        onValueChange = { buyStr = it.toEnglishDigits() },
                        label = { Text("سعر الشراء *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = expStr,
                        onValueChange = { expStr = it.toEnglishDigits() },
                        label = { Text("الخرج") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val err = StoreRepository.addManualSellerDayInvoice(
                        customerId = liveCustomer.id,
                        groupId = activeGroup.id,
                        date = date.trim(),
                        qty = qtyStr.toDoubleOrNull() ?: 0.0,
                        buy = buyStr.toDoubleOrNull() ?: -1.0,
                        exp = expStr.toDoubleOrNull() ?: 0.0
                    )
                    if (err != null) StoreRepository.showToast(err)
                    else {
                        showAddInvDialog = false
                        StoreRepository.showToast("تمت إضافة فاتورة التقسيم")
                    }
                }) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showAddInvDialog = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun BranchControllerCard(
    salesSum: String,
    p1Sum: String,
    p2Sum: String,
    onPrint: () -> Unit,
    onOpenCtl: (String) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "المتحكم",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.width(10.dp))
                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onPrint)
                        .testTag("branch_ctl_print_button"),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("🖨 طباعة", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CtlCardButton(
                    title = "حوالات المبيعات",
                    subtitle = "",
                    value = salesSum,
                    valueColor = CtlGreen,
                    onClick = { onOpenCtl("sales") },
                    modifier = Modifier.weight(1f).testTag("ctl_card_sales")
                )
                CtlCardButton(
                    title = "الأرباح والسحوبات",
                    subtitle = "قسم المورد",
                    value = p1Sum,
                    valueColor = CtlRed,
                    onClick = { onOpenCtl("p1") },
                    modifier = Modifier.weight(1f).testTag("ctl_card_p1")
                )
                CtlCardButton(
                    title = "الأرباح والسحوبات",
                    subtitle = "قسم البائع",
                    value = p2Sum,
                    valueColor = CtlRed,
                    onClick = { onOpenCtl("p2") },
                    modifier = Modifier.weight(1f).testTag("ctl_card_p2")
                )
            }
        }
    }
}

@Composable
private fun CtlCardButton(
    title: String,
    subtitle: String,
    value: String,
    valueColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 126.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.8.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.surfaceVariant)))
                .padding(horizontal = 6.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(6.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = value,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = valueColor,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
            }
        }
    }
}

@Composable
private fun NoGroupsPanel() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Text(
            text = "لا توجد مجموعات أيام منسوخة لهذا الحساب بعد. أضف مجموعة من الأيام واختر هذا الحساب في نافذة الإضافة.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(18.dp)
        )
    }
}

@Composable
private fun CopiedGroupsGrid(
    groups: List<DayGroup>,
    onSelect: (DayGroup) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(groups, key = { it.id }) { g ->
            Surface(
                modifier = Modifier
                    .heightIn(min = 124.dp)
                    .clickable { onSelect(g) }
                    .testTag("branch_group_${g.id}"),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("📁", fontSize = 24.sp)
                    }
                    Text(
                        g.name,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        groupRangeText(g),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupSubHeader(
    rangeText: String,
    onPrint: () -> Unit,
    extraActionLabel: String? = null,
    onExtraAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = rangeText,
            fontSize = 12.sp,
            color = Color(0xFF64748B),
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (extraActionLabel != null && onExtraAction != null) {
                Surface(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable(onClick = onExtraAction),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(extraActionLabel, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Surface(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onPrint),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("🖨 طباعة", color = MaterialTheme.colorScheme.onPrimaryContainer, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun BranchTransferDetail(
    customer: Account,
    group: DayGroup,
    store: YafaceStore,
    money: (Double) -> String,
    onPrint: () -> Unit,
    modifier: Modifier = Modifier
) {
    val result = remember(store, customer, group) {
        StoreRepository.calcSellerTransfer(store, customer, group)
    }

    var oldPriceStr by remember(customer.id, group.id, result.transfer.oldPrice) {
        mutableStateOf(if (result.transfer.oldPrice == 0.0) "" else result.transfer.oldPrice.toString())
    }
    var newPriceStr by remember(customer.id, group.id, result.transfer.newPrice) {
        mutableStateOf(if (result.transfer.newPrice == 0.0) "" else result.transfer.newPrice.toString())
    }
    var rentRadaStr by remember(customer.id, group.id, result.transfer.rentRada) {
        mutableStateOf(if (result.transfer.rentRada == 0.0) "" else result.transfer.rentRada.toString())
    }
    var rentShipStr by remember(customer.id, group.id, result.transfer.rentShip) {
        mutableStateOf(if (result.transfer.rentShip == 0.0) "" else result.transfer.rentShip.toString())
    }
    var weeklySaleStr by remember(customer.id, group.id, result.transfer.weeklySale) {
        mutableStateOf(if (result.transfer.weeklySale == 0.0) "" else result.transfer.weeklySale.toString())
    }

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GroupSubHeader(rangeText = groupRangeText(group), onPrint = onPrint)

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "${group.name} — ${groupRangeText(group)}",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = Color(0xFF172536)
                )

                // Daily table with الجملة footer
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFFDAD4C8)),
                    color = Color.White
                ) {
                    Box(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        Column(modifier = Modifier.widthIn(min = 430.dp)) {
                            Row(
                                modifier = Modifier
                                    .background(Color(0xFFF3EFE6))
                                    .padding(horizontal = 8.dp, vertical = 9.dp)
                            ) {
                                TableCellHeader("اليوم / التاريخ", 98.dp)
                                TableCellHeader("عدد الحبة", 70.dp, TextAlign.Center)
                                TableCellHeader("سعر الشراء", 100.dp)
                                TableCellHeader("خرج", 85.dp)
                                TableCellHeader("إجمالي الشراء", 105.dp)
                            }
                            HorizontalDivider(color = Color(0xFFE0D8C8))
                            result.dayRows.forEachIndexed { idx, d ->
                                Row(
                                    modifier = Modifier
                                        .background(if (idx % 2 == 1) Color(0xFFFAF8F3) else Color.White)
                                        .padding(horizontal = 8.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(formatDmySlash(d.date), fontSize = 11.sp, modifier = Modifier.width(98.dp))
                                    Text(StoreRepository.fmt(d.qty), fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.width(70.dp))
                                    Text(money(d.buy), fontSize = 11.sp, modifier = Modifier.width(100.dp))
                                    Text(money(d.exp), fontSize = 11.sp, modifier = Modifier.width(85.dp))
                                    Text(money(d.buy + d.exp), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(105.dp))
                                }
                                HorizontalDivider(color = Color(0xFFEDE8DC))
                            }
                            // Footer: الجملة
                            Row(
                                modifier = Modifier
                                    .background(Color(0xFFEDE6D6))
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("الجملة", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, modifier = Modifier.width(98.dp))
                                Text(StoreRepository.fmt(result.qty), fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.width(70.dp))
                                Spacer(Modifier.width(100.dp))
                                Spacer(Modifier.width(85.dp))
                                Text(money(result.oldTotal), fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, modifier = Modifier.width(105.dp))
                            }
                        }
                    }
                }

                // 5 manual inputs
                Text("المدخلات اليدوية", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = Color(0xFF172536))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DecimalInputField("سعر السعودي القديم", oldPriceStr, { oldPriceStr = it }, Modifier.weight(1f))
                        DecimalInputField("سعر شراء السعودي جديد", newPriceStr, { newPriceStr = it }, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DecimalInputField("خرج إيجار رداع جديد", rentRadaStr, { rentRadaStr = it }, Modifier.weight(1f))
                        DecimalInputField("خرج إيجار القهوه جديد", rentShipStr, { rentShipStr = it }, Modifier.weight(1f))
                    }
                    DecimalInputField(
                        "بيع الأسبوع المفصل (إجمالي البيع الأسبوعي)",
                        weeklySaleStr,
                        { weeklySaleStr = it },
                        Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            StoreRepository.saveSellerTransferInputs(
                                customerId = customer.id,
                                groupId = group.id,
                                oldPrice = oldPriceStr.toDoubleOrNull() ?: 0.0,
                                newPrice = newPriceStr.toDoubleOrNull() ?: 0.0,
                                rentRada = rentRadaStr.toDoubleOrNull() ?: 0.0,
                                rentShip = rentShipStr.toDoubleOrNull() ?: 0.0,
                                weeklySale = weeklySaleStr.toDoubleOrNull() ?: 0.0
                            )
                            StoreRepository.showToast("تم حفظ المدخلات")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("save_transfer_inputs_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("حفظ المدخلات", fontWeight = FontWeight.Bold)
                    }
                }

                // 6-row summary table: التفصيل النهائي
                Text("التفصيل النهائي", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = Color(0xFF172536))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFFDAD4C8)),
                    color = Color.White
                ) {
                    Column {
                        FinalResultRow("مبلغ الشراء القديم", money(result.oldTotal))
                        FinalResultRow("معامل الصرف", result.exchange.toString())
                        FinalResultRow("إجمالي الشراء الجديد", money(result.newTotal))
                        FinalResultRow("إجمالي المصروفات (الشراء الجديد + الرداع + القهوه)", money(result.totalExpenses))
                        FinalResultRow(
                            "الفارق (البيع الأسبوعي − المصروفات)",
                            money(result.diff),
                            valueColor = when {
                                result.diff > 1e-6 -> CtlGreen
                                result.diff < -1e-6 -> CtlRed
                                else -> Color(0xFF172536)
                            }
                        )
                        FinalResultRow(
                            "النتيجة",
                            result.label,
                            valueColor = when (result.label) {
                                "ربح" -> CtlGreen
                                "خسارة" -> CtlRed
                                else -> Color(0xFF172536)
                            },
                            isLast = true
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun DecimalInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(it.toEnglishDigits()) },
        label = { Text(label, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        placeholder = { Text("0") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = modifier,
        shape = RoundedCornerShape(10.dp)
    )
}

@Composable
private fun FinalResultRow(
    label: String,
    value: String,
    valueColor: Color = Color(0xFF172536),
    isLast: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 12.sp, color = Color(0xFF334155), modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = valueColor)
    }
    if (!isLast) HorizontalDivider(color = Color(0xFFEDE8DC))
}

@Composable
private fun BranchAnnualView(
    customer: Account,
    groups: List<DayGroup>,
    store: YafaceStore,
    money: (Double) -> String,
    onPrint: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rows = remember(store, customer, groups) {
        groups.map { it to StoreRepository.calcSellerTransfer(store, customer, it) }
    }
    val totQty = rows.sumOf { it.second.qty }
    val totBuy = round2(rows.sumOf { it.second.totalExpenses })
    val totSale = round2(rows.sumOf { it.second.weeklySale })
    val totDiff = round2(rows.sumOf { it.second.diff })
    val totGap = round2(rows.sumOf { it.second.gap })

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("الكشف السنوي", fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = MaterialTheme.colorScheme.onSurface)
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable(onClick = onPrint),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
                            Text("🖨 طباعة", color = MaterialTheme.colorScheme.onPrimaryContainer, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Box(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    Column(modifier = Modifier.widthIn(min = 660.dp)) {
                        Row(
                            modifier = Modifier
                                .background(Color(0xFFF3EFE6))
                                .padding(horizontal = 8.dp, vertical = 10.dp)
                        ) {
                            TableCellHeader("من", 90.dp)
                            TableCellHeader("إلى", 90.dp)
                            TableCellHeader("عدد الحبة", 75.dp, TextAlign.Center)
                            TableCellHeader("الشراء الجديد", 105.dp)
                            TableCellHeader("البيع الجديد", 105.dp)
                            TableCellHeader("ربح/خسارة", 115.dp)
                            TableCellHeader("الفارق", 100.dp)
                        }
                        HorizontalDivider(color = Color(0xFFE0D8C8))
                        rows.forEachIndexed { idx, (g, r) ->
                            Row(
                                modifier = Modifier
                                    .background(if (idx % 2 == 1) Color(0xFFFAF8F3) else Color.White)
                                    .padding(horizontal = 8.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(formatDmySlash(g.start), fontSize = 11.sp, modifier = Modifier.width(90.dp))
                                Text(formatDmySlash(g.end), fontSize = 11.sp, modifier = Modifier.width(90.dp))
                                Text(StoreRepository.fmt(r.qty), fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.width(75.dp))
                                Text(money(r.totalExpenses), fontSize = 11.sp, modifier = Modifier.width(105.dp))
                                Text(money(r.weeklySale), fontSize = 11.sp, modifier = Modifier.width(105.dp))
                                Text(
                                    "${r.label} ${money(abs(r.diff))}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = when (r.label) {
                                        "ربح" -> CtlGreen
                                        "خسارة" -> CtlRed
                                        else -> Color(0xFF172536)
                                    },
                                    modifier = Modifier.width(115.dp)
                                )
                                Text(money(r.gap), fontSize = 11.sp, modifier = Modifier.width(100.dp))
                            }
                            HorizontalDivider(color = Color(0xFFEDE8DC))
                        }
                        // Footer: الجملة
                        Row(
                            modifier = Modifier
                                .background(Color(0xFFEDE6D6))
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("الجملة", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, modifier = Modifier.width(180.dp))
                            Text(StoreRepository.fmt(totQty), fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.width(75.dp))
                            Text(money(totBuy), fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, modifier = Modifier.width(105.dp))
                            Text(money(totSale), fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, modifier = Modifier.width(105.dp))
                            Text(money(totDiff), fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, modifier = Modifier.width(115.dp))
                            Text(money(totGap), fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, modifier = Modifier.width(100.dp))
                        }
                    }
                }
            }
        }
    }
}
