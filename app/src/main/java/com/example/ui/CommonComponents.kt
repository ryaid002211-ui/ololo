package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DayGroup
import com.example.data.WarehouseDay
import com.example.data.toEnglishDigits
import com.example.ui.theme.darken

@Composable
fun GradientPageHeader(
    title: String,
    subtitle: String? = null,
    startColor: Color = MaterialTheme.colorScheme.primary,
    endColor: Color = MaterialTheme.colorScheme.primary.darken(0.70f),
    onBack: (() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {}
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.linearGradient(listOf(startColor, endColor)))
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.16f))
                        .testTag("header_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "رجوع",
                        tint = Color.White
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                content = trailing
            )
        }
    }
}

@Composable
fun GoldBorderCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val cardModifier = if (onClick != null) modifier.clickable(onClick = onClick) else modifier
    Surface(
        modifier = cardModifier,
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(14.dp), content = content)
    }
}

@Composable
fun SummaryStatCard(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val bg = if (highlighted) valueColor.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surface
    val border = if (highlighted) valueColor else MaterialTheme.colorScheme.outlineVariant
    Surface(
        modifier = if (onClick != null) modifier.clickable(onClick = onClick) else modifier,
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(1.dp, border),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = value,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = valueColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun <T> YafaceDropdown(
    label: String,
    items: List<T>,
    selected: T?,
    itemLabel: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        OutlinedTextField(
            value = selected?.let(itemLabel) ?: "— اختر —",
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            trailingIcon = {
                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
            },
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled && items.isNotEmpty()) { expanded = true },
            singleLine = true,
            shape = RoundedCornerShape(10.dp)
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable(enabled = enabled && items.isNotEmpty()) { expanded = true }
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            items.forEach { item ->
                DropdownMenuItem(
                    text = { Text(itemLabel(item)) },
                    onClick = {
                        onSelect(item)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun DayGroupAndDaySelector(
    dayGroups: List<DayGroup>,
    days: List<WarehouseDay>,
    selectedDayId: Long,
    onSelectDay: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentDay = days.find { it.id == selectedDayId } ?: days.firstOrNull()
    var selectedGroupId by remember(dayGroups, currentDay?.groupId) {
        mutableStateOf(currentDay?.groupId ?: dayGroups.firstOrNull()?.id ?: "")
    }
    val groupDays = remember(days, selectedGroupId) {
        days.filter { it.groupId == selectedGroupId }.sortedBy { it.date }
    }
    val selectedGroup = dayGroups.find { it.id == selectedGroupId } ?: dayGroups.firstOrNull()
    val effectiveDay = groupDays.find { it.id == selectedDayId } ?: groupDays.firstOrNull()

    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        YafaceDropdown(
            label = "مجموعة الأيام",
            items = dayGroups,
            selected = selectedGroup,
            itemLabel = { g ->
                if (g.start.isNotBlank() && g.end.isNotBlank()) "${g.name} (${g.start} - ${g.end})" else g.name
            },
            onSelect = { g ->
                selectedGroupId = g.id
                days.filter { it.groupId == g.id }.minByOrNull { it.date }?.let { onSelectDay(it.id) }
            },
            modifier = Modifier.weight(1f)
        )
        YafaceDropdown(
            label = "اليوم",
            items = groupDays,
            selected = effectiveDay,
            itemLabel = { it.name },
            onSelect = { onSelectDay(it.id) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun EmptyPlaceholder(
    emoji: String,
    title: String,
    hint: String? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 28.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(RoundedCornerShape(34.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Text(text = emoji, fontSize = 30.sp)
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (!hint.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = hint,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

// ===== Shared Long-Press Action Sheet (#lpSheet) matching video 00:11-00:20 & style.css =====
data class LpSheetItem(
    val icon: String,
    val label: String,
    val danger: Boolean = false,
    val onClick: () -> Unit
)

@Composable
fun LongPressSheetDialog(
    title: String,
    items: List<LpSheetItem>,
    onDismiss: () -> Unit
) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                items.forEach { item ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clickable {
                                onDismiss()
                                item.onClick()
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = if (item.danger) com.example.ui.theme.LpSheetDangerBg else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (item.icon.isNotBlank()) {
                                Text(item.icon, fontSize = 18.sp)
                            }
                            Text(
                                text = item.label,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (item.danger) com.example.ui.theme.LpSheetDangerText else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable(onClick = onDismiss),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("إغلاق", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer, fontSize = 14.sp)
                        }
                    }
                }
            }
        }
    }
}

// ===== Shared Day-Detail Long-Press Box (#lpBox) matching video 00:02-00:08 & ui.js =====
data class LpBoxButton(
    val text: String,
    val style: String = "primary", // "primary", "green", "secondary"
    val onClick: () -> Unit
)

@Composable
fun LpBoxDialog(
    title: String,
    onDismiss: () -> Unit,
    buttons: List<LpBoxButton>,
    content: @Composable ColumnScope.() -> Unit = {}
) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 360.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 10.dp
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = title,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                content()
                buttons.forEach { btn ->
                    val bg = when (btn.style) {
                        "green" -> com.example.ui.theme.LpBoxGreen
                        "secondary" -> MaterialTheme.colorScheme.primaryContainer
                        "danger" -> com.example.ui.theme.LpBoxRed
                        else -> MaterialTheme.colorScheme.primary
                    }
                    val fg = if (btn.style == "secondary") MaterialTheme.colorScheme.onPrimaryContainer else Color.White
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable(onClick = btn.onClick),
                        shape = RoundedCornerShape(12.dp),
                        color = bg
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 12.dp, horizontal = 14.dp)) {
                            Text(btn.text, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = fg)
                        }
                    }
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable(onClick = onDismiss),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 12.dp, horizontal = 14.dp)) {
                        Text("رجوع", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }
        }
    }
}

// Format YYYY-MM-DD to DD-MM-YYYY matching dFmt in data.js
fun formatDmyDash(iso: String): String {
    val parts = iso.split("-")
    return if (parts.size == 3 && parts[0].length == 4) "${parts[2]}-${parts[1]}-${parts[0]}" else iso.ifBlank { "—" }
}

// Format YYYY-MM-DD to DD/MM/YYYY matching expenseDateLabel in data.js
fun formatDmySlash(iso: String): String {
    val parts = iso.split("-")
    return if (parts.size == 3 && parts[0].length == 4) "${parts[2]}/${parts[1]}/${parts[0]}" else iso.ifBlank { "—" }
}

// Arabic day name matching dayNameFromDate in data.js (e.g., يوم الاثنين، 21 ديسمبر 2026)
fun arabicDayNameFromDate(iso: String): String {
    return try {
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        val date = sdf.parse(iso) ?: return "يوم $iso"
        val out = java.text.SimpleDateFormat("EEEE، d MMMM yyyy", java.util.Locale("ar", "YE"))
        "يوم ${out.format(date)}".toEnglishDigits()
    } catch (_: Exception) {
        "يوم $iso"
    }
}

