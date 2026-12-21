package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.StoreRepository
import com.example.data.YafaceStore
import com.example.data.toEnglishDigits
import com.example.ui.theme.RedDanger
import com.example.ui.theme.themeHeaderBrush

@Composable
fun HomeTopBar(
    alertCount: Int,
    onOpenMenu: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenExchange: () -> Unit,
    onOpenQuickAdd: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(themeHeaderBrush())
            .statusBarsPadding()
            .heightIn(min = 58.dp)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Right side (RTL start): Hamburger menu + Title "الإداري برو _ للقات"
        IconButton(
            onClick = onOpenMenu,
            modifier = Modifier.testTag("open_nav_button")
        ) {
            Icon(
                imageVector = Icons.Default.Menu,
                contentDescription = "فتح القائمة",
                tint = Color.White,
                modifier = Modifier.size(28.dp)
            )
        }

        Text(
            text = "الإداري برو _ للقات",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 4.dp)
        )

        // Left side (RTL end): Search, Notifications, Currency Exchange, Quick Add (+)
        IconButton(
            onClick = onOpenSearch,
            modifier = Modifier.testTag("home_search_button")
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "بحث",
                tint = Color.White,
                modifier = Modifier.size(25.dp)
            )
        }

        Box(contentAlignment = Alignment.Center) {
            IconButton(
                onClick = onOpenNotifications,
                modifier = Modifier.testTag("home_notifications_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Notifications,
                    contentDescription = "التنبيهات",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
            if (alertCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 10.dp, end = 10.dp)
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF39A08))
                )
            }
        }

        IconButton(
            onClick = onOpenExchange,
            modifier = Modifier.testTag("home_exchange_button")
        ) {
            Icon(
                imageVector = Icons.Default.CurrencyExchange,
                contentDescription = "صرف العملات",
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }

        IconButton(
            onClick = onOpenQuickAdd,
            modifier = Modifier.testTag("home_quick_add_button")
        ) {
            Icon(
                imageVector = Icons.Default.AddCircle,
                contentDescription = "إضافة سريعة",
                tint = Color.White,
                modifier = Modifier.size(27.dp)
            )
        }
    }
}

private data class QuickSearchEntry(
    val icon: String,
    val title: String,
    val subtitle: String,
    val route: String
)

@Composable
fun HomeQuickSearchDialog(
    store: YafaceStore,
    onNavigate: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val allEntries = remember(store) {
        buildList {
            store.customers.forEach {
                add(QuickSearchEntry("🧑‍💼", it.name, "بياع • الرصيد: ${StoreRepository.fmt(it.balance)}", "customers"))
            }
            store.suppliers.forEach {
                add(QuickSearchEntry("📦", it.name, "مورد • الرصيد: ${StoreRepository.fmt(it.balance)}", "suppliers"))
            }
            store.expenseOwners.forEach {
                add(QuickSearchEntry("👷", it.name, "حساب مصروف • الرصيد: ${StoreRepository.fmt(it.balance)}", "expenseOwners"))
            }
            store.rentOwners.forEach {
                add(QuickSearchEntry("🚚", it.name, "حساب خرج جديد • الرصيد: ${StoreRepository.fmt(it.balance)}", "rentAccounts"))
            }
            store.items.forEach {
                add(QuickSearchEntry("🌿", it.name, "شروة • المتوفر: ${StoreRepository.fmt(StoreRepository.totalQty(it))} ${it.unit}", "items"))
            }
            store.warehouses.forEach {
                add(QuickSearchEntry("📆", it.name, "يوم • ${it.date}", "warehouses"))
            }
        }
    }
    val filtered = remember(query, allEntries) {
        val q = query.trim()
        if (q.isEmpty()) allEntries.take(15)
        else allEntries.filter { it.title.contains(q, ignoreCase = true) || it.subtitle.contains(q, ignoreCase = true) }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp).heightIn(max = 520.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("بحث سريع", fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = MaterialTheme.colorScheme.onSurface)
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it.toEnglishDigits() },
                    placeholder = { Text("ابحث عن بياع، مورد، شروة، يوم...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("لا توجد نتائج مطابقة", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filtered) { entry ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onDismiss()
                                        onNavigate(entry.route)
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(entry.icon, fontSize = 20.sp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(entry.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(entry.subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("إغلاق") }
                }
            }
        }
    }
}

private data class HomeAlertItem(
    val icon: String,
    val title: String,
    val detail: String,
    val isDanger: Boolean,
    val route: String
)

fun computeHomeAlerts(store: YafaceStore): List<Pair<String, Triple<String, String, Boolean>>> {
    val alerts = mutableListOf<Pair<String, Triple<String, String, Boolean>>>()
    store.items.forEach { item ->
        val qty = StoreRepository.totalQty(item)
        if (qty <= 0.0) {
            alerts.add("items" to Triple("نفاد صنف: ${item.name}", "الكمية الحالية: 0 ${item.unit}", true))
        } else if (qty <= item.min) {
            alerts.add("items" to Triple("مخزون منخفض: ${item.name}", "المتوفر: ${StoreRepository.fmt(qty)} (الحد: ${StoreRepository.fmt(item.min)})", false))
        }
    }
    store.customers.forEach { c ->
        if (c.creditLimit > 0.0 && c.balance > c.creditLimit) {
            alerts.add("customers" to Triple("تجاوز سقف المديونية: ${c.name}", "الرصيد: ${StoreRepository.fmt(c.balance)} / السقف: ${StoreRepository.fmt(c.creditLimit)}", true))
        }
        val pendingGroups = StoreRepository.copiedGroupsFor(store, c).count { g ->
            listOf("sales", "p1", "p2").any { k ->
                c.postedBranch["${k}_${g.id}"] != true &&
                    StoreRepository.sellerControlAmount(k, StoreRepository.calcSellerTransfer(store, c, g)).amount > 0.0
            }
        }
        if (pendingGroups > 0) {
            alerts.add("customers" to Triple("مبالغ معلّقة للترحيل: ${c.name}", "$pendingGroups مجموعة تنتظر الترحيل في المتحكم", false))
        }
    }
    return alerts
}

@Composable
fun HomeNotificationsDialog(
    store: YafaceStore,
    onNavigate: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val rawAlerts = remember(store) { computeHomeAlerts(store) }
    val items = remember(rawAlerts) {
        rawAlerts.map { (route, triple) ->
            HomeAlertItem(
                icon = if (triple.third) "⚠️" else "🔔",
                title = triple.first,
                detail = triple.second,
                isDanger = triple.third,
                route = route
            )
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp).heightIn(max = 500.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("التنبيهات والإشعارات", fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = MaterialTheme.colorScheme.onSurface)
                if (items.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("لا توجد تنبيهات حالياً — كل الأمور ممتازة", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(items) { a ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onDismiss()
                                        onNavigate(a.route)
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = if (a.isDanger) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.dp, if (a.isDanger) RedDanger.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(a.icon, fontSize = 20.sp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(a.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = if (a.isDanger) RedDanger else MaterialTheme.colorScheme.onPrimaryContainer)
                                        Text(a.detail, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("إغلاق") }
                }
            }
        }
    }
}
