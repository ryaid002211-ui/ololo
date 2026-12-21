package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.AndroidActions
import com.example.ui.EmptyPlaceholder
import com.example.ui.GoldBorderCard
import com.example.ui.SummaryStatCard
import com.example.ui.theme.GreenSuccess
import com.example.ui.theme.RedDanger

@Composable
fun ReportsScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val store by StoreRepository.store.collectAsState()
    val context = LocalContext.current
    val base = store.settings.currency
    val fmt: (Double) -> String = { StoreRepository.fmt(it) }

    val live = store.sales.filter { it.status != "ملغاة" }
    val rets = store.salesReturns
    val pRets = store.purchaseReturns

    // البضاعة (matching renderReports() in data.js)
    val buyCost = store.purchases.sumOf { it.qty * it.cost } - pRets.sumOf { it.total }
    val buyPrice = store.purchases.sumOf { p -> p.qty * (store.items.find { it.id == p.itemId }?.price ?: 0.0) }
    val soldCost = live.sumOf { it.cost } - rets.sumOf { it.cost }
    val soldPrice = live.sumOf { it.total } - rets.sumOf { it.total }
    val expCost = store.expiryLosses.sumOf { it.amount }
    val remCost = store.items.sumOf { StoreRepository.totalQty(it) * it.cost }
    val remPrice = store.items.sumOf { StoreRepository.totalQty(it) * it.price }

    // الصناديق
    val cashSalesIn = live.sumOf { it.paid } - rets.sumOf { it.cashPart }
    val custPay = store.customers.sumOf { c -> c.transactions.filter { it.type == "تسديد" }.sumOf { it.credit } }
    val fxRows = store.cash.filter { it.type.startsWith("فارق صرف") }
    val fxGain = fxRows.filter { it.amount > 0 }.sumOf { it.amount }
    val fxLoss = -fxRows.filter { it.amount < 0 }.sumOf { it.amount }
    val opex = store.operatingExpenses.sumOf { it.amount } + store.expenseInvoices.sumOf { it.total }
    val boxesTotal = store.cashboxes.filter { it.scope == "main" }.sumOf { StoreRepository.cashboxBalance(store, it.id) }

    // المشتريات والمبيعات
    val purTotal = store.purchases.sumOf { it.total } - pRets.sumOf { it.total }
    val purDue = store.suppliers.sumOf { if (it.balance > 0) it.balance else 0.0 }
    val purPaid = (purTotal - purDue).coerceAtLeast(0.0)
    val cashSold = live.filter { it.due == 0.0 }.sumOf { it.total }
    val partPaid = live.filter { it.due > 0.0 }.sumOf { it.paid }
    val salesDue = live.sumOf { it.due }

    // الأرباح
    val gross = soldPrice - soldCost
    val fxNet = fxGain - fxLoss
    val net = gross + fxNet - opex - expCost

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Button(onClick = {
            val lines = listOf(
                "البضاعة: شراء ${fmt(buyCost)} / بيع ${fmt(buyPrice)}",
                "المباعة: تكلفة ${fmt(soldCost)} / بيع ${fmt(soldPrice)}",
                "الباقي بالمخزن: تكلفة ${fmt(remCost)} / بيع ${fmt(remPrice)}",
                "المبيعات النقدية: ${StoreRepository.fmtAmount(cashSalesIn, base)}",
                "فوارق العملات: لكم ${fmt(fxGain)} / عليكم ${fmt(fxLoss)}",
                "الرصيد في الصناديق: ${StoreRepository.fmtAmount(boxesTotal, base)}",
                "مجمل الربح: ${StoreRepository.fmtAmount(gross, base)}",
                "المصروفات: ${StoreRepository.fmtAmount(opex, base)}",
                "صافي الربح: ${StoreRepository.fmtAmount(net, base)}"
            )
            AndroidActions.printPlainReport(context, "تقارير الأرباح — ${store.settings.store}", lines)
        }, modifier = Modifier.fillMaxWidth()) { Text("🖨️ طباعة التقرير") }

        GoldBorderCard {
            Text("البضاعة", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            DualRow("إجمالي البضاعة", fmt(buyCost), fmt(buyPrice))
            DualRow("البضاعة المباعة", fmt(soldCost), fmt(soldPrice))
            DualRow("البضاعة المنتهية", fmt(expCost), fmt(expCost))
            DualRow("الباقي من البضاعة", fmt(remCost), fmt(remPrice))
        }

        GoldBorderCard {
            Text("المبالغ للصناديق", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            ReportLine("البضاعة المباعة نقداً", StoreRepository.fmtAmount(cashSalesIn, base))
            ReportLine("إجمالي تسديد العملاء", StoreRepository.fmtAmount(custPay, base))
            ReportLine("فوارق العملات لكم", StoreRepository.fmtAmount(fxGain, base), GreenSuccess)
            ReportLine("فوارق العملات عليكم", StoreRepository.fmtAmount(fxLoss, base), RedDanger)
            ReportLine("إجمالي المصروفات والخرج", StoreRepository.fmtAmount(opex, base), RedDanger)
            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            ReportLine("الرصيد الباقي في الصناديق", StoreRepository.fmtAmount(boxesTotal, base), MaterialTheme.colorScheme.primary, bold = true)
        }

        GoldBorderCard {
            Text("المشتريات", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            ReportLine("البضاعة المشتراة", StoreRepository.fmtAmount(purTotal, base))
            ReportLine("البضاعة المسددة", StoreRepository.fmtAmount(purPaid, base), GreenSuccess)
            ReportLine("الباقي (دين للموردين)", StoreRepository.fmtAmount(purDue, base), RedDanger)
        }

        GoldBorderCard {
            Text("المبيعات نقد", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            ReportLine("مبيعات نقدية كاملة", StoreRepository.fmtAmount(cashSold, base))
            ReportLine("مدفوع من الفواتير الآجلة/الجزئية", StoreRepository.fmtAmount(partPaid, base))
            ReportLine("المتبقي عند العملاء", StoreRepository.fmtAmount(salesDue, base), RedDanger)
        }

        GoldBorderCard {
            Text("الأرباح", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            ReportLine("مجمل ربح المبيعات", StoreRepository.fmtAmount(gross, base), GreenSuccess)
            ReportLine("صافي فوارق العملات", StoreRepository.fmtAmount(fxNet, base), if (fxNet >= 0) GreenSuccess else RedDanger)
            ReportLine("المصروفات", StoreRepository.fmtAmount(opex, base), RedDanger)
            ReportLine("البضاعة المنتهية", StoreRepository.fmtAmount(expCost, base), RedDanger)
            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            ReportLine("صافي الربح النهائي", StoreRepository.fmtAmount(net, base), if (net >= 0) GreenSuccess else RedDanger, bold = true)
        }

        GoldBorderCard {
            Text("ربحية الفواتير (${live.size})", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            if (live.isEmpty()) Text("لا توجد فواتير بيع", fontSize = 12.sp)
            live.reversed().take(20).forEach { s ->
                ReportLine("${s.id} (${s.date.take(10)})", "بيع ${fmt(s.total)} | ربح ${fmt(s.profit)}", if (s.profit >= 0) GreenSuccess else RedDanger)
            }
        }
    }
}

@Composable
fun ActivityScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val store by StoreRepository.store.collectAsState()
    val today = todayIso()
    val todaySales = store.sales.filter { it.key == today && it.status != "ملغاة" }
    val lowItems = store.items.count { val q = StoreRepository.totalQty(it); q > 0 && q <= it.min }
    val outItems = store.items.count { StoreRepository.totalQty(it) <= 0 }
    val fxRows = store.cash.filter { it.type.startsWith("فارق صرف") }
    val fxGain = fxRows.filter { it.amount > 0 }.sumOf { it.amount }
    val fxLoss = -fxRows.filter { it.amount < 0 }.sumOf { it.amount }
    val fxNet = fxGain - fxLoss

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("ملخص النشاط", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SummaryStatCard("مبيعات اليوم", StoreRepository.fmt(todaySales.sumOf { it.total }), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
            SummaryStatCard("فواتير اليوم", "${todaySales.size}", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SummaryStatCard("عدد اسم الشروات", "${store.items.size}", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
            SummaryStatCard("أصناف منخفضة", "$lowItems", Color(0xFF93670B), Modifier.weight(1f))
            SummaryStatCard("أصناف انتهت", "$outItems", RedDanger, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SummaryStatCard("فوارق لكم", StoreRepository.fmt(fxGain), GreenSuccess, Modifier.weight(1f))
            SummaryStatCard("فوارق عليكم", StoreRepository.fmt(fxLoss), RedDanger, Modifier.weight(1f))
            SummaryStatCard("الناتج", StoreRepository.fmt(fxNet), if (fxNet >= 0) GreenSuccess else RedDanger, Modifier.weight(1f))
        }
    }
}

@Composable
fun FxAccountsScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val store by StoreRepository.store.collectAsState()
    val base = store.settings.currency
    val fxRows = store.cash.filter { it.type.startsWith("فارق صرف") }.reversed()
    val gain = fxRows.filter { it.amount > 0 }.sumOf { it.amount }
    val loss = -fxRows.filter { it.amount < 0 }.sumOf { it.amount }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SummaryStatCard("لكم", StoreRepository.fmtAmount(gain, base), GreenSuccess, Modifier.weight(1f))
            SummaryStatCard("عليكم", StoreRepository.fmtAmount(loss, base), RedDanger, Modifier.weight(1f))
            SummaryStatCard("الصافي", StoreRepository.fmtAmount(gain - loss, base), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
        }
        if (fxRows.isEmpty()) {
            EmptyPlaceholder("💱", "لا توجد فوارق عملات مسجلة بعد")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(fxRows) { t ->
                    GoldBorderCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(t.type, fontWeight = FontWeight.Bold, color = if (t.amount >= 0) GreenSuccess else RedDanger)
                            Text(t.date, fontSize = 11.sp)
                        }
                        Text("${StoreRepository.fmtAmount(t.amount, base)} — ${t.ref}", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun SalesScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val store by StoreRepository.store.collectAsState()
    val base = store.settings.currency

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("فواتير المبيعات (${store.sales.size})", fontWeight = FontWeight.ExtraBold)
        if (store.sales.isEmpty()) {
            EmptyPlaceholder("🧾", "لا توجد فواتير مبيعات بعد")
        } else {
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(store.sales.reversed()) { s ->
                    GoldBorderCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${s.id} — ${s.customer}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(StoreRepository.fmtAmount(s.total, base), fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                        }
                        Text("${s.date} | المدفوع: ${StoreRepository.fmt(s.paid)} | المتبقي: ${StoreRepository.fmt(s.due)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun AnnualInventoryScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val store by StoreRepository.store.collectAsState()
    var search by remember { mutableStateOf("") }
    val filtered = store.items.filter {
        search.isBlank() || it.name.contains(search, true) || it.barcode.contains(search) || it.category.contains(search, true)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(value = search, onValueChange = { search = it.toEnglishDigits() }, label = { Text("بحث بالباركود أو الصنف أو المجموعة") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filtered) { item ->
                val boughtQ = store.purchases.filter { it.itemId == item.id }.sumOf { it.qty }
                val boughtV = store.purchases.filter { it.itemId == item.id }.sumOf { it.total }
                val soldLines = store.sales.flatMap { it.items }.filter { it.itemId == item.id }
                val soldQ = soldLines.sumOf { it.qty }
                val soldV = soldLines.sumOf { it.total }
                val remQ = StoreRepository.totalQty(item)
                val remV = remQ * item.cost
                GoldBorderCard {
                    Text("${item.name} (${item.category} — ${item.unit})", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    ReportLine("الشراء", "$boughtQ حبة | ${StoreRepository.fmt(boughtV)}")
                    ReportLine("البيع", "$soldQ حبة | ${StoreRepository.fmt(soldV)}")
                    ReportLine("الباقي الحالي", "$remQ حبة | ${StoreRepository.fmt(remV)}", MaterialTheme.colorScheme.primary, bold = true)
                }
            }
        }
    }
}

@Composable
fun MovementScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val store by StoreRepository.store.collectAsState()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (store.movements.isEmpty()) {
            EmptyPlaceholder("📋", "لا توجد حركات مخزون بعد")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(store.movements.reversed()) { m ->
                    val itName = store.items.find { it.id == m.itemId }?.name ?: ""
                    GoldBorderCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${m.type} — $itName", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(m.date, fontSize = 10.sp)
                        }
                        Text(
                            "${StoreRepository.dayName(store, m.wh)} | وارد: ${m.inQty} | منصرف: ${m.outQty} | ${m.note}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportLine(label: String, value: String, color: Color = MaterialTheme.colorScheme.onSurface, bold: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = if (bold) 14.sp else 12.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)
        Text(value, fontSize = if (bold) 14.sp else 12.sp, fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.SemiBold, color = color)
    }
}

@Composable
private fun DualRow(label: String, buyVal: String, sellVal: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 12.sp, modifier = Modifier.weight(1.2f))
        Text("شراء: $buyVal", fontSize = 11.sp, modifier = Modifier.weight(1f))
        Text("بيع: $sellVal", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
    }
}
