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
import androidx.compose.foundation.lazy.itemsIndexed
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
import kotlin.math.max

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WarehousesScreen(onBack: () -> Unit) {
    val store by StoreRepository.store.collectAsState()
    val haptic = LocalHapticFeedback.current

    var selectedGroupId by remember { mutableStateOf<String?>(null) }
    var detailDayId by remember { mutableStateOf<Long?>(null) }
    var itemsDayId by remember { mutableStateOf<Long?>(null) }

    var showAddGroup by remember { mutableStateOf(false) }
    var editingGroup by remember { mutableStateOf<DayGroup?>(null) }
    var lpGroup by remember { mutableStateOf<DayGroup?>(null) }

    var showAddDay by remember { mutableStateOf(false) }
    var editingDay by remember { mutableStateOf<WarehouseDay?>(null) }
    var lpDay by remember { mutableStateOf<WarehouseDay?>(null) }

    val selectedGroup = store.dayGroups.find { it.id == selectedGroupId }

    BackHandler {
        when {
            detailDayId != null -> detailDayId = null
            itemsDayId != null -> itemsDayId = null
            selectedGroup != null -> selectedGroupId = null
            else -> onBack()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (selectedGroup == null) {
            // ===== DAY GROUPS VIEW matching video 00:16-00:20 =====
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("مجموعات الأيام", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onBackground)
                Button(
                    onClick = { showAddGroup = true },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("＋ إضافة مجموعة", fontWeight = FontWeight.Bold)
                }
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(store.dayGroups, key = { it.id }) { g ->
                    val cnt = store.warehouses.count { it.groupId == g.id }
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 136.dp)
                            .combinedClickable(
                                onClick = { selectedGroupId = g.id },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    lpGroup = g
                                }
                            ),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 2.dp
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("📁", fontSize = 26.sp)
                            }
                            Text(g.name, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurface)
                            if (g.start.isNotBlank() && g.end.isNotBlank()) {
                                Text(
                                    "${formatDmySlash(g.start)} ← ${formatDmySlash(g.end)}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                            val linkedCount = g.accountIds.size
                            Text(
                                if (linkedCount > 0) "$cnt يوم • $linkedCount بياع" else "$cnt يوم",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        } else {
            // ===== DAYS TABLE inside Group matching video 00:10-00:15 =====
            val days = store.warehouses.filter { it.groupId == selectedGroup.id }.sortedBy { it.date }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .clickable { selectedGroupId = null },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Box(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
                        Text("← رجوع للمجموعات", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
                Button(
                    onClick = { showAddDay = true },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("＋ يوم جديد داخل المجموعة", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }

            Column {
                Text(selectedGroup.name, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = Color(0xFF172536))
                if (selectedGroup.start.isNotBlank() && selectedGroup.end.isNotBlank()) {
                    Text(
                        "من ${formatDmySlash(selectedGroup.start)} إلى ${formatDmySlash(selectedGroup.end)}",
                        fontSize = 12.sp,
                        color = TextMutedLight
                    )
                }
            }

            // Tabular card: اسم يوم | العدد المتوفر | إجراء (2 buttons per row)
            Surface(
                modifier = Modifier.fillMaxWidth().weight(1f),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 2.dp
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Header bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(vertical = 10.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("اسم يوم", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.36f))
                        Text("العدد المتوفر", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.weight(0.18f))
                        Text("إجراء", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.weight(0.46f))
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    if (days.isEmpty()) {
                        Box(Modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
                            Text("لا توجد أيام مضافة في هذه المجموعة", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                        }
                    } else {
                        LazyColumn(modifier = Modifier.weight(1f)) {
                            itemsIndexed(days, key = { _, d -> d.id }) { idx, day ->
                                val availItemsCount = store.items.count { StoreRepository.qtyInDay(it, day.id) > 0.0 }
                                val bg = if (idx % 2 == 1) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(bg)
                                        .combinedClickable(
                                            onClick = { detailDayId = day.id },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                lpDay = day
                                            }
                                        )
                                        .padding(horizontal = 8.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = day.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(0.36f)
                                    )
                                    Text(
                                        text = "$availItemsCount",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(0.18f)
                                    )
                                    Column(
                                        modifier = Modifier.weight(0.46f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 36.dp)
                                                .clickable { detailDayId = day.id },
                                            shape = RoundedCornerShape(9.dp),
                                            color = MaterialTheme.colorScheme.primary
                                        ) {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)) {
                                                Text("مشتريات ومخروجات", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 10.sp, maxLines = 1)
                                            }
                                        }
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 36.dp)
                                                .clickable { itemsDayId = day.id },
                                            shape = RoundedCornerShape(9.dp),
                                            color = MaterialTheme.colorScheme.primary
                                        ) {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)) {
                                                Text("عرض اسم الشروات", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 10.sp, maxLines = 1)
                                            }
                                        }
                                    }
                                }
                                HorizontalDivider(color = LineLight)
                            }
                        }
                    }
                }
            }
        }
    }

    // ===== Long-Press Action Sheet for Day Group (video 00:17-00:20) =====
    lpGroup?.let { g ->
        LongPressSheetDialog(
            title = g.name,
            items = listOf(
                LpSheetItem("✏️", "تعديل") { editingGroup = g },
                LpSheetItem("🗑️", "مسح", danger = true) {
                    val err = StoreRepository.deleteDayGroup(g.id)
                    if (err != null) StoreRepository.showToast(err)
                    else {
                        if (selectedGroupId == g.id) selectedGroupId = null
                        StoreRepository.showToast("تم مسح المجموعة")
                    }
                }
            ),
            onDismiss = { lpGroup = null }
        )
    }

    // ===== Long-Press Action Sheet for Day Row (video 00:11-00:13) =====
    lpDay?.let { day ->
        LongPressSheetDialog(
            title = day.name,
            items = listOf(
                LpSheetItem("✏️", "تعديل") { editingDay = day },
                LpSheetItem("🗑️", "مسح", danger = true) {
                    val err = StoreRepository.deleteDay(day.id)
                    if (err != null) StoreRepository.showToast(err)
                    else StoreRepository.showToast("تم مسح اليوم")
                }
            ),
            onDismiss = { lpDay = null }
        )
    }

    // ===== Add / Edit Day Group Dialog =====
    if (showAddGroup || editingGroup != null) {
        val editing = editingGroup
        var name by remember(editing) { mutableStateOf(editing?.name ?: "") }
        var start by remember(editing) { mutableStateOf(editing?.start?.ifBlank { todayIso() } ?: todayIso()) }
        var end by remember(editing) { mutableStateOf(editing?.end?.ifBlank { todayIso() } ?: todayIso()) }
        var selectedAccountIds by remember(editing) { mutableStateOf(editing?.accountIds?.toSet() ?: emptySet()) }
        val rangePreview = remember(start, end) {
            StoreRepository.expandDateRange(start, end)
        }
        AlertDialog(
            onDismissRequest = { showAddGroup = false; editingGroup = null },
            title = { Text(if (editing == null) "إضافة مجموعة أيام" else "تعديل مجموعة الأيام") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    OutlinedTextField(value = name, onValueChange = { name = it.toEnglishDigits() }, label = { Text("اسم المجموعة *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    VoucherDatePickerField(
                        label = "تاريخ البداية",
                        dateIso = start,
                        onDateSelected = {
                            start = it
                            if (end.isNotBlank() && end < it) end = it
                        },
                        useCreamStyle = false,
                        testTag = "day_group_start_date"
                    )
                    VoucherDatePickerField(
                        label = "تاريخ النهاية",
                        dateIso = end,
                        onDateSelected = { end = it },
                        useCreamStyle = false,
                        testTag = "day_group_end_date"
                    )
                    rangePreview.fold(
                        onSuccess = { dates ->
                            if (dates.isNotEmpty()) {
                                val existingDates = store.warehouses.map { it.date }.toSet()
                                val newCount = dates.count { it !in existingDates }
                                val msg = if (editing == null) {
                                    "سيتم إنشاء ${dates.size} يوم تلقائياً بالترتيب داخل المجموعة" +
                                        if (newCount < dates.size) " (${dates.size - newCount} موجود مسبقاً)" else ""
                                } else {
                                    if (newCount > 0) "سيتم إنشاء $newCount يوم ناقص تلقائياً داخل المجموعة"
                                    else "جميع أيام النطاق (${dates.size} يوم) مضافة مسبقاً"
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = msg,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        },
                        onFailure = { err ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFFFEFEF),
                                border = BorderStroke(1.dp, Color(0xFFF3B8B8)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = err.message ?: "نطاق التاريخ غير صالح",
                                    fontSize = 12.sp,
                                    color = RedDanger,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }
                        }
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "نسخ المجموعة لحسابات البياعين:",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color(0xFF172536)
                    )
                    if (store.customers.isEmpty()) {
                        Text("لا توجد حسابات بياعين بعد", fontSize = 12.sp, color = TextMutedLight)
                    } else {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFF8FAFC),
                            border = BorderStroke(1.dp, Color(0xFFD5DCE6)),
                            modifier = Modifier.fillMaxWidth().heightIn(max = 180.dp)
                        ) {
                            Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(vertical = 4.dp)) {
                                store.customers.forEach { c ->
                                    val cid = c.id.toString()
                                    val checked = cid in selectedAccountIds
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clickable {
                                                selectedAccountIds = if (checked) selectedAccountIds - cid else selectedAccountIds + cid
                                            }
                                            .padding(horizontal = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = checked,
                                            onCheckedChange = { isChecked ->
                                                selectedAccountIds = if (isChecked) selectedAccountIds + cid else selectedAccountIds - cid
                                            }
                                        )
                                        Text(c.name, fontSize = 13.sp, color = Color(0xFF172536))
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isBlank()) {
                        StoreRepository.showToast("أدخل اسم المجموعة")
                        return@Button
                    }
                    val pickedList = selectedAccountIds.toList()
                    if (editing != null) {
                        StoreRepository.editDayGroup(editing.id, name, start, end, accountIds = pickedList)
                            .onSuccess { (created, _) ->
                                editingGroup = null
                                StoreRepository.showToast(
                                    if (created > 0) "تم تعديل المجموعة وإضافة $created يوم تلقائياً"
                                    else "تم تعديل المجموعة"
                                )
                            }
                            .onFailure { StoreRepository.showToast(it.message ?: "تعذر تعديل المجموعة") }
                    } else {
                        StoreRepository.createDayGroupWithDays(name, start, end, pickedList)
                            .onSuccess { (created, skipped) ->
                                showAddGroup = false
                                val msg = when {
                                    created > 0 && skipped > 0 -> "تمت إضافة المجموعة وإنشاء $created يوم ($skipped موجود مسبقاً)"
                                    created > 0 -> "تمت إضافة المجموعة وإنشاء $created يوم تلقائياً بالترتيب"
                                    else -> "تمت إضافة مجموعة الأيام"
                                }
                                StoreRepository.showToast(msg)
                            }
                            .onFailure { StoreRepository.showToast(it.message ?: "تعذر إضافة المجموعة") }
                    }
                }) { Text("حفظ المجموعة") }
            },
            dismissButton = { TextButton(onClick = { showAddGroup = false; editingGroup = null }) { Text("إلغاء") } }
        )
    }

    // ===== Add / Edit Day Dialog =====
    if ((showAddDay && selectedGroup != null) || editingDay != null) {
        val editing = editingDay
        var date by remember(editing) { mutableStateOf(editing?.date ?: todayIso()) }
        var location by remember(editing) { mutableStateOf(editing?.location ?: "الرئيسي") }
        val groupForDay = editing?.groupId ?: selectedGroup?.id ?: store.dayGroups.first().id
        var chosenGroup by remember(editing) { mutableStateOf(store.dayGroups.find { it.id == groupForDay }) }
        val previewName = arabicDayNameFromDate(date)

        AlertDialog(
            onDismissRequest = { showAddDay = false; editingDay = null },
            title = { Text(if (editing == null) "إضافة يوم جديد" else "تعديل اليوم") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VoucherDatePickerField(
                        label = "التاريخ",
                        dateIso = date,
                        onDateSelected = { date = it },
                        useCreamStyle = false,
                        testTag = "add_edit_day_date"
                    )
                    Text("الاسم التلقائي: $previewName", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    YafaceDropdown("المجموعة", store.dayGroups, chosenGroup, { it.name }, { chosenGroup = it })
                    OutlinedTextField(value = location, onValueChange = { location = it.toEnglishDigits() }, label = { Text("الموقع (اختياري)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val grp = chosenGroup ?: return@Button
                    if (editing != null) {
                        val err = StoreRepository.editDay(editing.id, date.trim(), previewName, location, grp.id)
                        if (err != null) StoreRepository.showToast(err)
                        else {
                            editingDay = null
                            StoreRepository.showToast("تم تعديل اليوم")
                        }
                    } else {
                        if ((grp.start.isNotBlank() && date.trim() < grp.start) || (grp.end.isNotBlank() && date.trim() > grp.end)) {
                            StoreRepository.showToast("التاريخ خارج نطاق المجموعة المختارة")
                            return@Button
                        }
                        if (store.warehouses.any { it.date == date.trim() }) {
                            StoreRepository.showToast("يوجد يوم مسجل بهذا التاريخ مسبقاً")
                            return@Button
                        }
                        StoreRepository.update { st ->
                            st.warehouses.add(WarehouseDay(System.currentTimeMillis(), previewName, date.trim(), location.trim(), grp.id))
                        }
                        showAddDay = false
                        StoreRepository.showToast("تمت إضافة اليوم")
                    }
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showAddDay = false; editingDay = null }) { Text("إلغاء") } }
        )
    }

    // ===== Full Tabular Day Detail Modal (matching video 00:00-00:09) =====
    detailDayId?.let { dId ->
        DayDetailModal(dayId = dId, onDismiss = { detailDayId = null })
    }

    // ===== Warehouse Items Modal (عرض اسم الشروات) =====
    itemsDayId?.let { dId ->
        WarehouseItemsModal(dayId = dId, onDismiss = { itemsDayId = null })
    }
}

@Composable
fun ItemsScreen(onBack: () -> Unit) {
    val store by StoreRepository.store.collectAsState()
    val base = store.settings.currency
    var selectedGroup by remember { mutableStateOf<ItemGroup?>(null) }
    var search by remember { mutableStateOf("") }
    var showAddGroup by remember { mutableStateOf(false) }
    var editItem by remember { mutableStateOf<StoreItem?>(null) }
    var showItemModal by remember { mutableStateOf(false) }

    BackHandler {
        if (selectedGroup != null) selectedGroup = null else onBack()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (selectedGroup == null) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("مجموعات اسم الشروات", fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                Button(onClick = { showAddGroup = true }) { Text("＋ إضافة مجموعة") }
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(store.itemGroups) { g ->
                    val count = store.items.count { it.category == g.name }
                    GoldBorderCard(onClick = { selectedGroup = g }) {
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("📁", fontSize = 30.sp)
                            Text(g.name, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                            Text("الوحدة: ${g.unit} — $count صنف", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        } else {
            val g = selectedGroup!!
            val items = store.items.filter {
                it.category == g.name &&
                    (search.isBlank() || it.name.contains(search, ignoreCase = true) || it.barcode.contains(search))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                OutlinedButton(onClick = { selectedGroup = null }) { Text("← المجموعات") }
                Button(onClick = { editItem = null; showItemModal = true }) { Text("＋ إضافة صنف") }
            }
            OutlinedTextField(value = search, onValueChange = { search = it.toEnglishDigits() }, label = { Text("بحث باسم الصنف أو الباركود") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(items) { itm ->
                    GoldBorderCard(onClick = { editItem = itm; showItemModal = true }) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text(itm.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("الباركود: ${itm.barcode.ifBlank { "—" }} | الرصيد: ${StoreRepository.fmt(StoreRepository.totalQty(itm))} ${itm.unit}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("شراء: ${StoreRepository.fmt(itm.cost)}", fontSize = 11.sp)
                                Text("بيع: ${StoreRepository.fmtAmount(itm.price, base)}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddGroup) {
        var name by remember { mutableStateOf("") }
        var unit by remember { mutableStateOf(store.measureUnits.firstOrNull() ?: "حبة") }
        AlertDialog(
            onDismissRequest = { showAddGroup = false },
            title = { Text("إضافة مجموعة أصناف") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it.toEnglishDigits() }, label = { Text("اسم المجموعة *") })
                    YafaceDropdown("وحدة القياس", store.measureUnits, unit, { it }, { unit = it })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isBlank()) return@Button
                    StoreRepository.update { st ->
                        st.itemGroups.add(ItemGroup("grp-${System.currentTimeMillis()}", name.trim(), unit))
                    }
                    showAddGroup = false
                    StoreRepository.showToast("تمت إضافة المجموعة")
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showAddGroup = false }) { Text("إلغاء") } }
        )
    }

    if (showItemModal) {
        val itm = editItem
        var name by remember(itm) { mutableStateOf(itm?.name ?: "") }
        var barcode by remember(itm) { mutableStateOf(itm?.barcode ?: "") }
        var unit by remember(itm) { mutableStateOf(itm?.unit ?: selectedGroup?.unit ?: "حبة") }
        var cost by remember(itm) { mutableStateOf(itm?.cost?.toString() ?: "0") }
        var margin by remember(itm) { mutableStateOf(itm?.margin?.toString() ?: "0") }
        var qtyStr by remember(itm) { mutableStateOf(if (itm != null) StoreRepository.totalQty(itm).toString() else "0") }
        var minStr by remember(itm) { mutableStateOf(itm?.min?.toString() ?: "5") }
        val calcPrice = StoreRepository.calcSalePrice(cost.toDoubleOrNull() ?: 0.0, margin.toDoubleOrNull() ?: 0.0)

        AlertDialog(
            onDismissRequest = { showItemModal = false },
            title = { Text(if (itm == null) "إضافة صنف جديد" else "تعديل الصنف") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    OutlinedTextField(value = name, onValueChange = { name = it.toEnglishDigits() }, label = { Text("اسم الصنف *") })
                    OutlinedTextField(value = barcode, onValueChange = { barcode = it.toEnglishDigits() }, label = { Text("الباركود") })
                    YafaceDropdown("الوحدة", store.measureUnits, unit, { it }, { unit = it })
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = cost, onValueChange = { cost = it.toEnglishDigits() }, label = { Text("التكلفة") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = margin, onValueChange = { margin = it.toEnglishDigits() }, label = { Text("نسبة الربح %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    }
                    Text("سعر البيع المحسوب: ${StoreRepository.fmtAmount(calcPrice, base)}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (itm == null) {
                            OutlinedTextField(value = qtyStr, onValueChange = { qtyStr = it.toEnglishDigits() }, label = { Text("الرصيد الافتتاحي") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                        }
                        OutlinedTextField(value = minStr, onValueChange = { minStr = it.toEnglishDigits() }, label = { Text("حد التنبيه") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isBlank()) { StoreRepository.showToast("أدخل اسم الصنف"); return@Button }
                    val c = cost.toDoubleOrNull() ?: 0.0
                    val m = margin.toDoubleOrNull() ?: 0.0
                    val cat = selectedGroup?.name ?: itm?.category ?: "عام"
                    StoreRepository.update { st ->
                        if (itm == null) {
                            val id = System.currentTimeMillis()
                            val firstWh = st.warehouses.firstOrNull()?.id ?: 1L
                            val q = qtyStr.toDoubleOrNull() ?: 0.0
                            st.items.add(StoreItem(id, name.trim(), barcode.trim(), cat, unit, c, m, StoreRepository.calcSalePrice(c, m), minStr.toDoubleOrNull() ?: 5.0, mutableMapOf(firstWh to q)))
                            if (q > 0) StoreRepository.addMovement(st, "رصيد افتتاحي", id, firstWh, q, 0.0, "إضافة صنف")
                        } else {
                            st.items.find { it.id == itm.id }?.let { x ->
                                x.name = name.trim(); x.barcode = barcode.trim(); x.unit = unit; x.cost = c; x.margin = m; x.price = StoreRepository.calcSalePrice(c, m); x.min = minStr.toDoubleOrNull() ?: 5.0
                            }
                        }
                    }
                    showItemModal = false
                    StoreRepository.showToast("تم حفظ الصنف")
                }) { Text("حفظ الصنف") }
            },
            dismissButton = { TextButton(onClick = { showItemModal = false }) { Text("إلغاء") } }
        )
    }
}

@Composable
fun TransfersScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val store by StoreRepository.store.collectAsState()
    var fromWh by remember { mutableStateOf(store.warehouses.firstOrNull()) }
    var toWh by remember { mutableStateOf(store.warehouses.getOrNull(1) ?: store.warehouses.firstOrNull()) }
    var item by remember { mutableStateOf(store.items.firstOrNull()) }
    var qtyStr by remember { mutableStateOf("1") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        GoldBorderCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("تحويل مخزني بين الأيام", fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    YafaceDropdown("من يوم", store.warehouses, fromWh, { it.name }, { fromWh = it }, Modifier.weight(1f))
                    YafaceDropdown("إلى يوم", store.warehouses, toWh, { it.name }, { toWh = it }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    YafaceDropdown("الصنف", store.items, item, { it.name }, { item = it }, Modifier.weight(1.3f))
                    OutlinedTextField(value = qtyStr, onValueChange = { qtyStr = it.toEnglishDigits() }, label = { Text("الكمية") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(0.7f), singleLine = true)
                }
                Button(onClick = {
                    val f = fromWh ?: return@Button
                    val t = toWh ?: return@Button
                    val itm = item ?: return@Button
                    val q = qtyStr.toDoubleOrNull() ?: 0.0
                    if (f.id == t.id || q <= 0.0) { StoreRepository.showToast("تحقق من الأيام والكمية"); return@Button }
                    val avail = StoreRepository.qtyInDay(itm, f.id)
                    if (!store.settings.negative && q > avail) { StoreRepository.showToast("الرصيد غير كافٍ ($avail)"); return@Button }
                    StoreRepository.update { st ->
                        val x = st.items.find { it.id == itm.id } ?: return@update
                        x.stock[f.id] = round2(max(0.0, (x.stock[f.id] ?: 0.0) - q))
                        x.stock[t.id] = round2((x.stock[t.id] ?: 0.0) + q)
                        st.transfers.add(StockTransfer(todayIso(), itm.id, itm.name, f.id, t.id, q))
                        StoreRepository.addMovement(st, "تحويل صادر", itm.id, f.id, 0.0, q, "إلى ${t.name}")
                        StoreRepository.addMovement(st, "تحويل وارد", itm.id, t.id, q, 0.0, "من ${f.name}")
                    }
                    StoreRepository.showToast("تم تنفيذ التحويل")
                }, modifier = Modifier.fillMaxWidth()) { Text("تنفيذ التحويل") }
            }
        }

        Text("سجل التحويلات (${store.transfers.size})", fontWeight = FontWeight.Bold)
        if (store.transfers.isEmpty()) {
            EmptyPlaceholder("🔄", "لا توجد تحويلات بين الايام بعد")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(store.transfers.reversed()) { tr ->
                    GoldBorderCard {
                        Text("${tr.itemName} — ${tr.qty}", fontWeight = FontWeight.Bold)
                        Text("${tr.date}: من ${StoreRepository.dayName(store, tr.fromWh)} إلى ${StoreRepository.dayName(store, tr.toWh)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
