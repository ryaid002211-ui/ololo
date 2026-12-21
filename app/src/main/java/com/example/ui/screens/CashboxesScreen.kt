package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import com.example.ui.*
import com.example.ui.theme.*
import kotlin.math.abs

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CashboxesScreen(
    scope: String, // "main" = شمال, "south" = جنوب
    onOpenRemit: (String, Long?) -> Unit,
    onOpenXfer: (Long?) -> Unit,
    onOpenExchange: (Long?) -> Unit,
    onOpenTransferBetween: (String?) -> Unit,
    onBack: () -> Unit
) {
    val store by StoreRepository.store.collectAsState()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val base = StoreRepository.scopeBase(store, scope)
    val boxes = store.cashboxes.filter { it.scope == scope }
    val title = if (scope == "south") "الصرافين جنوب" else "الصرافين شمال"

    var activeBoxId by remember { mutableStateOf<Long?>(null) }
    var filterMode by remember { mutableStateOf<String?>(null) }
    var showAddBox by remember { mutableStateOf(false) }
    var boxTransferSrcId by remember { mutableStateOf<Long?>(null) }
    var hawalaChoiceBoxId by remember { mutableStateOf<Long?>(null) }
    var showPrintOptionsDialog by remember { mutableStateOf(false) }
    var renameBoxTarget by remember { mutableStateOf<Cashbox?>(null) }
    var lpBox by remember { mutableStateOf<Cashbox?>(null) }

    val activeBox = boxes.find { it.id == activeBoxId }

    BackHandler {
        if (activeBox != null) activeBoxId = null else onBack()
    }

    val totalIn = round2(boxes.sumOf { b -> store.cash.filter { it.boxId == b.id && it.amount > 0 }.sumOf { it.amount } })
    val totalOut = round2(boxes.sumOf { b -> -store.cash.filter { it.boxId == b.id && it.amount < 0 }.sumOf { it.amount } })
    val totalBal = round2(boxes.sumOf { b -> StoreRepository.cashboxBalance(store, b.id) })

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (activeBox == null) {
            // ===== LIST HEADER unified with active app theme =====
            val headerBrush = themeHeaderBrush()
            val addBtnColor = Color.White.copy(alpha = 0.16f)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerBrush)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Right side in RTL: back arrow
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.12f))
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع",
                            tint = Color.White
                        )
                    }
                    Text(
                        text = title,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 19.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center
                    )
                    // Left side in RTL: "+ صندوق جديد" pill button
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 42.dp)
                            .clickable { showAddBox = true },
                        shape = RoundedCornerShape(24.dp),
                        color = addBtnColor,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "＋ صندوق جديد",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
                // Gold bottom hairline matching style.css border-bottom: 2px solid #e3b45b
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(Color.White.copy(alpha = 0.25f))
                )
            }

            // ===== LIST BODY (Warm cream bg #F4EFDF) =====
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 3 Summary Cards: عليكم / لكم / الباقي (matching screenshot 9efed68b)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CashboxSummaryPill(
                            label = "عليكم",
                            value = StoreRepository.fmtAmount(totalOut, base),
                            valueColor = CashboxRedText,
                            selected = filterMode == "owed",
                            modifier = Modifier.weight(1f)
                        ) { filterMode = if (filterMode == "owed") null else "owed" }

                        CashboxSummaryPill(
                            label = "لكم",
                            value = StoreRepository.fmtAmount(totalIn, base),
                            valueColor = CashboxGreenText,
                            selected = filterMode == "due",
                            modifier = Modifier.weight(1f)
                        ) { filterMode = if (filterMode == "due") null else "due" }

                        CashboxSummaryPill(
                            label = "الباقي",
                            value = StoreRepository.fmtAmount(totalBal, base),
                            valueColor = if (totalBal >= 0) CashboxGreenText else CashboxRedText,
                            selected = filterMode == "balance",
                            modifier = Modifier.weight(1f)
                        ) { filterMode = if (filterMode == "balance") null else "balance" }
                    }
                }

                if (filterMode != null) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                val lbl = when (filterMode) { "due" -> "لكم"; "owed" -> "عليكم"; else -> "الباقي" }
                                Text("نواتج الصناديق: $lbl", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                                boxes.forEach { b ->
                                    val v = when (filterMode) {
                                        "due" -> store.cash.filter { it.boxId == b.id && it.amount > 0 }.sumOf { it.amount }
                                        "owed" -> -store.cash.filter { it.boxId == b.id && it.amount < 0 }.sumOf { it.amount }
                                        else -> StoreRepository.cashboxBalance(store, b.id)
                                    }
                                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(b.name, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                                        Text(StoreRepository.fmtAmount(v, base), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "صناديق الصرافة (${boxes.size})",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp)
                    )
                }

                // Cashbox Cards matching screenshot 9efed68b
                items(boxes, key = { it.id }) { box ->
                    val bal = StoreRepository.cashboxBalance(store, box.id)
                    val curChips = remember(store, box.id) {
                        store.currencies.mapNotNull { cur ->
                            val cBal = StoreRepository.boxCurrencyBalance(store, box.id, cur.name)
                            if (cur.name == base || abs(cBal) > 0.001) cur.name to cBal else null
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = { activeBoxId = box.id },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    lpBox = box
                                }
                            ),
                        shape = RoundedCornerShape(19.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.8.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 2.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("🏦", fontSize = 20.sp)
                                    Text(
                                        text = box.name,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 17.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = StoreRepository.fmtAmount(bal, base),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 17.sp,
                                    color = if (bal >= 0) CashboxGreenText else CashboxRedText
                                )
                            }

                            // Per-currency pill chips (.cashbox-outer-currencies)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                curChips.forEach { (cName, cVal) ->
                                    val isNeg = cVal < 0
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isNeg) CashboxChipNegBg else MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(1.dp, if (isNeg) CashboxChipNegBorder else MaterialTheme.colorScheme.outline)
                                    ) {
                                        Text(
                                            text = "$cName: ${if (isNeg) "عليكم" else "لكم"} ${StoreRepository.fmtAmount(abs(cVal), cName)}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isNeg) CashboxRedText else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            // 5 Outlined Horizontal Buttons: تحويل | ترحيل | توريد | حوالة | تعديل
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CashboxCardActionBtn("تحويل", Modifier.weight(1f)) { onOpenXfer(box.id) }
                                CashboxCardActionBtn("ترحيل", Modifier.weight(1f)) { boxTransferSrcId = box.id }
                                CashboxCardActionBtn("توريد", Modifier.weight(1f)) { onOpenRemit("customer", box.id) }
                                CashboxCardActionBtn("حوالة", Modifier.weight(1f)) { hawalaChoiceBoxId = box.id }
                                CashboxCardActionBtn("تعديل", Modifier.weight(1f)) { renameBoxTarget = box }
                            }
                        }
                    }
                }
            }
        } else {
            // ===== CASHBOX DETAIL VIEW (matching screenshot 61d0832f & style.css lines 393-406) =====
            val boxTxns = store.cash.filter { it.boxId == activeBox.id }
            val ledgerRows = remember(boxTxns, activeBox.opening) {
                var running = activeBox.opening
                boxTxns.map { t ->
                    running = round2(running + t.amount)
                    t to running
                }.reversed()
            }
            val totalFxDiff = remember(boxTxns) {
                round2(boxTxns.filter { it.type.contains("فارق صرف") }.sumOf { it.amount })
            }
            val allCurTotal = StoreRepository.cashboxBalance(store, activeBox.id)

            // Detail header unified with active app theme
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primary,
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(themeHeaderBrush())
                        .statusBarsPadding()
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = { activeBoxId = null },
                        modifier = Modifier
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
                        text = activeBox.name,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                    // 6 compact square gold-bordered icon+label buttons
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        CashboxTopActionBtn("↔", "خارجي") { onOpenXfer(activeBox.id) }
                        CashboxTopActionBtn("📥", "توريد") { onOpenRemit("customer", activeBox.id) }
                        CashboxTopActionBtn("💼", "حوالة") { hawalaChoiceBoxId = activeBox.id }
                        CashboxTopActionBtn("💱", "صرف") { onOpenExchange(activeBox.id) }
                        CashboxTopActionBtn("⇄", "ترحيل") { boxTransferSrcId = activeBox.id }
                        CashboxTopActionBtn("🖨️", "طباعة") {
                            showPrintOptionsDialog = true
                        }
                    }
                }
            }

            // Detail Body (Cream background #F4EFDF)
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Gold-bordered Horizontal Multi-Currency Strip Card matching screenshot 61d0832f
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 2.dp
                    ) {
                        Column(modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text("🏦", fontSize = 18.sp)
                                Text(activeBox.name, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                verticalAlignment = Alignment.Top
                            ) {
                                store.currencies.forEachIndexed { idx, cur ->
                                    val cIn = round2(boxTxns.filter {
                                        if (cur.name == base) (it.currency.isBlank() || it.currency == base) && it.units == null && it.amount > 0
                                        else it.currency == cur.name && (it.units ?: 0.0) > 0
                                    }.sumOf { if (cur.name == base) it.amount else (it.units ?: 0.0) })
                                    val cOut = round2(boxTxns.filter {
                                        if (cur.name == base) (it.currency.isBlank() || it.currency == base) && it.units == null && it.amount < 0
                                        else it.currency == cur.name && (it.units ?: 0.0) < 0
                                    }.sumOf { if (cur.name == base) -it.amount else -(it.units ?: 0.0) })
                                    val net = StoreRepository.boxCurrencyBalance(store, activeBox.id, cur.name)

                                    if (idx > 0) {
                                        Box(
                                            modifier = Modifier
                                                .width(1.dp)
                                                .height(54.dp)
                                                .background(Color(0xFFE3E5E9))
                                        )
                                    }
                                    CurrencyStripColumn(
                                        title = cur.name,
                                        mainValue = if (net == 0.0) "0" else "${if (net > 0) "لكم " else "عليكم "}${StoreRepository.fmtAmount(abs(net), if (cur.name == base) cur.name else "")}",
                                        subText = "لكم: ${StoreRepository.fmt(cIn)} · عليكم: ${StoreRepository.fmt(cOut)}",
                                        valueColor = if (net > 0) CashboxGreenText else if (net < 0) CashboxRedText else Color(0xFF1E293B)
                                    )
                                }

                                // فوارق الصرف column
                                Box(Modifier.width(1.dp).height(54.dp).background(Color(0xFFE3E5E9)))
                                CurrencyStripColumn(
                                    title = "فوارق الصرف",
                                    mainValue = StoreRepository.fmtAmount(abs(totalFxDiff), base),
                                    subText = "لكم: ${StoreRepository.fmt(if (totalFxDiff > 0) totalFxDiff else 0.0)} · عليكم: ${StoreRepository.fmt(if (totalFxDiff < 0) -totalFxDiff else 0.0)}",
                                    valueColor = if (totalFxDiff > 0) CashboxGreenText else if (totalFxDiff < 0) CashboxRedText else Color(0xFF1E293B)
                                )

                                // الناتج لجميع العملات column
                                Box(Modifier.width(1.dp).height(54.dp).background(Color(0xFFE3E5E9)))
                                CurrencyStripColumn(
                                    title = "الناتج لجميع العملات",
                                    mainValue = StoreRepository.fmtAmount(abs(allCurTotal), base),
                                    subText = if (allCurTotal >= 0) "لكم" else "عليكم",
                                    valueColor = if (allCurTotal >= 0) CashboxGreenText else CashboxRedText,
                                    subColor = if (allCurTotal >= 0) CashboxGreenText else CashboxRedText
                                )
                            }
                        }
                    }
                }

                // Gold-bordered "عمليات الصندوق" Tabular Ledger Panel matching screenshot 61d0832f
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 2.dp
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("عمليات الصندوق", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
                                Text("${ledgerRows.size} سند", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
                            }
                            Spacer(Modifier.height(6.dp))

                            // Table header
                            Surface(
                                shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("النوع", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.weight(0.22f))
                                    Text("المبلغ", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.weight(0.24f))
                                    Text("البيان", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.weight(0.32f))
                                    Text("الرصيد التراكمي", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.weight(0.22f))
                                }
                            }

                            if (ledgerRows.isEmpty()) {
                                Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                                    Text("لا توجد عمليات مسجلة في هذا الصندوق", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                                }
                            } else {
                                ledgerRows.forEachIndexed { idx, (t, runBal) ->
                                    val isIn = t.amount >= 0
                                    val amtColor = if (isIn) CashboxGreenText else CashboxRedText
                                    val typeTitle = if (isIn) "لكم" else "عليكم"
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(if (idx % 2 == 1) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface)
                                            .padding(vertical = 10.dp, horizontal = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(0.22f),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(typeTitle, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = amtColor)
                                            Text(t.date, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                        }
                                        Text(
                                            text = StoreRepository.fmtAmount(abs(t.amount), base),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 11.sp,
                                            color = amtColor,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.weight(0.24f).padding(horizontal = 2.dp)
                                        )
                                        Text(
                                            text = t.ref.ifBlank { t.type },
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.weight(0.32f).padding(horizontal = 3.dp)
                                        )
                                        Text(
                                            text = StoreRepository.fmtAmount(runBal, base),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.weight(0.22f).padding(horizontal = 2.dp)
                                        )
                                    }
                                    if (idx < ledgerRows.lastIndex) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Long-press sheet for cashbox card
    lpBox?.let { box ->
        LongPressSheetDialog(
            title = box.name,
            items = listOf(
                LpSheetItem("📋", "فتح عمليات الصندوق") { activeBoxId = box.id },
                LpSheetItem("✏️", "تعديل اسم الصندوق") { renameBoxTarget = box },
                LpSheetItem("🗑️", "مسح الصندوق", danger = true) {
                    val err = StoreRepository.deleteCashbox(box.id)
                    if (err != null) StoreRepository.showToast(err)
                    else StoreRepository.showToast("تم مسح الصندوق")
                }
            ),
            onDismiss = { lpBox = null }
        )
    }

    if (showAddBox) {
        var name by remember { mutableStateOf("") }
        var opening by remember { mutableStateOf("0") }
        AlertDialog(
            onDismissRequest = { showAddBox = false },
            title = { Text("＋ صندوق جديد") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it.toEnglishDigits() }, label = { Text("اسم الصندوق") }, singleLine = true)
                    OutlinedTextField(value = opening, onValueChange = { opening = it.toEnglishDigits() }, label = { Text("الرصيد الافتتاحي") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isBlank()) return@Button
                    StoreRepository.update { st ->
                        st.cashboxes.add(Cashbox(System.currentTimeMillis(), name.trim(), opening.toDoubleOrNull() ?: 0.0, scope))
                    }
                    showAddBox = false
                    StoreRepository.showToast("تم إنشاء الصندوق")
                }) { Text("إنشاء") }
            },
            dismissButton = { TextButton(onClick = { showAddBox = false }) { Text("إلغاء") } }
        )
    }

    boxTransferSrcId?.let { srcId ->
        BoxTransferDialog(
            srcBoxId = srcId,
            onDismiss = { boxTransferSrcId = null }
        )
    }

    hawalaChoiceBoxId?.let { boxId ->
        HawalaChoiceDialog(
            onSelectKind = { kind ->
                hawalaChoiceBoxId = null
                onOpenRemit(kind, boxId)
            },
            onDismiss = { hawalaChoiceBoxId = null }
        )
    }

    renameBoxTarget?.let { box ->
        var name by remember(box.id) { mutableStateOf(box.name) }
        AlertDialog(
            onDismissRequest = { renameBoxTarget = null },
            title = { Text("تعديل اسم الصندوق") },
            text = { OutlinedTextField(value = name, onValueChange = { name = it.toEnglishDigits() }, label = { Text("الاسم") }, singleLine = true) },
            confirmButton = {
                Button(onClick = {
                    if (name.isBlank()) return@Button
                    StoreRepository.update { st ->
                        st.cashboxes.find { it.id == box.id }?.name = name.trim()
                    }
                    renameBoxTarget = null
                    StoreRepository.showToast("تم تعديل الاسم")
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { renameBoxTarget = null }) { Text("إلغاء") } }
        )
    }

    if (showPrintOptionsDialog && activeBox != null) {
        CashboxPrintOptionsDialog(
            store = store,
            box = activeBox,
            onDismiss = { showPrintOptionsDialog = false },
            onPrint = { fromDate, toDate, selectedCurrencies ->
                showPrintOptionsDialog = false
                val html = PrintHtmlTemplates.buildCashboxCurrenciesHtml(
                    store = store,
                    box = activeBox,
                    fromDate = fromDate,
                    toDate = toDate,
                    selectedCurrencies = selectedCurrencies
                )
                AndroidActions.printHtml(context, "كشف العملات — ${activeBox.name}", html, store.settings)
            }
        )
    }
}

