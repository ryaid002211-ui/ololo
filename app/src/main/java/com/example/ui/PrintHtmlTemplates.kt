package com.example.ui

import com.example.data.*
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToLong

/**
 * Exact HTML/CSS print templates cloned from the attached Yaface HTML app:
 * - yafacePrintShell (data.js line 1672)
 * - printAccountLedger (data.js lines 1673-1682)
 * - printTxnVoucher (data.js line 1413)
 * - printCashboxDetailNow (data.js lines 1701-1727)
 * - printing-day / #dayDetailModal (ui.js lines 179-193)
 * - printWarehouseItems (data.js lines 725-730)
 */
object PrintHtmlTemplates {

    fun escapeHtml(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (c in raw) {
            when (c) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&#39;")
                else -> sb.append(c)
            }
        }
        return sb.toString()
    }

    fun fmtQty(value: Double): String {
        val symbols = DecimalFormatSymbols(Locale.US)
        val df = DecimalFormat("#,##0.####", symbols)
        return df.format(value)
    }

    fun fmtMoney(store: YafaceStore, value: Double): String {
        val cur = store.settings.currency.ifBlank { "ريال يمني" }
        return StoreRepository.fmtAmount(value, cur)
    }

    fun fmtMoneyWithCur(value: Double, currencyName: String, rate: Double): String {
        val r = if (rate > 0.0) rate else 1.0
        return StoreRepository.fmtAmount(value / r, currencyName)
    }

    fun dateValSlash(iso: String): String {
        val clean = iso.trim()
        val m = Regex("""(\d{4})-(\d{2})-(\d{2})""").find(clean)
        if (m != null) return "${m.groupValues[3]}/${m.groupValues[2]}/${m.groupValues[1]}"
        return if (clean.isBlank()) "—" else clean
    }

    fun cbvDateKey(raw: String): String {
        val cleaned = raw
            .replace("\u200e", "")
            .replace("\u200f", "")
            .map { ch ->
                val idx = "٠١٢٣٤٥٦٧٨٩".indexOf(ch)
                if (idx >= 0) ('0' + idx) else ch
            }
            .joinToString("")
        Regex("""(\d{4})-(\d{2})-(\d{2})""").find(cleaned)?.let {
            return it.groupValues[1] + it.groupValues[2] + it.groupValues[3]
        }
        Regex("""(\d{1,2})/(\d{1,2})/(\d{4})""").find(cleaned)?.let {
            return it.groupValues[3] + it.groupValues[2].padStart(2, '0') + it.groupValues[1].padStart(2, '0')
        }
        return ""
    }

    fun cbvKindKey(type: String): String {
        val y = type.trim()
        return when {
            y.contains("فارق صرف") -> "fx"
            y.contains("صرف عملة") || y.contains("شراء عملة") || y.contains("بيع عملة") || y.contains("استلام بيع عملة") -> "ex"
            y.contains("تحويل بين الصرافين") -> "xf"
            y.contains("ترحيل") -> "tr"
            y.contains("عمولة") -> "hw"
            y.startsWith("حوالة") -> "hw"
            y == "صرف" -> "pay"
            else -> "other"
        }
    }

    private fun currentStamp(settings: StoreSettings): String {
        val now = Date()
        val showDate = settings.printDate
        val showTime = settings.printTime
        val stamp = when {
            showDate && showTime -> SimpleDateFormat("yyyy/MM/dd hh:mm a", Locale("ar", "YE")).format(now)
            showDate -> SimpleDateFormat("yyyy/MM/dd", Locale("ar", "YE")).format(now)
            showTime -> SimpleDateFormat("hh:mm a", Locale("ar", "YE")).format(now)
            else -> ""
        }
        return stamp.toEnglishDigits()
    }

    /**
     * Exact HTML shell cloned from yafacePrintShell (data.js line 1672).
     */
    fun yafacePrintShell(
        title: String,
        body: String,
        settings: StoreSettings,
        extraCss: String = ""
    ): String {
        val paper = settings.printPaper.ifBlank { "A4" }
        val land = paper == "A4" && settings.printOrientation == "landscape"
        val fs = when (settings.printFont) {
            "small" -> "10px"
            "large" -> "15px"
            else -> "12px"
        }
        val fc = settings.printColor.ifBlank { "#111111" }
        val pageSize = when (paper) {
            "80mm" -> "80mm auto"
            "58mm" -> "58mm auto"
            else -> "$paper ${if (land) "landscape" else "portrait"}"
        }
        val pageMargin = if (paper == "A4") "10mm" else "4mm"
        val bodyPad = if (paper == "A4") "8px" else "4px"
        val storeName = escapeHtml(settings.store)
        val owner = escapeHtml(settings.owner)
        val phone = escapeHtml(settings.phone)
        val stamp = escapeHtml(currentStamp(settings))

        val headerHtml = if (settings.printStoreHeader) {
            """<div class="company-header"><div><div class="name">$storeName</div><div class="meta">$owner</div></div><div class="meta" style="text-align:left">$phone</div></div>"""
        } else ""
        val metaHtml = if (stamp.isNotBlank()) """<div class="meta-line">$stamp</div>""" else ""
        val footerRight = if (stamp.isNotBlank()) "<span>$stamp</span>" else "<span></span>"

        return """<!doctype html><html dir="rtl" lang="ar"><head><meta charset="utf-8"><title>${escapeHtml(title)}</title><style>
@page{size:$pageSize;margin:$pageMargin}
*{box-sizing:border-box}
body{font-family:Tahoma,Arial,sans-serif;background:#fff;color:$fc;font-size:$fs;line-height:1.55;margin:0;padding:$bodyPad;direction:rtl;-webkit-print-color-adjust:exact;print-color-adjust:exact}
.company-header{display:grid;grid-template-columns:1fr 1fr;gap:8px;border-bottom:2px solid #222;padding:0 4px 8px;margin-bottom:9px}
.company-header .name{font-size:17px;font-weight:900}
.company-header .meta{font-size:11px;color:#444}
.doc-title{width:max-content;max-width:100%;margin:7px auto 10px;padding:6px 26px;border:1.5px solid #333;border-radius:2px;font-size:18px;font-weight:900;text-align:center;background:#fff}
.meta-line{text-align:center;font-size:11px;color:#444;margin:4px 0 8px}
.print-table{width:100%;border-collapse:collapse;table-layout:fixed;margin:8px 0}
.print-table th,.print-table td{border:1px solid #536174;padding:6px 5px;text-align:center;vertical-align:middle;overflow-wrap:anywhere}
.print-table th{background:#aebeff;color:#111;font-weight:900}
.print-table tr{page-break-inside:avoid}
.summary{display:flex;justify-content:space-between;gap:10px;border:1px solid #536174;padding:8px;margin-top:9px;font-weight:900}
.print-footer{display:flex;justify-content:space-between;border-top:1px solid #777;margin-top:18px;padding-top:7px;font-size:10px;color:#555}
@media print{button,.actions{display:none!important}}
$extraCss
</style></head><body>$headerHtml<div class="doc-title">${escapeHtml(title)}</div>$metaHtml$body<div class="print-footer"><span>الإداري الشامل برو</span>$footerRight</div></body></html>"""
    }

    /**
     * Exact clone of printAccountLedger (data.js lines 1673-1682).
     */
    fun buildAccountLedgerHtml(
        store: YafaceStore,
        account: Account,
        transactions: List<AccountTxn> = account.transactions,
        currencyName: String = store.settings.currency.ifBlank { "العملة المحلية" },
        currencyRate: Double = 1.0,
        title: String = "كشف حساب"
    ): String {
        val showNote = store.settings.printAccountNote
        val r = if (currencyRate > 0.0) currencyRate else 1.0
        val moneyCur: (Double) -> String = { v -> StoreRepository.fmtAmount(v / r, currencyName) }
        val debit = transactions.sumOf { it.debit }
        val credit = transactions.sumOf { it.credit }
        val bal = account.balance
        val remainingOut = if (bal < 0.0) abs(bal) else 0.0
        val remainingIn = if (bal > 0.0) bal else 0.0

        val rowsHtml = if (transactions.isEmpty()) {
            """<tr><td colspan="5" class="empty">لا توجد حركات</td></tr>"""
        } else {
            transactions.joinToString("") { t ->
                val mainStmt = if (showNote) t.note.ifBlank { t.ref.ifBlank { t.type.ifBlank { "—" } } } else t.type.ifBlank { "—" }
                val subType = if (showNote && t.type.isNotBlank() && t.note.isNotBlank()) "<small>${escapeHtml(t.type)}</small>" else ""
                val dStr = if (t.debit != 0.0) moneyCur(t.debit) else ""
                val cStr = if (t.credit != 0.0) moneyCur(t.credit) else ""
                val bClass = if (t.balance >= 0.0) "in" else "out"
                """<tr><td>${escapeHtml(t.date)}</td><td class="statement">${escapeHtml(mainStmt)}$subType</td><td class="out">$dStr</td><td class="in">$cStr</td><td class="balance $bClass">${moneyCur(t.balance)}</td></tr>"""
            }
        }

        val phonePart = if (account.phone.isNotBlank()) " — ${escapeHtml(account.phone)}" else ""
        val verifiedPart = if (title == "مصادقة حساب") {
            """<div class="meta-line" style="margin-top:8px;font-weight:700;color:#178148">✓ تم استخراج مصادقة الحساب وتطابق الرصيد بتاريخ ${escapeHtml(dateValSlash(todayIso()))}</div>"""
        } else ""

        val body = """
<div class="account-print-name">${escapeHtml(account.name)}$phonePart</div>
<table class="print-table account-print-table">
<thead><tr><th>التاريخ</th><th>البيان</th><th class="out">عليه</th><th class="in">له</th><th>الرصيد</th></tr></thead>
<tbody>$rowsHtml</tbody>
<tfoot>
<tr class="account-total"><th colspan="2">الإجمالي</th><th>${moneyCur(debit)}</th><th>${moneyCur(credit)}</th><th>${moneyCur(bal)}</th></tr>
<tr class="account-remaining"><th colspan="2">الباقي</th><th>${moneyCur(remainingOut)}</th><th>${moneyCur(remainingIn)}</th><th>${moneyCur(bal)}</th></tr>
</tfoot>
</table>
<div class="account-balance-box">الرصيد ${if (bal >= 0.0) "لكم" else "عليكم"}: ${moneyCur(abs(bal))} (${escapeHtml(currencyName)})</div>
$verifiedPart
""".trimIndent()

        val css = """
.account-print-name{text-align:center;font-size:18px;font-weight:900;margin:12px auto 7px;padding-bottom:8px;border-bottom:2px dotted #9aa6b8;width:min(100%,650px)}
.account-print-table th,.account-print-table td{padding:7px 6px}
.account-print-table th:nth-child(1){width:16%}
.account-print-table th:nth-child(2){width:38%}
.account-print-table th:nth-child(3),.account-print-table th:nth-child(4){width:15%}
.account-print-table th:nth-child(5){width:16%}
.account-print-table .statement{text-align:right;white-space:pre-line}
.account-print-table .statement small{display:block;color:#6b7280;font-size:9px;margin-top:2px}
.account-print-table .in{color:#16804a;font-weight:800}
.account-print-table .out{color:#cf3434;font-weight:800}
.account-print-table .balance{font-weight:800}
.account-print-table tfoot th{background:#f1f3f6;color:#111}
.account-balance-box{margin-top:6px;padding:10px;border:1px solid #8996a8;border-radius:10px;text-align:center;font-size:16px;font-weight:900;box-shadow:0 2px 5px rgba(0,0,0,.07)}
.account-print-table tr{page-break-inside:avoid}
""".trimIndent()

        return yafacePrintShell(title, body, store.settings, css)
    }

    /**
     * Exact clone of printTxnVoucher (data.js line 1413).
     */
    fun buildTxnVoucherHtml(
        store: YafaceStore,
        accountName: String,
        typeLabel: String,
        amountText: String,
        noteText: String,
        dateText: String,
        balanceAfterText: String
    ): String {
        val body = """
<div class="account-print-name">${escapeHtml(accountName)}</div>
<table class="print-table voucher-table">
<tbody>
<tr><td class="lbl">النوع</td><td>${escapeHtml(typeLabel)}</td></tr>
<tr><td class="lbl">المبلغ</td><td><strong>${escapeHtml(amountText)}</strong></td></tr>
<tr><td class="lbl">البيان</td><td>${escapeHtml(noteText.ifBlank { "—" })}</td></tr>
<tr><td class="lbl">التاريخ</td><td>${escapeHtml(dateText.ifBlank { "—" })}</td></tr>
<tr><td class="lbl">الرصيد بعد المعاملة</td><td><strong>${escapeHtml(balanceAfterText)}</strong></td></tr>
</tbody>
</table>
""".trimIndent()
        val css = """
.account-print-name{text-align:center;font-size:17px;font-weight:900;margin:10px auto 12px;padding-bottom:6px;border-bottom:2px dotted #9aa6b8}
.voucher-table td{padding:10px;text-align:right;font-size:13px;border:1px solid #536174}
.voucher-table td.lbl{width:34%;background:#f1f3f6;font-weight:800}
""".trimIndent()
        return yafacePrintShell("سند معاملة — $accountName", body, store.settings, css)
    }

    /**
     * Exact clone of printCashboxDetailNow (data.js lines 1701-1727):
     * One page per selected currency with 9-column merged-header table + .cr-summary,
     * followed by a final .currency-summary-report page.
     */
    fun buildCashboxCurrenciesHtml(
        store: YafaceStore,
        box: Cashbox,
        fromDate: String,
        toDate: String,
        selectedCurrencies: List<String>
    ): String {
        val base = StoreRepository.boxBase(store, box.id)
        data class IndexedTxn(val idx: Int, val txn: CashTransaction, val dateKey: String)

        val all = store.cash
            .mapIndexedNotNull { i, t ->
                if (t.boxId == box.id) IndexedTxn(i, t, cbvDateKey(t.date)) else null
            }
            .sortedWith(compareBy<IndexedTxn> { it.dateKey }.thenBy { it.idx })

        val groupIndex = mutableMapOf<String, Int>()
        val groups = mutableListOf<MutableList<CashTransaction>>()
        all.forEach { entry ->
            val t = entry.txn
            val kd = cbvKindKey(t.type)
            val key = when {
                !t.vid.isNullOrBlank() -> "v:${t.vid}"
                kd == "ex" -> "x|${t.date}|${t.ref}"
                else -> "k|${t.invoiceId.orEmpty()}|${t.date}|${t.type}|${t.ref}"
            }
            val existing = groupIndex[key]
            if (existing != null) {
                groups[existing].add(t)
            } else {
                groupIndex[key] = groups.size
                groups.add(mutableListOf(t))
            }
        }

        val fromKey = fromDate.replace("-", "")
        val toKey = toDate.replace("-", "")
        val invRegex = Regex("""INV-\d+""")

        data class CurrencySummary(
            val cur: String,
            val totalIn: Double,
            val totalOut: Double,
            val totalValueIn: Double,
            val totalValueOut: Double,
            val balance: Double
        )

        val currencyTotals = mutableListOf<CurrencySummary>()
        val sectionsHtml = selectedCurrencies.joinToString("") { cur ->
            var running = if (cur == base) box.opening else 0.0
            var totalIn = 0.0
            var totalOut = 0.0
            var totalValueIn = 0.0
            var totalValueOut = 0.0

            data class TimelineRow(
                val matching: List<CashTransaction>,
                val units: Double,
                val value: Double,
                val dateKey: String,
                var balance: Double = 0.0
            )

            val timeline = groups.mapNotNull { gRows ->
                val matching = gRows.filter { (it.currency.ifBlank { base }) == cur }
                if (matching.isEmpty()) null
                else {
                    val units = matching.sumOf { it.units ?: it.amount }
                    val value = matching.sumOf { it.amount }
                    TimelineRow(matching, units, value, cbvDateKey(gRows.firstOrNull()?.date.orEmpty()))
                }
            }
            timeline.forEach { row ->
                running += row.units
                row.balance = running
            }
            val chosen = timeline.filter {
                (fromKey.isBlank() || it.dateKey >= fromKey) && (toKey.isBlank() || it.dateKey <= toKey)
            }
            chosen.forEach { x ->
                if (x.units >= 0.0) {
                    totalIn += x.units
                    totalValueIn += abs(x.value)
                } else {
                    totalOut += abs(x.units)
                    totalValueOut += abs(x.value)
                }
            }

            val rowsHtml = if (chosen.isEmpty()) {
                """<tr><td colspan="9">لا توجد حركات لهذه العملة خلال الفترة المحددة</td></tr>"""
            } else {
                chosen.asReversed().joinToString("") { x ->
                    val t = x.matching.first()
                    val dir = when {
                        x.units > 0.0 -> "لكم"
                        x.units < 0.0 -> "عليكم"
                        else -> "—"
                    }
                    val rate = t.rate ?: 1.0
                    val currencyIn = if (x.units > 0.0) fmtQty(x.units) else ""
                    val currencyOut = if (x.units < 0.0) fmtQty(abs(x.units)) else ""
                    val valueIn = if (x.units > 0.0) fmtQty(abs(x.value)) else ""
                    val valueOut = if (x.units < 0.0) fmtQty(abs(x.value)) else ""
                    val ref = t.ref.trim()
                    val invoice = t.invoiceId?.takeIf { it.isNotBlank() } ?: invRegex.find(ref)?.value
                    val detail = listOfNotNull(
                        t.type.takeIf { it.isNotBlank() },
                        invoice?.takeIf { it.isNotBlank() },
                        ref.takeIf { it.isNotBlank() }
                    ).joinToString(" — ").ifBlank { "—" }

                    """<tr><td>${escapeHtml(t.date.ifBlank { "—" })}</td><td>${escapeHtml(t.type.ifBlank { dir })}</td><td class="in">$currencyIn</td><td class="out">$currencyOut</td><td>${fmtQty(rate)}</td><td class="in">$valueIn</td><td class="out">$valueOut</td><td class="balance">${fmtQty(x.balance)} ${escapeHtml(cur)}</td><td class="statement">${escapeHtml(detail)}</td></tr>"""
                }
            }

            val balance = StoreRepository.boxCurrencyBalance(store, box.id, cur)
            currencyTotals.add(CurrencySummary(cur, totalIn, totalOut, totalValueIn, totalValueOut, balance))

            val summary = """<div class="cr-summary"><span>الإجمالي لكم: ${fmtQty(totalIn)} ${escapeHtml(cur)}　 |　 بعد الصرف: ${fmtQty(totalValueIn)} ${escapeHtml(base)}</span><span>الإجمالي عليكم: ${fmtQty(totalOut)} ${escapeHtml(cur)}　 |　 بعد الصرف: ${fmtQty(totalValueOut)} ${escapeHtml(base)}</span><b>صافي/رصيد العملة: ${fmtQty(balance)} ${escapeHtml(cur)}</b></div>"""

            """<section class="currency-report"><h2>كشف العملة: ${escapeHtml(cur)}</h2><div class="cr-meta">الصندوق: ${escapeHtml(box.name)}　|　 الفترة: من ${dateValSlash(fromDate)} إلى ${dateValSlash(toDate)}</div><table class="print-table currency-table"><thead><tr><th rowspan="2">التاريخ</th><th rowspan="2">نوع السند</th><th colspan="2">مبلغ العملة</th><th rowspan="2">سعر الصرف</th><th colspan="2">القيمة بعد الصرف (${escapeHtml(base)})</th><th rowspan="2">الرصيد (${escapeHtml(cur)})</th><th rowspan="2">البيان</th></tr><tr><th class="in">لكم</th><th class="out">عليكم</th><th class="in">لكم</th><th class="out">عليكم</th></tr></thead><tbody>$rowsHtml</tbody></table>$summary</section>"""
        }

        val summaryRowsHtml = if (currencyTotals.isEmpty()) {
            """<tr><td colspan="6">لا توجد بيانات</td></tr>"""
        } else {
            currencyTotals.joinToString("") { x ->
                """<tr><td>${escapeHtml(x.cur)}</td><td class="in">${fmtQty(x.totalIn)}</td><td class="out">${fmtQty(x.totalOut)}</td><td>${fmtQty(x.totalValueIn)} ${escapeHtml(base)}</td><td>${fmtQty(x.totalValueOut)} ${escapeHtml(base)}</td><td class="balance">${fmtQty(x.balance)} ${escapeHtml(x.cur)}</td></tr>"""
            }
        }

        val summaryPage = """<section class="currency-summary-report"><h2>الملخص التجميعي للعملات</h2><div class="cr-meta">الصندوق: ${escapeHtml(box.name)}　|　 الفترة: من ${dateValSlash(fromDate)} إلى ${dateValSlash(toDate)}</div><table class="print-table currency-summary-table"><thead><tr><th>العملة</th><th>إجمالي لكم</th><th>إجمالي عليكم</th><th>القيمة بعد الصرف — لكم (${escapeHtml(base)})</th><th>القيمة بعد الصرف — عليكم (${escapeHtml(base)})</th><th>الرصيد النهائي</th></tr></thead><tbody>$summaryRowsHtml</tbody></table></section>"""

        val body = (sectionsHtml.ifBlank { """<div class="meta-line">لم يتم تحديد عملة للطباعة</div>""" }) + summaryPage

        val css = """
.currency-report{page-break-after:always;break-after:page}
.currency-report:last-child{page-break-after:auto;break-after:auto}
.currency-report h2{text-align:center;font-size:18px;margin:12px 0 5px}
.cr-meta{text-align:center;margin:0 0 12px;font-weight:700}
.currency-table{table-layout:fixed;font-size:9px}
.currency-table th,.currency-table td{padding:4px 2px;font-size:9px;overflow-wrap:anywhere}
.currency-table th{background:#e8edf5}
.currency-table .in{color:#178148;font-weight:800}
.currency-table .out{color:#c73535;font-weight:800}
.currency-table .balance{color:#178148;font-weight:800}
.currency-table .statement{text-align:right}
.currency-table thead tr:first-child th:nth-child(1){width:9%}
.currency-table thead tr:first-child th:nth-child(2){width:12%}
.currency-table thead tr:first-child th:nth-child(3){width:16%}
.currency-table thead tr:first-child th:nth-child(4){width:7%}
.currency-table thead tr:first-child th:nth-child(5){width:18%}
.currency-table thead tr:first-child th:nth-child(6){width:13%}
.currency-table thead tr:first-child th:nth-child(7){width:25%}
.cr-summary{display:flex;flex-wrap:wrap;justify-content:space-between;gap:8px;border:1px solid #536174;padding:8px;margin-top:10px;font-size:10px;font-weight:800}
.currency-summary-report{page-break-before:always;break-before:page}
.currency-summary-report h2{text-align:center}
.currency-summary-table th,.currency-summary-table td{font-size:10px;padding:7px 4px}
.currency-summary-table .in,.currency-summary-table .balance{color:#178148;font-weight:800}
.currency-summary-table .out{color:#c73535;font-weight:800}
@media print{.currency-report{page-break-after:always;break-after:page}.currency-report:last-child{page-break-after:auto;break-after:auto}}
""".trimIndent()

        return yafacePrintShell("كشف العملات للصندوق", body, store.settings, css)
    }

    /**
     * Exact clone of #dayDetailModal print output (.printing-day, ui.js lines 179-193).
     */
    fun buildDayDetailHtml(store: YafaceStore, dayId: Long): String {
        val dayTitle = StoreRepository.dayName(store, dayId)
        val dPurchases = store.purchases.filter { it.wh == dayId }
        val dExpenses = store.expenseInvoices.filter { it.dayId == dayId }
        val dExpenseRows = dExpenses.flatMap { inv -> inv.lines.map { inv to it } }
        val dSales = store.sales.filter { it.warehouse == dayId }

        val boughtQty = dPurchases.sumOf { it.qty }
        val purTotal = round2(dPurchases.sumOf { it.total })
        val expTotal = round2(dExpenses.sumOf { it.total })
        val sharePerUnit = if (boughtQty > 0.0) expTotal / boughtQty else 0.0

        val purRows = if (dPurchases.isEmpty()) {
            """<tr><td colspan="6">لا توجد مشتريات في هذا اليوم</td></tr>"""
        } else {
            dPurchases.joinToString("") { p ->
                val sup = store.suppliers.find { it.id == p.supplierId }?.name ?: "نقدي"
                val itm = store.items.find { it.id == p.itemId }?.name ?: "—"
                """<tr><td>${escapeHtml(dateValSlash(p.date))}</td><td>${escapeHtml(sup)}</td><td>${escapeHtml(itm)}</td><td>${fmtQty(p.qty)}</td><td>${escapeHtml(fmtMoney(store, p.cost))}</td><td>${escapeHtml(fmtMoney(store, p.total))}</td></tr>"""
            }
        }

        val expRows = if (dExpenseRows.isEmpty()) {
            """<tr><td colspan="5">لا توجد مخروجات في هذا اليوم</td></tr>"""
        } else {
            dExpenseRows.joinToString("") { (inv, l) ->
                """<tr><td>${escapeHtml(dateValSlash(inv.date))}</td><td>${escapeHtml(l.ownerName.ifBlank { "—" })}</td><td>${escapeHtml(l.category)}</td><td>${escapeHtml(l.note.ifBlank { "—" })}</td><td>${escapeHtml(fmtMoney(store, l.amount))}</td></tr>"""
            }
        }

        var distQtySum = 0.0
        var distTotalSum = 0.0
        val distLines = dSales.flatMap { s ->
            s.items.map { line ->
                var q = 0.0
                var v = 0.0
                line.lotAllocations.forEach { a ->
                    val p = store.purchases.find { it.id == a.purchaseId }
                    if (p != null) {
                        q += a.qty
                        v += a.qty * p.cost
                    }
                }
                val n = line.qty
                val buyUnit = if (n > 0.0) (v + max(0.0, n - q) * line.cost) / n else 0.0
                val rowTotal = (buyUnit + sharePerUnit) * n
                distQtySum += n
                distTotalSum += rowTotal
                """<tr><td>${escapeHtml(line.name)}</td><td>${escapeHtml(s.customer.ifBlank { "—" })}</td><td>${fmtQty(n)}</td><td>${escapeHtml(fmtMoney(store, buyUnit))}</td><td>${escapeHtml(fmtMoney(store, sharePerUnit))}</td><td>${escapeHtml(fmtMoney(store, rowTotal))}</td></tr>"""
            }
        }
        val distRowsHtml = if (distLines.isEmpty()) {
            """<tr><td colspan="6">لا يوجد توزيع في هذا اليوم</td></tr>"""
        } else distLines.joinToString("")

        val body = """
<div class="meta-line">عدد فواتير الشراء: ${dPurchases.size} | عدد بنود المخروجات: ${dExpenseRows.size}</div>
<h3 class="sec-h">مشتريات اليوم</h3>
<table class="print-table day-t">
<thead><tr><th>التاريخ</th><th>المورد</th><th>الصنف</th><th>الكمية</th><th>التكلفة</th><th>الإجمالي</th></tr></thead>
<tbody>$purRows</tbody>
</table>
<div class="day-total"><span>إجمالي مشتريات اليوم</span><b>${escapeHtml(fmtMoney(store, purTotal))}</b></div>

<h3 class="sec-h">مخروجات اليوم</h3>
<table class="print-table day-t">
<thead><tr><th>التاريخ</th><th>حساب المخروجات</th><th>نوع المصروف</th><th>البيان</th><th>المبلغ</th></tr></thead>
<tbody>$expRows</tbody>
</table>
<div class="day-total"><span>إجمالي مخروجات اليوم</span><b>${escapeHtml(fmtMoney(store, expTotal))}</b></div>

<h3 class="sec-h">توزيع اليوم</h3>
<table class="print-table day-t">
<thead><tr><th>اسم الصنف</th><th>البياع</th><th>الكمية</th><th>قيمة الشراء للحبة</th><th>قيمة الخرج للحبة</th><th>الإجمالي</th></tr></thead>
<tbody>$distRowsHtml</tbody>
</table>
<div class="day-total"><span>إجمالي توزيع اليوم (${fmtQty(round2(distQtySum))} حبة)</span><b>${escapeHtml(fmtMoney(store, round2(distTotalSum)))}</b></div>
""".trimIndent()

        val css = """
.sec-h{margin:14px 0 4px;font-size:14px;color:#172536;border-right:3px solid #1d3f91;padding-right:8px}
.day-t th{background:#eef3fa;color:#172536;font-size:11px}
.day-t td{font-size:11px}
.day-total{display:flex;justify-content:space-between;align-items:center;border:1px solid #536174;background:#f8fafc;padding:7px 10px;border-radius:4px;font-weight:800;margin-bottom:8px;page-break-inside:avoid}
""".trimIndent()

        return yafacePrintShell("يوم: $dayTitle", body, store.settings, css)
    }

    /**
     * Exact clone of printWarehouseItems (data.js lines 725-730).
     */
    fun buildWarehouseItemsHtml(
        store: YafaceStore,
        dayId: Long,
        items: List<Triple<String, String, Triple<Double, Double, Double>>> // (name, farmer, Triple(qty, cost, share))
    ): String {
        val dayTitle = StoreRepository.dayName(store, dayId)
        val rowsHtml = if (items.isEmpty()) {
            """<tr><td colspan="6">لا توجد مشتريات في هذا اليوم</td></tr>"""
        } else {
            items.joinToString("") { (name, farmer, vals) ->
                val (qty, cost, share) = vals
                val shareR = (share * 100.0).roundToLong() / 100.0
                val totalR = ((cost + share) * 100.0).roundToLong() / 100.0
                """<tr><td>${escapeHtml(name)}</td><td>${escapeHtml(farmer)}</td><td>${fmtQty(qty)}</td><td>${fmtQty(cost)}</td><td>${fmtQty(shareR)}</td><td>${fmtQty(totalR)}</td></tr>"""
            }
        }
        val body = """
<table class="print-table wh-t">
<thead><tr><th>اسم الصنف</th><th>اسم الرعوي</th><th>الكمية</th><th>قيمة الشراء للحبة</th><th>قيمة الخرج للحبة</th><th>الإجمالي للحبة</th></tr></thead>
<tbody>$rowsHtml</tbody>
</table>
""".trimIndent()
        val css = """
.wh-t th{background:#eee;color:#111;border:1px solid #aaa;padding:7px;text-align:right}
.wh-t td{border:1px solid #aaa;padding:7px;text-align:right}
""".trimIndent()
        return yafacePrintShell("أصناف اليوم: $dayTitle", body, store.settings, css)
    }
}
