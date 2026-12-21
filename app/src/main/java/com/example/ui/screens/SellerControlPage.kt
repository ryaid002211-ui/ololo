package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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

private val BranchGreen = Color(0xFF2E7D32)
private val BranchRed = Color(0xFFC0392B)

internal val CTL_TYPES = mapOf(
    "sales" to "لكم",
    "p1" to "أرباح وسحوبات 1",
    "p2" to "أرباح وسحوبات 2"
)

internal val CTL_TITLES = mapOf(
    "sales" to "حوالات المبيعات",
    "p1" to "الأرباح والسحوبات قسم المورد",
    "p2" to "الأرباح والسحوبات قسم البائع"
)

private data class ControlRow(
    val date: String,
    val type: String,
    val amount: Double,
    val debit: Double,
    val credit: Double,
    val note: String,
    val pending: Boolean,
    val groupId: String? = null,
    val balance: Double = 0.0
)

@Composable
fun SellerControlPage(
    customer: Account,
    store: YafaceStore,
    kind: String,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val baseCur = store.settings.currency.ifBlank { "ريال يمني" }
    val money: (Double) -> String = { v -> StoreRepository.fmtAmount(v, baseCur) }

    var ctlFrom by remember(kind, customer.id) { mutableStateOf("") }
    var ctlTo by remember(kind, customer.id) { mutableStateOf("") }
    var ctlSort by remember(kind, customer.id) { mutableStateOf("asc") }
    var pickingDateFor by remember { mutableStateOf<String?>(null) } // "from" or "to"
    var pendingPostTarget by remember { mutableStateOf<ControlRow?>(null) }

    val typeLabel = CTL_TYPES[kind] ?: ""
    val titleLabel = CTL_TITLES[kind] ?: ""
    val gs = remember(store.dayGroups, customer.id) { StoreRepository.copiedGroupsFor(store, customer) }
    val inRange: (String) -> Boolean = { d ->
        (ctlFrom.isBlank() || d >= ctlFrom) && (ctlTo.isBlank() || d <= ctlTo)
    }

    val posted = remember(customer.transactions, kind, ctlFrom, ctlTo) {
        val isSales = kind == "sales"
        customer.transactions
            .filter { t ->
                t.kind == kind ||
                    (isSales && t.type == "حوالات المبيعات") ||
                    (t.kind.isBlank() && t.type == typeLabel)
            }
            .map { t ->
                val v = abs(t.debit - t.credit)
                ControlRow(
                    date = t.date,
                    type = typeLabel,
                    amount = if (isSales) v else (t.debit - t.credit),
                    debit = if (isSales) 0.0 else t.debit,
                    credit = if (isSales) v else t.credit,
                    note = t.ref.ifBlank { t.note },
                    pending = false
                )
            }
            .filter { inRange(it.date) }
    }

    val pending = remember(gs, customer, store, kind, ctlFrom, ctlTo) {
        gs.filter { g -> customer.postedBranch["${kind}_${g.id}"] != true }
            .mapNotNull { g ->
                val a = StoreRepository.sellerControlAmount(kind, StoreRepository.calcSellerTransfer(store, customer, g))
                if (a.amount > 0.0) {
                    val d = if (a.isDebit) a.amount else 0.0
                    val cr = if (a.isDebit) 0.0 else a.amount
                    ControlRow(
                        date = g.end.ifBlank { todayIso() },
                        type = "$typeLabel (معلّق)",
                        amount = if (a.isDebit) a.amount else -a.amount,
                        debit = d,
                        credit = cr,
                        note = g.name,
                        pending = true,
                        groupId = g.id
                    )
                } else null
            }
            .filter { inRange(it.date) }
    }

    val sumD = remember(posted) { round2(posted.sumOf { it.debit }) }
    val sumC = remember(posted) { round2(posted.sumOf { it.credit }) }
    val shownRows = remember(posted, pending, ctlSort) {
        var run = 0.0
        val computed = (posted + pending)
            .sortedWith(compareBy<ControlRow> { it.date }.thenBy { if (it.pending) 1 else 0 })
            .map { r ->
                if (!r.pending) {
                    run = round2(run + r.debit - r.credit)
                    r.copy(balance = run)
                } else r
            }
        if (ctlSort == "asc") computed.sortedBy { it.date } else computed.sortedByDescending { it.date }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .statusBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header unified with active app theme
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = Color.Transparent,
            shadowElevation = 3.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(themeHeaderBrush())
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.15f))
                            .clickable(onClick = onBack)
                            .testTag("control_page_back_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            modifier = Modifier.size(42.dp),
                            shape = CircleShape,
                            color = Color.Transparent,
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
                    Text(
                        text = "$titleLabel — ${customer.name}",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable {
                                val html = PrintHtmlBusinessTemplates.buildSellerControlPageHtml(
                                    store = store,
                                    customer = customer,
                                    kind = kind,
                                    titleLabel = titleLabel,
                                    sumD = sumD,
                                    sumC = sumC,
                                    rows = shownRows.map { r ->
                                        PrintHtmlBusinessTemplates.CtlPrintRow(
                                            date = r.date,
                                            type = r.type,
                                            amount = r.amount,
                                            note = r.note,
                                            pending = r.pending,
                                            balance = r.balance
                                        )
                                    }
                                )
                                AndroidActions.printHtml(context, "${customer.name} — $titleLabel", html, store.settings)
                            }
                            .testTag("control_page_print_button"),
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("🖨 طباعة", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable {
                                val count = StoreRepository.postAllPendingSellerControl(customer.id, kind)
                                if (count > 0) StoreRepository.showToast("تم ترحيل $count مجموعة إلى حساب العميل")
                                else StoreRepository.showToast("لا توجد مبالغ معلّقة للترحيل")
                            }
                            .testTag("control_page_post_all_button"),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("＋ ترحيل المعلّق", color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        // 3 summary cards matching renderControlPage line 1608
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val isSales = kind == "sales"
            ControlSummaryCard(
                label = "الإجمالي عليكم",
                value = money(if (isSales) 0.0 else sumD),
                valueColor = BranchRed,
                modifier = Modifier.weight(1f)
            )
            ControlSummaryCard(
                label = "الإجمالي لكم",
                value = money(if (isSales) round2(sumD + sumC) else sumC),
                valueColor = BranchGreen,
                modifier = Modifier.weight(1f)
            )
            val net = round2(sumD - sumC)
            ControlSummaryCard(
                label = if (net == 0.0) "لا يوجد رصيد" else "الرصيد",
                value = money(abs(net)),
                valueColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
        }

        // Filter bar unified with active app theme
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primary.darken(0.72f)
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "ترتيب حسب التاريخ:",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    SortPillButton(
                        text = "↑ تصاعدي",
                        active = ctlSort == "asc",
                        onClick = { ctlSort = "asc" }
                    )
                    SortPillButton(
                        text = "↓ تنازلي",
                        active = ctlSort == "desc",
                        onClick = { ctlSort = "desc" }
                    )
                }

                // White split date range
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                    ) {
                        ControlDateSlot(
                            prefix = "من",
                            value = ctlFrom,
                            onClick = { pickingDateFor = "from" },
                            onClear = if (ctlFrom.isNotBlank()) ({ ctlFrom = "" }) else null,
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider(color = Color(0xFFD6C2A8), thickness = 1.dp)
                        ControlDateSlot(
                            prefix = "إلى",
                            value = ctlTo,
                            onClick = { pickingDateFor = "to" },
                            onClear = if (ctlTo.isNotBlank()) ({ ctlTo = "" }) else null,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Ledger table matching renderControlPage line 1610
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = Color.White,
            border = BorderStroke(1.dp, Color(0xFFDAD4C8))
        ) {
            Box(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                Column(modifier = Modifier.widthIn(min = 380.dp)) {
                    Row(
                        modifier = Modifier
                            .background(Color(0xFFF3EFE6))
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TableCellHeader("النوع", 120.dp)
                        TableCellHeader("المبلغ", 110.dp)
                        TableCellHeader("البيان", 120.dp)
                        TableCellHeader("الرصيد التراكمي", 120.dp)
                    }
                    HorizontalDivider(color = Color(0xFFE0D8C8))

                    if (shownRows.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp, horizontal = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "لا توجد حركات ضمن الفترة المحددة",
                                color = Color(0xFF64748B),
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        shownRows.forEachIndexed { idx, r ->
                            val rowBg = if (idx % 2 == 1) Color(0xFFFAF8F3) else Color.White
                            Row(
                                modifier = Modifier
                                    .background(rowBg)
                                    .alpha(if (r.pending) 0.65f else 1f)
                                    .clickable(enabled = r.pending && r.groupId != null) {
                                        pendingPostTarget = r
                                    }
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.width(120.dp)) {
                                    Text(
                                        r.type,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = Color(0xFF172536)
                                    )
                                    Text(
                                        formatDmySlash(r.date),
                                        fontSize = 10.sp,
                                        color = Color(0xFF718096)
                                    )
                                }
                                Text(
                                    money(abs(r.amount)),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF172536),
                                    modifier = Modifier.width(110.dp)
                                )
                                Text(
                                    r.note.ifBlank { "—" },
                                    fontSize = 12.sp,
                                    color = Color(0xFF334155),
                                    modifier = Modifier.width(120.dp)
                                )
                                Text(
                                    if (r.pending) "—" else money(if (kind == "sales") abs(r.balance) else r.balance),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (r.pending) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.width(120.dp)
                                )
                            }
                            HorizontalDivider(color = Color(0xFFEDE8DC))
                        }
                    }
                }
            }
        }
    }

    // Single pending group post confirmation
    pendingPostTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingPostTarget = null },
            title = { Text("ترحيل مجموعة معلّقة") },
            text = {
                Text("هل تريد ترحيل \"${target.note}\" بمبلغ ${money(abs(target.amount))} إلى حساب ${customer.name}؟")
            },
            confirmButton = {
                Button(
                    onClick = {
                        val gid = target.groupId
                        if (gid != null) {
                            val err = StoreRepository.postSellerControl(customer.id, kind, gid)
                            if (err != null) StoreRepository.showToast(err)
                            else StoreRepository.showToast("تم الترحيل إلى حساب العميل")
                        }
                        pendingPostTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = Color.White)
                ) { Text("ترحيل") }
            },
            dismissButton = {
                TextButton(onClick = { pendingPostTarget = null }) { Text("إلغاء") }
            }
        )
    }

    // Calendar-only date picker dialog (no manual input allowed)
    pickingDateFor?.let { slot ->
        val currentVal = if (slot == "from") ctlFrom else ctlTo
        EnglishDatePickerDialog(
            initialDateIso = currentVal.ifBlank { todayIso() },
            onDateSelected = { v ->
                if (slot == "from") ctlFrom = v else ctlTo = v
                pickingDateFor = null
            },
            onDismiss = { pickingDateFor = null },
            onClear = {
                if (slot == "from") ctlFrom = "" else ctlTo = ""
                pickingDateFor = null
            }
        )
    }
}

@Composable
private fun ControlSummaryCard(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                fontSize = 11.sp,
                color = Color(0xFF475569),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = value,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = valueColor,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SortPillButton(
    text: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (active) MaterialTheme.colorScheme.primaryContainer else Color.White.copy(alpha = 0.92f)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary.darken(0.60f),
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun ControlDateSlot(
    prefix: String,
    value: String,
    onClick: () -> Unit,
    onClear: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f)
        ) {
            Text(prefix, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Text(
                text = if (value.isBlank()) "اختر..." else formatDmySlash(value),
                color = if (value.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (onClear != null) {
            IconButton(
                onClick = onClear,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "مسح التاريخ",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
internal fun TableCellHeader(text: String, width: androidx.compose.ui.unit.Dp, align: TextAlign = TextAlign.Start) {
    Text(
        text = text,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = align,
        modifier = Modifier.width(width)
    )
}