@Composable
private fun CashboxPrintOptionsDialog(
    store: YafaceStore,
    box: Cashbox,
    onDismiss: () -> Unit,
    onPrint: (fromDate: String, toDate: String, selectedCurrencies: List<String>) -> Unit
) {
    val boxBase = StoreRepository.boxBase(store, box.id)
    val entries = remember(store.cash, box.id) { store.cash.filter { it.boxId == box.id } }
    val allCurrencies = remember(entries, store.currencies, boxBase) {
        val list = mutableListOf<String>()
        entries.forEach { t ->
            val c = t.currency.ifBlank { boxBase }
            if (c.isNotBlank() && c !in list) list.add(c)
        }
        store.currencies.forEach { c ->
            if (c.name.isNotBlank() && c.name !in list) list.add(c.name)
        }
        if (boxBase.isNotBlank() && boxBase !in list) list.add(0, boxBase)
        list
    }
    val dateKeys = remember(entries) {
        entries.map { PrintHtmlTemplates.cbvDateKey(it.date) }.filter { it.length == 8 }.sorted()
    }
    val defaultFrom = remember(dateKeys) {
        dateKeys.firstOrNull()?.let { "${it.substring(0, 4)}-${it.substring(4, 6)}-${it.substring(6, 8)}" } ?: todayIso()
    }
    val defaultTo = remember(dateKeys) {
        dateKeys.lastOrNull()?.let { "${it.substring(0, 4)}-${it.substring(4, 6)}-${it.substring(6, 8)}" } ?: todayIso()
    }

    var selected by remember(allCurrencies) { mutableStateOf(allCurrencies.toSet()) }
    var fromDate by remember(defaultFrom) { mutableStateOf(defaultFrom) }
    var toDate by remember(defaultTo) { mutableStateOf(defaultTo) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 500.dp)
                .heightIn(max = 640.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 10.dp
        ) {
            Column {
                // Header unified with active app theme
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(themeHeaderHorizontalBrush())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "إعداد طباعة كشف الصندوق",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("cashbox_print_close_button")
                    ) {
                        Text("×", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("تحديد العملات التي تريد طباعتها", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = Color(0xFF172536))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { selected = allCurrencies.toSet() },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("cashbox_print_select_all")
                        ) {
                            Text("تحديد الكل", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = { selected = emptySet() },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("cashbox_print_clear_all")
                        ) {
                            Text("إلغاء التحديد", fontSize = 12.sp)
                        }
                    }

                    if (allCurrencies.isEmpty()) {
                        Text("لا توجد عملات مسجلة", fontSize = 12.sp, color = TextMutedLight)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            allCurrencies.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pair.forEach { cur ->
                                        val isChecked = cur in selected
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .clickable {
                                                    selected = if (isChecked) selected - cur else selected + cur
                                                },
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            border = BorderStroke(1.dp, if (isChecked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Checkbox(
                                                    checked = isChecked,
                                                    onCheckedChange = { checked ->
                                                        selected = if (checked) selected + cur else selected - cur
                                                    }
                                                )
                                                Text(cur, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    Text("تحديد الفترة", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = Color(0xFF172536))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VoucherDatePickerField(
                            label = "من تاريخ",
                            dateIso = fromDate,
                            onDateSelected = { fromDate = it },
                            useCreamStyle = false,
                            modifier = Modifier.weight(1f),
                            testTag = "cashbox_print_from_date"
                        )
                        VoucherDatePickerField(
                            label = "إلى تاريخ",
                            dateIso = toDate,
                            onDateSelected = { toDate = it },
                            useCreamStyle = false,
                            modifier = Modifier.weight(1f),
                            testTag = "cashbox_print_to_date"
                        )
                    }
                }

                HorizontalDivider(color = Color(0xFFEDF0F4))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("cashbox_print_cancel")
                    ) {
                        Text("إلغاء", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            if (selected.isEmpty()) {
                                StoreRepository.showToast("حدد عملة واحدة على الأقل")
                                return@Button
                            }
                            if (fromDate.isNotBlank() && toDate.isNotBlank() && fromDate > toDate) {
                                StoreRepository.showToast("تاريخ البداية يجب أن يسبق تاريخ النهاية")
                                return@Button
                            }
                            onPrint(fromDate.trim(), toDate.trim(), allCurrencies.filter { it in selected })
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GreenSuccess),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("cashbox_print_submit")
                    ) {
                        Text("🖨️ طباعة", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun CashboxSummaryPill(
    label: String,
    value: String,
    valueColor: Color,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(17.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (selected) 2.5.dp else 1.5.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            Text(value, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = valueColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun CashboxCardActionBtn(
    text: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .heightIn(min = 42.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(11.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 2.dp, vertical = 6.dp)) {
            Text(
                text = text,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CashboxTopActionBtn(
    emoji: String,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .widthIn(min = 42.dp)
            .height(44.dp)
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(9.dp),
        color = Color.White.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(emoji, fontSize = 14.sp, lineHeight = 14.sp)
            Text(label, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
        }
    }
}

@Composable
private fun CurrencyStripColumn(
    title: String,
    mainValue: String,
    subText: String,
    valueColor: Color,
    subColor: Color = TextMutedLight
) {
    Column(
        modifier = Modifier
            .widthIn(min = 96.dp, max = 140.dp)
            .padding(horizontal = 8.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(title, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = TextMutedLight, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(mainValue, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = valueColor, textAlign = TextAlign.Center, maxLines = 2)
        Text(subText, fontSize = 9.sp, color = subColor, textAlign = TextAlign.Center, maxLines = 2)
    }
}
