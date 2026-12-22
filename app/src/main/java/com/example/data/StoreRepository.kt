package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class RemitLineInput(
    val currency: String,
    val amount: Double,
    val rate: Double
)

data class FxPurchaseLine(
    val currency: String,
    val units: Double,
    val saleRate: Double,
    val baseValue: Double,
    val costValue: Double,
    val diff: Double
)

data class CurrencyLotInfo(
    val units: Double,
    val cost: Double,
    val rate: Double
)

object StoreRepository {
    private const val FILE_NAME = "yaface_store_v2.json"
    private var appContext: Context? = null

    private val _store = MutableStateFlow(createSeedStore())
    val store: StateFlow<YafaceStore> = _store.asStateFlow()

    private val _toast = MutableStateFlow<String?>(null)
    val toast: StateFlow<String?> = _toast.asStateFlow()

    fun init(context: Context) {
        if (appContext != null) return
        appContext = context.applicationContext
        val file = File(context.applicationContext.filesDir, FILE_NAME)
        if (file.exists()) {
            try {
                val raw = file.readText(Charsets.UTF_8)
                val loaded = YafaceJsonCodec.decode(raw)
                val cleaned1 = removeDefaultCashCustomer(loaded)

                val defaultFolderIds = setOf("cus-general", "sup-general", "eo-general", "ro-general")
                val defaultFolderNames = setOf("العملاء", "الموردون", "العمال والمواد", "اجارات الخرج")

                fun cleanFolders(folders: MutableList<Folder>, accounts: List<Account>): Boolean {
                    val initialSize = folders.size
                    folders.removeIf { f ->
                        val isBlankGhost = f.id.isBlank() && f.name.isBlank()
                        val isDefault = f.id in defaultFolderIds || f.name in defaultFolderNames
                        (isBlankGhost || isDefault) && accounts.none { it.folderId == f.id }
                    }
                    return folders.size < initialSize
                }

                val c1 = cleanFolders(loaded.customerFolders, loaded.customers)
                val c2 = cleanFolders(loaded.supplierFolders, loaded.suppliers)
                val c3 = cleanFolders(loaded.expenseOwnerFolders, loaded.expenseOwners)
                val c4 = cleanFolders(loaded.rentOwnerFolders, loaded.rentOwners)

                _store.value = loaded
                if (cleaned1 || c1 || c2 || c3 || c4) saveToDisk(loaded)
            } catch (_: Exception) {
                _store.value = createSeedStore()
                saveToDisk(_store.value)
            }
        } else {
            _store.value = createSeedStore()
            saveToDisk(_store.value)
        }
    }

    private fun removeDefaultCashCustomer(s: YafaceStore): Boolean {
        val before = s.customers.size
        s.customers.removeAll { c ->
            c.name.trim() == "عميل نقدي" && c.balance == 0.0 && c.transactions.isEmpty()
        }
        return s.customers.size != before
    }

    fun showToast(message: String) {
        _toast.value = message
    }

    fun clearToast() {
        _toast.value = null
    }

    fun update(action: (YafaceStore) -> Unit) {
        val decoded = YafaceJsonCodec.decode(YafaceJsonCodec.encode(_store.value))
        action(decoded)
        applyDayExpenseShares(decoded)
        _store.value = decoded
        saveToDisk(decoded)
    }

    fun exportJson(): String = YafaceJsonCodec.encode(_store.value)

    fun importJson(raw: String): Result<Unit> = runCatching {
        val decoded = YafaceJsonCodec.decode(raw)
        removeDefaultCashCustomer(decoded)
        applyDayExpenseShares(decoded)
        _store.value = decoded
        saveToDisk(decoded)
    }

    fun resetAll() {
        val seed = createSeedStore()
        _store.value = seed
        saveToDisk(seed)
    }

    private fun saveToDisk(s: YafaceStore) {
        val ctx = appContext ?: return
        try {
            val file = File(ctx.filesDir, FILE_NAME)
            file.writeText(YafaceJsonCodec.encode(s), Charsets.UTF_8)
        } catch (_: Exception) {
        }
    }

    // ===== Formatting & Scope Currency Helpers =====
    fun fmt(value: Double): String {
        val nf = NumberFormat.getNumberInstance(Locale.US)
        nf.maximumFractionDigits = 2
        return nf.format(value)
    }

    fun scopeBase(s: YafaceStore, scope: String): String {
        return if (scope == "south" && s.settings.southCurrency.isNotBlank()) {
            s.settings.southCurrency
        } else {
            s.settings.currency.ifBlank { "ريال يمني" }
        }
    }

    fun boxBase(s: YafaceStore, boxId: Long): String {
        val box = s.cashboxes.find { it.id == boxId }
        return scopeBase(s, box?.scope ?: "main")
    }

    /**
     * Never append "ريال يمني" after amounts — only show suffix for other currencies.
     */
    fun currencySuffix(name: String): String {
        val clean = name.trim()
        return if (clean.isEmpty() || clean == "ريال يمني") "" else " $clean"
    }

    fun fmtAmount(value: Double, currency: String = ""): String =
        fmt(value) + currencySuffix(currency)

    fun money(s: YafaceStore, value: Double, scope: String = "main"): String {
        return fmtAmount(value, scopeBase(s, scope))
    }

    fun boxCurrencyBalance(s: YafaceStore, boxId: Long, currency: String): Double {
        val box = s.cashboxes.find { it.id == boxId } ?: return 0.0
        val base = scopeBase(s, box.scope)
        return if (currency == base) {
            baseCashOf(s, boxId)
        } else {
            round2(
                s.cash.filter { it.boxId == boxId && it.currency == currency }
                    .sumOf { it.units ?: 0.0 }
            )
        }
    }

    fun baseCashOf(s: YafaceStore, boxId: Long): Double {
        val box = s.cashboxes.find { it.id == boxId } ?: return 0.0
        val base = scopeBase(s, box.scope)
        val delta = s.cash.filter {
            it.boxId == boxId && (it.currency.isBlank() || it.currency == base) && it.units == null
        }.sumOf { it.amount }
        return round2(box.opening + delta)
    }

    fun cashboxBalance(s: YafaceStore, boxId: Long): Double {
        val box = s.cashboxes.find { it.id == boxId } ?: return 0.0
        val delta = s.cash.filter { it.boxId == boxId }.sumOf { it.amount }
        return round2(box.opening + delta)
    }

    fun currencyLotsFor(s: YafaceStore, boxId: Long, currency: String): CurrencyLotInfo {
        val txns = s.cash.filter { it.boxId == boxId && it.currency == currency && (it.units ?: 0.0) != 0.0 }
        var totalUnits = 0.0
        var totalCost = 0.0
        txns.forEach { t ->
            val u = t.units ?: 0.0
            val c = t.cost ?: kotlin.math.abs(t.amount)
            if (u > 0) {
                totalUnits += u
                totalCost += c
            } else {
                totalUnits += u
                totalCost -= c
            }
        }
        val safeUnits = totalUnits.coerceAtLeast(0.0)
        val safeCost = totalCost.coerceAtLeast(0.0)
        val avgRate = if (safeUnits > 0.0) {
            safeCost / safeUnits
        } else {
            s.currencies.find { it.name == currency }?.rate ?: 1.0
        }
        return CurrencyLotInfo(round2(safeUnits), round2(safeCost), round2(avgRate))
    }

    fun totalQty(item: StoreItem): Double = round2(item.stock.values.sum())

    fun qtyInDay(item: StoreItem, whId: Long): Double = round2(item.stock[whId] ?: 0.0)

    fun dayName(s: YafaceStore, whId: Long): String =
        s.warehouses.find { it.id == whId }?.name ?: "غير محدد"

    fun calcSalePrice(cost: Double, marginPercent: Double): Double =
        round2(cost * (1.0 + marginPercent / 100.0))

    // Distribute day expense invoices equally over total purchased units for that day
    private fun applyDayExpenseShares(s: YafaceStore) {
        val dayExp = mutableMapOf<Long, Double>()
        val dayQty = mutableMapOf<Long, Double>()
        s.expenseInvoices.forEach { inv ->
            dayExp[inv.dayId] = (dayExp[inv.dayId] ?: 0.0) + inv.total
        }
        s.purchases.forEach { p ->
            dayQty[p.wh] = (dayQty[p.wh] ?: 0.0) + p.qty
        }
        val share = mutableMapOf<Long, Double>()
        dayExp.forEach { (dId, exp) ->
            val q = dayQty[dId] ?: 0.0
            if (q > 0) share[dId] = exp / q
        }
        val latest = mutableMapOf<Long, PurchaseItem>()
        s.purchases.forEach { p ->
            if (!share.containsKey(p.wh)) return@forEach
            val cur = latest[p.itemId]
            if (cur == null || p.date >= cur.date) latest[p.itemId] = p
        }
        latest.forEach { (itemId, p) ->
            val item = s.items.find { it.id == itemId } ?: return@forEach
            val sh = share[p.wh] ?: return@forEach
            item.price = round2(p.cost + sh)
        }
    }

    fun addMovement(s: YafaceStore, type: String, itemId: Long, whId: Long, inQty: Double, outQty: Double, note: String) {
        s.movements.add(
            StockMovement(
                date = nowLabel(),
                type = type,
                itemId = itemId,
                wh = whId,
                inQty = inQty,
                outQty = outQty,
                note = note
            )
        )
    }

    fun consumePurchaseLots(s: YafaceStore, itemId: Long, whId: Long, qtyNeeded: Double): List<LotAllocation> {
        var left = qtyNeeded
        val allocations = mutableListOf<LotAllocation>()
        val lots = s.purchases
            .filter { it.itemId == itemId && it.wh == whId && it.remainingQty > 0.0 }
            .sortedBy { it.date }
        for (p in lots) {
            if (left <= 1e-9) break
            val take = minOf(left, p.remainingQty)
            p.remainingQty = round2(p.remainingQty - take)
            left = round2(left - take)
            allocations.add(LotAllocation(p.id, take))
        }
        return allocations
    }

    fun restorePurchaseLots(s: YafaceStore, allocations: List<LotAllocation>) {
        allocations.forEach { a ->
            val p = s.purchases.find { it.id == a.purchaseId } ?: return@forEach
            p.remainingQty = round2(p.remainingQty + a.qty)
        }
    }

    fun accountList(s: YafaceStore, kind: String): MutableList<Account> = when (kind) {
        "customer" -> s.customers
        "supplier" -> s.suppliers
        "expenseOwner" -> s.expenseOwners
        "rentOwner" -> s.rentOwners
        else -> s.customers
    }

    fun folderList(s: YafaceStore, kind: String): MutableList<Folder> = when (kind) {
        "customer" -> s.customerFolders
        "supplier" -> s.supplierFolders
        "expenseOwner" -> s.expenseOwnerFolders
        "rentOwner" -> s.rentOwnerFolders
        else -> s.customerFolders
    }

    // ===== Complete Remittance (توريد من بياع / سداد مورد / مصروفات / اجارات) =====
    fun saveRemit(
        kind: String,
        scope: String,
        accountId: Long,
        boxId: Long,
        date: String,
        sender: String,
        receiver: String,
        ref: String,
        dest: String,
        lines: List<RemitLineInput>,
        receipt: String? = null
    ): String? {
        val current = _store.value
        val base = scopeBase(current, scope)
        val isPay = kind != "customer"
        val validLines = lines.filter { it.amount > 0.0 }
        if (validLines.isEmpty()) return "أدخل مبلغاً في عملة واحدة على الأقل"
        if (validLines.any { it.currency != base && it.rate <= 0.0 }) return "أدخل سعر العملة يدوياً"
        if (isPay) {
            for (l in validLines) {
                if (l.amount > boxCurrencyBalance(current, boxId, l.currency) + 1e-9) {
                    return "رصيد ${l.currency} في الصندوق غير كافٍ"
                }
            }
        }
        val total = round2(validLines.sumOf { l ->
            val r = if (l.currency == base) 1.0 else l.rate
            l.amount * r
        })
        if (total <= 0.0) return "تحقق من المبلغ"

        update { st ->
            val acc = accountList(st, if (kind == "expense") "expenseOwner" else kind)
                .find { it.id == accountId } ?: return@update
            val detail = if (kind == "customer") {
                "${sender.ifBlank { "—" }} — ${dest.ifBlank { "—" }}\n${receiver.ifBlank { "—" }} — ${ref.ifBlank { "—" }}\n" +
                    validLines.joinToString("، ") { "${it.currency} ${it.amount} × ${if (it.currency == base) 1.0 else it.rate}" }
            } else {
                buildString {
                    append(if (ref.isNotBlank()) "حوالة $ref" else "حوالة")
                    if (sender.isNotBlank()) append(" من $sender")
                    if (receiver.isNotBlank()) append(" إلى $receiver")
                    if (dest.isNotBlank()) append(" — $dest")
                    append(" — ")
                    append(validLines.joinToString("، ") { "${it.currency} ${it.amount}×${if (it.currency == base) 1.0 else it.rate}" })
                }
            }
            val type = if (isPay) "صرف" else "حوالات المبيعات"
            val cashRef = (if (isPay) "سداد لـ " else "استلام من بياع ") + acc.name + " - " + detail
            val vid = "V${System.currentTimeMillis()}"
            // Both customer sales remittance ("حوالات المبيعات") and supplier/expense payment post as credit ("لكم" / reduces balance)
            // matching data.js lines 1435 & 1564.
            acc.balance = round2(acc.balance - total)
            acc.transactions.add(
                AccountTxn(
                    id = vid,
                    date = date,
                    type = if (isPay) "تسديد" else "حوالات المبيعات",
                    ref = detail,
                    note = detail,
                    debit = 0.0,
                    credit = total,
                    balance = acc.balance,
                    kind = if (isPay) "" else "sales",
                    receipt = receipt
                )
            )
            validLines.forEach { l ->
                if (l.currency == base) {
                    st.cash.add(
                        CashTransaction(
                            date = date, type = type, ref = cashRef,
                            amount = if (isPay) -l.amount else l.amount,
                            boxId = boxId, currency = l.currency, vid = vid, receipt = receipt
                        )
                    )
                } else {
                    val v = round2(l.amount * l.rate)
                    if (!isPay) {
                        st.cash.add(
                            CashTransaction(
                                date = date, type = type, ref = cashRef,
                                amount = v, boxId = boxId, currency = l.currency,
                                units = l.amount, rate = l.rate, cost = v, vid = vid, receipt = receipt
                            )
                        )
                    } else {
                        val lot = currencyLotsFor(st, boxId, l.currency)
                        val cost = round2(lot.rate * l.amount)
                        st.cash.add(
                            CashTransaction(
                                date = date, type = type, ref = "$cashRef (تكلفة ${round2(lot.rate)})",
                                amount = -cost, boxId = boxId, currency = l.currency,
                                units = -l.amount, rate = l.rate, cost = cost, vid = vid, receipt = receipt
                            )
                        )
                    }
                }
            }
        }
        return null
    }

    // ===== North ↔ South Transfer =====
    fun saveXfer(
        dir: String,
        fromId: Long,
        toId: Long,
        date: String,
        sender: String,
        receiver: String,
        ref: String,
        dest: String,
        fee: Double,
        lines: List<RemitLineInput>,
        receipt: String? = null
    ): String? {
        val current = _store.value
        val fromScope = if (dir == "ns") "main" else "south"
        val toScope = if (dir == "ns") "south" else "main"
        val bf = scopeBase(current, fromScope)
        val bt = scopeBase(current, toScope)
        val valid = lines.filter { it.amount > 0.0 }
        if (valid.isEmpty()) return "أدخل مبلغاً في عملة واحدة على الأقل"
        if (valid.any { it.currency != bt && it.rate <= 0.0 }) return "أدخل سعر الاستلام يدوياً"
        for (l in valid) {
            val need = l.amount + if (l.currency == bf) fee else 0.0
            if (need > boxCurrencyBalance(current, fromId, l.currency) + 1e-9) {
                return "رصيد ${l.currency} في الصندوق المرسِل غير كافٍ"
            }
        }
        if (fee > 0.0 && valid.none { it.currency == bf } && fee > baseCashOf(current, fromId) + 1e-9) {
            return "رصيد $bf غير كافٍ للعمولة"
        }

        update { st ->
            val from = st.cashboxes.find { it.id == fromId } ?: return@update
            val to = st.cashboxes.find { it.id == toId } ?: return@update
            val fromLbl = if (dir == "ns") "شمال" else "جنوب"
            val toLbl = if (dir == "ns") "جنوب" else "شمال"
            val detail = listOfNotNull(
                ref.takeIf { it.isNotBlank() }?.let { "حوالة $it" },
                sender.takeIf { it.isNotBlank() }?.let { "من: $it" },
                receiver.takeIf { it.isNotBlank() }?.let { "إلى: $it" },
                dest.takeIf { it.isNotBlank() }?.let { "عبر: $it" }
            ).joinToString(" - ")
            val outRef = "إلى ${to.name} ($toLbl)" + if (detail.isNotBlank()) " - $detail" else ""
            val inRef = "من ${from.name} ($fromLbl)" + if (detail.isNotBlank()) " - $detail" else ""
            val xvid = "X${System.currentTimeMillis()}"
            valid.forEach { l ->
                if (l.currency == bf) {
                    st.cash.add(CashTransaction(date, "تحويل بين الصرافين صادر", outRef, -l.amount, from.id, l.currency, vid = xvid, receipt = receipt))
                } else {
                    val lot = currencyLotsFor(st, from.id, l.currency)
                    val cost = round2(lot.rate * l.amount)
                    st.cash.add(CashTransaction(date, "تحويل بين الصرافين صادر", "$outRef — ${l.currency} ×${round2(lot.rate)}", -cost, from.id, l.currency, units = -l.amount, cost = cost, vid = xvid, receipt = receipt))
                }
                if (l.currency == bt) {
                    st.cash.add(CashTransaction(date, "تحويل بين الصرافين وارد", inRef, l.amount, to.id, l.currency, vid = xvid, receipt = receipt))
                } else {
                    val v = round2(l.amount * l.rate)
                    st.cash.add(CashTransaction(date, "تحويل بين الصرافين وارد", "$inRef — ${l.currency} ×${l.rate}", v, to.id, l.currency, units = l.amount, rate = l.rate, cost = v, vid = xvid, receipt = receipt))
                }
            }
            if (fee > 0.0) {
                st.cash.add(CashTransaction(date, "عمولة تحويل بين الصرافين", outRef, -fee, from.id, bf, vid = xvid))
            }
        }
        return null
    }

    // ===== Same-Scope Multi-Currency Cashbox Transfer (data.js saveTransfer lines 405-416) =====
    fun saveBoxTransfer(
        srcBoxId: Long,
        dstBoxId: Long,
        date: String,
        moves: List<Pair<String, Double>>
    ): String? {
        val current = _store.value
        val src = current.cashboxes.find { it.id == srcBoxId } ?: return "اختر الصندوق المصدر"
        val dst = current.cashboxes.find { it.id == dstBoxId } ?: return "اختر صندوقاً مختلفاً"
        if (src.id == dst.id) return "اختر صندوقاً مختلفاً"
        val valid = moves.filter { it.second > 0.0 }
        if (valid.isEmpty()) return "أدخل مبلغاً واحداً على الأقل"
        val base = boxBase(current, srcBoxId)
        for ((cur, amt) in valid) {
            val avail = if (cur == base) baseCashOf(current, srcBoxId) else boxCurrencyBalance(current, srcBoxId, cur)
            if (amt > avail + 1e-9) return "الرصيد غير كافٍ: $cur"
        }
        update { st ->
            val vid = "TR${System.currentTimeMillis()}"
            val srcName = st.cashboxes.find { it.id == srcBoxId }?.name.orEmpty()
            val dstName = st.cashboxes.find { it.id == dstBoxId }?.name.orEmpty()
            valid.forEach { (cur, amt) ->
                if (cur == base) {
                    st.cash.add(CashTransaction(date, "ترحيل صادر", "إلى $dstName", -amt, srcBoxId, cur, vid = vid))
                    st.cash.add(CashTransaction(date, "ترحيل وارد", "من $srcName", amt, dstBoxId, cur, vid = vid))
                } else {
                    val lot = currencyLotsFor(st, srcBoxId, cur)
                    val cost = round2(lot.rate * amt)
                    st.cash.add(CashTransaction(date, "ترحيل صادر", "إلى $dstName", -cost, srcBoxId, cur, units = -amt, cost = cost, vid = vid))
                    st.cash.add(CashTransaction(date, "ترحيل وارد", "من $srcName", cost, dstBoxId, cur, units = amt, cost = cost, vid = vid))
                }
            }
        }
        return null
    }

    // ===== Currency Buy / Sell (data.js saveExchange lines 436-451) =====
    fun saveExchange(
        mode: String, // "buy" or "sell"
        boxId: Long,
        date: String,
        currency: String,
        amount: Double,
        rate: Double,
        amountIsBaseWhenBuying: Boolean = false
    ): String? {
        val current = _store.value
        val base = boxBase(current, boxId)
        if (currency == base) return "اختر عملة أخرى غير العملة الأساسية للصندوق"
        if (amount <= 0.0 || rate <= 0.0) return "أدخل المبلغ وسعر الصرف"
        val paidBase = if (mode == "buy" && amountIsBaseWhenBuying) round2(amount) else round2(amount * rate)
        val boughtUnits = if (mode == "buy" && amountIsBaseWhenBuying) amount / rate else amount
        if (mode == "buy") {
            if (paidBase > baseCashOf(current, boxId) + 1e-9) return "رصيد النقد في الصندوق غير كافٍ"
        } else {
            if (amount > boxCurrencyBalance(current, boxId, currency) + 1e-9) return "رصيد $currency في الصندوق غير كافٍ"
        }
        update { st ->
            val vid = "EX${System.currentTimeMillis()}"
            if (mode == "buy") {
                st.cash.add(CashTransaction(date, "شراء عملة – مدفوع", "$currency × $rate", -paidBase, boxId, base, vid = vid))
                st.cash.add(CashTransaction(date, "شراء عملة – مستلم", "$currency × $rate", paidBase, boxId, currency, units = boughtUnits, rate = rate, cost = paidBase, vid = vid))
            } else {
                val lot = currencyLotsFor(st, boxId, currency)
                val cost = round2(lot.rate * amount)
                val received = round2(amount * rate)
                val gain = round2(received - cost)
                st.cash.add(CashTransaction(date, "بيع عملة", "$currency × $rate", -received, boxId, currency, units = -amount, rate = rate, cost = cost, vid = vid))
                st.cash.add(CashTransaction(date, "بيع عملة – مستلم", "$currency × $rate", received, boxId, base, vid = vid))
                if (kotlin.math.abs(gain) >= 0.01) {
                    st.cash.add(CashTransaction(date, if (gain > 0) "فارق صرف لكم" else "فارق صرف عليكم", currency, gain, boxId, base, vid = vid))
                }
            }
        }
        return null
    }

    // ===== Purchase Edit / Delete / Change Supplier (ui.js lines 13-95) =====
    fun changePurchase(purchaseId: Long, qtyNew: Double?, costNew: Double?): String? {
        val cur = _store.value
        val p = cur.purchases.find { it.id == purchaseId } ?: return "الشراء غير موجود"
        val del = qtyNew == null
        val q = if (del) 0.0 else qtyNew!!
        val c = if (del) p.cost else (costNew ?: p.cost)
        if (!del && (q <= 0.0 || c <= 0.0)) return "أدخل كمية وتكلفة أكبر من صفر"
        if (cur.purchaseReturns.any { it.ref == p.ref }) return "لا يمكن: على هذه الفاتورة مرتجع مشتريات"
        val dq = round2(q - p.qty)
        val left = round2(p.remainingQty + dq)
        val item = cur.items.find { it.id == p.itemId }
        if (left < -1e-6 || (item != null && dq < 0.0 && qtyInDay(item, p.wh) + dq < -1e-6)) {
            return "لا يمكن: جزء من هذه الكمية تم بيعه أو صرفه"
        }

        update { st ->
            val target = st.purchases.find { it.id == purchaseId } ?: return@update
            val itm = st.items.find { it.id == target.itemId }
            val total = round2(q * c)
            val delta = round2(total - target.total)
            val newLeft = round2((target.remainingQty + dq).coerceAtLeast(0.0))
            if (itm != null) {
                itm.stock[target.wh] = round2((itm.stock[target.wh] ?: 0.0) + dq)
                if (!del) {
                    itm.cost = c
                    itm.price = calcSalePrice(c, itm.margin)
                }
                if (dq != 0.0) {
                    addMovement(st, if (del) "مسح شراء" else "تعديل شراء", itm.id, target.wh, if (dq > 0) dq else 0.0, if (dq < 0) -dq else 0.0, target.ref)
                }
            }
            val group = st.purchases.filter { it.ref == target.ref && it.supplierId == target.supplierId }
            val baseInvTotal = if (target.invoiceTotal > 0.0) target.invoiceTotal else group.sumOf { it.total }
            val invTotal = round2((baseInvTotal + delta).coerceAtLeast(0.0))
            var paid = target.paidAmount
            val sp = target.supplierId?.let { sid -> st.suppliers.find { it.id == sid } }
            if (sp != null && kotlin.math.abs(delta) >= 0.01) {
                sp.balance = round2(sp.balance + delta)
                sp.transactions.add(
                    AccountTxn(
                        id = "PUR-${System.currentTimeMillis().toString().takeLast(6)}",
                        date = target.date,
                        type = if (del) "مسح شراء" else "تعديل شراء",
                        note = itm?.name ?: "",
                        debit = if (delta > 0) delta else 0.0,
                        credit = if (delta < 0) -delta else 0.0,
                        balance = sp.balance,
                        ref = target.ref
                    )
                )
            } else if (sp == null && kotlin.math.abs(delta) >= 0.01) {
                val boxId = target.boxId ?: st.cashboxes.firstOrNull()?.id ?: 1L
                st.cash.add(
                    CashTransaction(
                        date = target.date,
                        type = "تسوية تعديل مشتريات",
                        ref = target.ref,
                        amount = -delta,
                        boxId = boxId,
                        currency = boxBase(st, boxId)
                    )
                )
                paid = round2((paid + delta).coerceAtLeast(0.0))
            }
            group.forEach { x ->
                x.invoiceTotal = invTotal
                x.paidAmount = paid
                x.dueAmount = round2((invTotal - paid).coerceAtLeast(0.0))
            }
            if (del) {
                st.purchases.removeAll { it.id == purchaseId }
            } else {
                target.qty = q
                target.cost = c
                target.total = total
                target.remainingQty = newLeft
            }
        }
        return null
    }

    fun changePurchaseSupplier(purchaseId: Long, newSupplierId: Long): String? {
        val cur = _store.value
        val p = cur.purchases.find { it.id == purchaseId } ?: return "الشراء غير موجود"
        if (p.supplierId == newSupplierId) return null
        if (cur.purchaseReturns.any { it.ref == p.ref }) return "لا يمكن: على هذه الفاتورة مرتجع مشتريات"
        if (cur.suppliers.none { it.id == newSupplierId }) return "المورد غير موجود"

        update { st ->
            val targetP = st.purchases.find { it.id == purchaseId } ?: return@update
            val from = targetP.supplierId?.let { sid -> st.suppliers.find { it.id == sid } }
            val to = st.suppliers.find { it.id == newSupplierId } ?: return@update
            val group = st.purchases.filter { it.ref == targetP.ref && it.supplierId == targetP.supplierId }
            val paid = targetP.paidAmount
            val moved = if (paid > 0.0) group else listOf(targetP)
            val rest = group.filter { it !in moved }
            val targetExisting = st.purchases.filter { it.ref == targetP.ref && it.supplierId == to.id }
            val movedTotal = round2(moved.sumOf { it.total })
            val debt = round2(movedTotal - paid)
            val targetPaid = round2((targetExisting.firstOrNull()?.paidAmount ?: 0.0) + paid)

            fun post(sp: Account?, v: Double, type: String) {
                if (sp == null || kotlin.math.abs(v) < 0.01) return
                sp.balance = round2(sp.balance + v)
                sp.transactions.add(
                    AccountTxn(
                        id = "PS-${System.currentTimeMillis().toString().takeLast(6)}",
                        date = targetP.date,
                        type = type,
                        note = "تغيير حساب المورد",
                        debit = if (v > 0) v else 0.0,
                        credit = if (v < 0) -v else 0.0,
                        balance = sp.balance,
                        ref = targetP.ref
                    )
                )
            }
            post(from, -debt, "نقل شراء")
            post(to, debt, "فاتورة شراء")
            moved.forEach { it.supplierId = to.id }
            val restTotal = round2(rest.sumOf { it.total })
            rest.forEach { it.invoiceTotal = restTotal; it.paidAmount = 0.0; it.dueAmount = restTotal }
            val combined = targetExisting + moved
            val combinedTotal = round2(combined.sumOf { it.total })
            combined.forEach {
                it.invoiceTotal = combinedTotal
                it.paidAmount = targetPaid
                it.dueAmount = round2((combinedTotal - targetPaid).coerceAtLeast(0.0))
            }
        }
        return null
    }

    // ===== Expense Line Edit / Delete / Change Owner (ui.js lines 47-109) =====
    fun changeExpenseLine(invId: String, lineIdx: Int, newAmount: Double?): String? {
        val cur = _store.value
        val inv = cur.expenseInvoices.find { it.id == invId } ?: return "الفاتورة غير موجودة"
        if (lineIdx !in inv.lines.indices) return "البند غير موجود"
        if (newAmount != null && newAmount <= 0.0) return "أدخل مبلغاً أكبر من صفر"

        update { st ->
            val targetInv = st.expenseInvoices.find { it.id == invId } ?: return@update
            val line = targetInv.lines.getOrNull(lineIdx) ?: return@update
            val del = newAmount == null
            val delta = round2((if (del) 0.0 else newAmount!!) - line.amount)
            val owner = st.expenseOwners.find { it.id == line.ownerId }
            if (owner != null && kotlin.math.abs(delta) >= 0.01) {
                owner.balance = round2(owner.balance + delta)
                owner.transactions.add(
                    AccountTxn(
                        id = "EXL-${System.currentTimeMillis().toString().takeLast(6)}",
                        date = targetInv.date,
                        type = if (del) "مسح مصروف" else "تعديل مصروف",
                        note = line.note.ifBlank { line.category },
                        debit = if (delta > 0) delta else 0.0,
                        credit = if (delta < 0) -delta else 0.0,
                        balance = owner.balance,
                        ref = targetInv.ref
                    )
                )
            }
            if (del) {
                targetInv.lines.removeAt(lineIdx)
            } else {
                line.amount = round2(newAmount!!)
            }
            targetInv.total = round2(targetInv.lines.sumOf { it.amount })
            if (targetInv.lines.isEmpty()) {
                st.expenseInvoices.removeAll { it.id == invId }
            }
        }
        return null
    }

    fun changeExpenseOwner(invId: String, lineIdx: Int, newOwnerId: Long, newAccountId: Long): String? {
        update { st ->
            val inv = st.expenseInvoices.find { it.id == invId } ?: return@update
            val line = inv.lines.getOrNull(lineIdx) ?: return@update
            val newOwner = st.expenseOwners.find { it.id == newOwnerId }
            val newType = st.expenseAccounts.find { it.id == newAccountId && it.fixed == null }
            if (newOwner != null && newOwner.id != line.ownerId) {
                val amt = line.amount
                val oldOwner = st.expenseOwners.find { it.id == line.ownerId }
                if (oldOwner != null && amt > 0.0) {
                    oldOwner.balance = round2(oldOwner.balance - amt)
                    oldOwner.transactions.add(
                        AccountTxn("EXO-${System.currentTimeMillis().toString().takeLast(5)}", inv.date, "نقل مصروف", line.note.ifBlank { line.category }, 0.0, amt, oldOwner.balance, inv.ref)
                    )
                }
                if (amt > 0.0) {
                    newOwner.balance = round2(newOwner.balance + amt)
                    newOwner.transactions.add(
                        AccountTxn("EXN-${System.currentTimeMillis().toString().takeLast(5)}", inv.date, "فاتورة مصروفات", line.note.ifBlank { line.category }, amt, 0.0, newOwner.balance, inv.ref)
                    )
                }
                line.ownerId = newOwner.id
                line.ownerName = newOwner.name
            }
            if (newType != null) {
                line.accountId = newType.id
                line.category = newType.name
            }
        }
        return null
    }

    // ===== Sale Distribution Line Edit / Remove (ui.js lines 116-146) =====
    fun changeSaleLine(saleId: String, lineIdx: Int, newQty: Double?): String? {
        val cur = _store.value
        val sale = cur.sales.find { it.id == saleId } ?: return "الفاتورة غير موجودة"
        val line = sale.items.getOrNull(lineIdx) ?: return "البند غير موجود"
        if (cur.salesReturns.any { it.invoiceId == sale.id }) return "لا يمكن: على هذه الفاتورة مرتجع مبيعات"
        val del = newQty == null
        if (!del && newQty!! <= 0.0) return "أدخل كمية أكبر من صفر، أو اختر إزالة التوزيع"
        val item = cur.items.find { it.id == line.itemId }
        if (!del && item != null && !cur.settings.negative && (newQty!! - line.qty) > qtyInDay(item, sale.warehouse) + 1e-6) {
            return "المخزون لا يكفي"
        }
        val newLineTotal = if (del) 0.0 else round2(newQty!! * line.price)
        val newSubtotal = round2(sale.items.sumOf { it.total } - line.total + newLineTotal)
        val newTotal = round2((newSubtotal - sale.discount).coerceAtLeast(0.0))
        val refund = round2((sale.paid - newTotal).coerceAtLeast(0.0))
        if (refund > 0.0 && sale.paidCurrency.isNotBlank() && sale.paidCurrency != cur.settings.currency) {
            return "لا يمكن: الفاتورة مدفوعة بعملة أجنبية، استخدم فاتورة مرتجعة"
        }

        update { st ->
            val targetSale = st.sales.find { it.id == saleId } ?: return@update
            val mutableLines = targetSale.items.toMutableList()
            val targetLine = mutableLines.getOrNull(lineIdx) ?: return@update
            val w = targetSale.warehouse
            val itm = st.items.find { it.id == targetLine.itemId }
            val oldQty = targetLine.qty
            restorePurchaseLots(st, targetLine.lotAllocations)
            if (itm != null) {
                itm.stock[w] = round2((itm.stock[w] ?: 0.0) + oldQty - (if (del) 0.0 else newQty!!))
                addMovement(st, "تعديل توزيع", itm.id, w, oldQty, if (del) 0.0 else newQty!!, targetSale.id)
            }
            if (del) {
                mutableLines.removeAt(lineIdx)
            } else {
                targetLine.qty = newQty!!
                targetLine.total = newLineTotal
                targetLine.lotAllocations = consumePurchaseLots(st, targetLine.itemId, w, newQty).toMutableList()
            }
            val newDue = round2(newTotal - (targetSale.paid - refund))
            val dueDelta = round2(newDue - targetSale.due)
            val cust = st.customers.find { it.id == targetSale.customerId }
            if (cust != null && kotlin.math.abs(dueDelta) >= 0.01) {
                cust.balance = round2(cust.balance + dueDelta)
                cust.transactions.add(
                    AccountTxn(
                        id = "SL-${System.currentTimeMillis().toString().takeLast(6)}",
                        date = targetSale.key,
                        type = if (del) "مسح توزيع" else "تعديل توزيع",
                        note = "تعديل التوزيع",
                        debit = if (dueDelta > 0) dueDelta else 0.0,
                        credit = if (dueDelta < 0) -dueDelta else 0.0,
                        balance = cust.balance,
                        ref = targetSale.id
                    )
                )
            }
            if (refund > 0.0) {
                val entry = st.cash.find { it.invoiceId == targetSale.id || it.ref == targetSale.id }
                val boxId = entry?.boxId ?: st.cashboxes.firstOrNull()?.id ?: 1L
                st.cash.add(
                    CashTransaction(
                        date = targetSale.date,
                        type = "رد مبلغ تعديل توزيع",
                        ref = targetSale.id,
                        amount = -refund,
                        boxId = boxId,
                        currency = boxBase(st, boxId),
                        invoiceId = targetSale.id
                    )
                )
            }
            targetSale.items = mutableLines
            targetSale.subtotal = newSubtotal
            targetSale.total = newTotal
            targetSale.due = newDue
            targetSale.paid = round2(targetSale.paid - refund)
            targetSale.cost = round2(mutableLines.sumOf { it.cost * it.qty })
            targetSale.profit = round2(targetSale.total - targetSale.cost)
            if (mutableLines.isEmpty()) {
                st.sales.removeAll { it.id == saleId }
            }
        }
        return null
    }

    // ===== Ledger Recompute, Verification, Bulk Operations (data.js lines 1390-1427) =====
    fun recomputeLedger(acc: Account) {
        val net = acc.transactions.sumOf { it.debit - it.credit }
        var run = acc.balance - net
        acc.transactions
            .withIndex()
            .sortedWith(compareBy({ it.value.date }, { it.index }))
            .forEach { (_, t) ->
                run = round2(run + t.debit - t.credit)
                t.balance = run
            }
    }

    fun toggleAccountVerified(kind: String, accountId: Long): Boolean {
        var isNowVerified = false
        update { st ->
            val acc = accountList(st, kind).find { it.id == accountId } ?: return@update
            if (acc.verifiedAt.isNotBlank()) {
                acc.verifiedAt = ""
                isNowVerified = false
            } else {
                acc.verifiedAt = todayIso()
                isNowVerified = true
            }
        }
        return isNowVerified
    }

    fun editAccountTxn(kind: String, accountId: Long, index: Int, newDate: String, newNote: String): String? {
        if (newDate.isBlank()) return "أدخل التاريخ"
        update { st ->
            val acc = accountList(st, kind).find { it.id == accountId } ?: return@update
            val txn = acc.transactions.getOrNull(index) ?: return@update
            txn.date = newDate.trim()
            txn.note = newNote.trim().ifBlank { "معاملة حساب" }
            recomputeLedger(acc)
        }
        return null
    }

    fun deleteAccountTxns(kind: String, accountId: Long, indices: Set<Int>) {
        if (indices.isEmpty()) return
        update { st ->
            val acc = accountList(st, kind).find { it.id == accountId } ?: return@update
            val remaining = mutableListOf<AccountTxn>()
            acc.transactions.forEachIndexed { idx, txn ->
                if (idx in indices) {
                    acc.balance = round2(acc.balance - (txn.debit - txn.credit))
                } else {
                    remaining.add(txn)
                }
            }
            acc.transactions = remaining
            recomputeLedger(acc)
        }
    }

    fun transferAccountTxns(kind: String, srcId: Long, dstId: Long, indices: Set<Int>, isCopy: Boolean) {
        if (indices.isEmpty() || srcId == dstId) return
        update { st ->
            val list = accountList(st, kind)
            val src = list.find { it.id == srcId } ?: return@update
            val dst = list.find { it.id == dstId } ?: return@update
            val picked = indices.sorted().mapNotNull { src.transactions.getOrNull(it) }
            if (picked.isEmpty()) return@update
            val delta = round2(picked.sumOf { it.debit - it.credit })
            val copies = picked.map { it.copy() }
            if (!isCopy) {
                val remaining = mutableListOf<AccountTxn>()
                src.transactions.forEachIndexed { idx, txn ->
                    if (idx in indices) {
                        src.balance = round2(src.balance - (txn.debit - txn.credit))
                    } else {
                        remaining.add(txn)
                    }
                }
                src.transactions = remaining
                recomputeLedger(src)
            }
            dst.transactions.addAll(copies)
            dst.balance = round2(dst.balance + delta)
            recomputeLedger(dst)
        }
    }

    // ===== Account & Folder Edit / Delete / Move / Copy =====
    fun editAccount(kind: String, accountId: Long, name: String, phone: String, creditLimit: Double) {
        update { st ->
            accountList(st, kind).find { it.id == accountId }?.let {
                it.name = name.trim()
                it.phone = phone.trim()
                it.creditLimit = creditLimit
            }
        }
    }

    fun deleteAccount(kind: String, accountId: Long) {
        update { st ->
            accountList(st, kind).removeAll { it.id == accountId }
        }
    }

    fun moveOrCopyAccountToFolder(kind: String, accountId: Long, targetFolderId: String, isCopy: Boolean) {
        update { st ->
            val list = accountList(st, kind)
            val acc = list.find { it.id == accountId } ?: return@update
            if (!isCopy) {
                acc.folderId = targetFolderId
            } else {
                val copy = acc.copy(
                    id = System.currentTimeMillis(),
                    folderId = targetFolderId,
                    transactions = acc.transactions.map { it.copy() }.toMutableList(),
                    transfers = acc.transfers.mapValues { it.value.copy() }.toMutableMap()
                )
                list.add(copy)
            }
        }
    }

    fun renameFolder(kind: String, folderId: String, newName: String) {
        update { st ->
            folderList(st, kind).find { it.id == folderId }?.name = newName.trim()
        }
    }

    fun deleteFolder(kind: String, folderId: String): String? {
        val cur = _store.value
        if (accountList(cur, kind).any { it.folderId == folderId }) {
            return "انقل حسابات المجلد أو احذفها أولاً"
        }
        update { st ->
            folderList(st, kind).removeAll { it.id == folderId }
        }
        return null
    }

    // ===== Day Groups & Days Create / Edit / Delete =====
    private const val MAX_AUTO_GROUP_DAYS = 366

    fun expandDateRange(startIso: String, endIso: String): Result<List<String>> {
        val start = startIso.trim()
        val end = endIso.trim()
        if (start.isBlank() || end.isBlank()) return Result.success(emptyList())
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
            val startDate = sdf.parse(start)
                ?: return Result.failure(IllegalArgumentException("تاريخ البداية غير صالح"))
            val endDate = sdf.parse(end)
                ?: return Result.failure(IllegalArgumentException("تاريخ النهاية غير صالح"))
            if (endDate.before(startDate)) {
                return Result.failure(IllegalArgumentException("تاريخ النهاية يجب أن يكون بعد أو يساوي تاريخ البداية"))
            }
            val cal = Calendar.getInstance().apply { time = startDate }
            val endCal = Calendar.getInstance().apply { time = endDate }
            val dates = mutableListOf<String>()
            while (!cal.after(endCal)) {
                if (dates.size >= MAX_AUTO_GROUP_DAYS) {
                    return Result.failure(IllegalArgumentException("النطاق كبير جداً (الحد الأقصى $MAX_AUTO_GROUP_DAYS يوماً)"))
                }
                dates.add(sdf.format(cal.time))
                cal.add(Calendar.DAY_OF_MONTH, 1)
            }
            Result.success(dates)
        } catch (_: Exception) {
            Result.failure(IllegalArgumentException("صيغة التاريخ غير صالحة (YYYY-MM-DD)"))
        }
    }

    private fun formatArabicDayName(iso: String): String {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
            val date = sdf.parse(iso) ?: return "يوم $iso"
            val out = SimpleDateFormat("EEEE، d MMMM yyyy", Locale("ar", "YE"))
            "يوم ${out.format(date)}".toEnglishDigits()
        } catch (_: Exception) {
            "يوم $iso"
        }
    }

    private fun appendMissingDaysInRange(
        st: YafaceStore,
        groupId: String,
        dates: List<String>,
        defaultLocation: String = "الرئيسي"
    ): Pair<Int, Int> {
        val existingDates = st.warehouses.map { it.date }.toMutableSet()
        var nextId = maxOf(
            System.currentTimeMillis(),
            (st.warehouses.maxOfOrNull { it.id } ?: 0L) + 1L
        )
        var created = 0
        var skipped = 0
        dates.forEach { d ->
            if (d in existingDates) {
                skipped++
            } else {
                st.warehouses.add(
                    WarehouseDay(
                        id = nextId++,
                        name = formatArabicDayName(d),
                        date = d,
                        location = defaultLocation,
                        groupId = groupId
                    )
                )
                existingDates.add(d)
                created++
            }
        }
        return created to skipped
    }

    fun createDayGroupWithDays(
        name: String,
        start: String,
        end: String,
        accountIds: List<String> = emptyList()
    ): Result<Pair<Int, Int>> {
        val cleanName = name.trim()
        if (cleanName.isBlank()) {
            return Result.failure(IllegalArgumentException("أدخل اسم المجموعة"))
        }
        val datesResult = expandDateRange(start, end)
        val dates = datesResult.getOrElse { return Result.failure(it) }
        var created = 0
        var skipped = 0
        val newGroupId = "dg-${System.currentTimeMillis()}"
        update { st ->
            st.dayGroups.add(
                DayGroup(
                    id = newGroupId,
                    name = cleanName,
                    start = start.trim(),
                    end = end.trim(),
                    accountIds = accountIds.toMutableList()
                )
            )
            if (dates.isNotEmpty()) {
                val res = appendMissingDaysInRange(st, newGroupId, dates)
                created = res.first
                skipped = res.second
            }
        }
        return Result.success(created to skipped)
    }

    fun editDayGroup(
        groupId: String,
        name: String,
        start: String,
        end: String,
        accountIds: List<String>? = null
    ): Result<Pair<Int, Int>> {
        val dates = expandDateRange(start, end).getOrElse { return Result.failure(it) }
        var created = 0
        var skipped = 0
        update { st ->
            st.dayGroups.find { it.id == groupId }?.let {
                it.name = name.trim()
                it.start = start.trim()
                it.end = end.trim()
                if (accountIds != null) {
                    it.accountIds = accountIds.toMutableList()
                }
                if (dates.isNotEmpty()) {
                    val res = appendMissingDaysInRange(st, groupId, dates)
                    created = res.first
                    skipped = res.second
                }
            }
        }
        return Result.success(created to skipped)
    }

    fun deleteDayGroup(groupId: String): String? {
        val cur = _store.value
        if (cur.warehouses.any { it.groupId == groupId }) {
            return "احذف أو انقل الأيام داخل المجموعة أولاً"
        }
        if (cur.dayGroups.size <= 1) {
            return "يجب الإبقاء على مجموعة واحدة على الأقل"
        }
        update { st ->
            st.dayGroups.removeAll { it.id == groupId }
        }
        return null
    }

    fun editDay(dayId: Long, date: String, name: String, location: String, groupId: String): String? {
        val cur = _store.value
        val grp = cur.dayGroups.find { it.id == groupId } ?: return "المجموعة غير موجودة"
        if ((grp.start.isNotBlank() && date < grp.start) || (grp.end.isNotBlank() && date > grp.end)) {
            return "التاريخ خارج نطاق المجموعة المختارة"
        }
        if (cur.warehouses.any { it.date == date && it.id != dayId }) {
            return "يوجد يوم مسجل بهذا التاريخ مسبقاً"
        }
        update { st ->
            st.warehouses.find { it.id == dayId }?.let {
                it.date = date
                it.name = name
                it.location = location.trim()
                it.groupId = groupId
            }
        }
        return null
    }

    fun deleteDay(dayId: Long): String? {
        val cur = _store.value
        val hasActivity = cur.purchases.any { it.wh == dayId } ||
            cur.sales.any { it.warehouse == dayId } ||
            cur.expenseInvoices.any { it.dayId == dayId }
        if (hasActivity) {
            return "لا يمكن مسح يوم يحتوي على مشتريات أو توزيع أو مخروجات"
        }
        update { st ->
            st.warehouses.removeAll { it.id == dayId }
        }
        return null
    }

    // ===== Expense Accounts Rename / Delete (ui.js lines 214-229) =====
    fun renameExpenseAccount(accountId: Long, newName: String): String? {
        val trimmed = newName.trim()
        if (trimmed.isBlank()) return "أدخل اسم الحساب"
        val cur = _store.value
        if (cur.expenseAccounts.any { it.id != accountId && it.name == trimmed }) {
            return "يوجد حساب بهذا الاسم"
        }
        update { st ->
            val acc = st.expenseAccounts.find { it.id == accountId } ?: return@update
            if (acc.fixed != null) return@update
            acc.name = trimmed
            st.expenseInvoices.forEach { inv ->
                inv.lines.filter { it.accountId == accountId }.forEach { it.category = trimmed }
            }
            st.operatingExpenses.filter { it.accountId == accountId }.forEach { it.category = trimmed }
        }
        return null
    }

    fun deleteExpenseAccount(accountId: Long): String? {
        val cur = _store.value
        val acc = cur.expenseAccounts.find { it.id == accountId } ?: return "الحساب غير موجود"
        if (acc.fixed != null) return "لا يمكن مسح حساب ثابت"
        val used = cur.expenseInvoices.any { i -> i.lines.any { it.accountId == accountId } } ||
            cur.operatingExpenses.any { it.accountId == accountId }
        if (used) return "لا يمكن مسح الحساب لأنه يحمل سندات"
        update { st ->
            st.expenseAccounts.removeAll { it.id == accountId }
        }
        return null
    }

    // ===== Cashbox Delete =====
    fun deleteCashbox(boxId: Long): String? {
        val cur = _store.value
        if (cur.cash.any { it.boxId == boxId }) return "لا يمكن مسح صندوق يحتوي على حركات"
        if (cur.cashboxes.count { it.scope == (cur.cashboxes.find { b -> b.id == boxId }?.scope ?: "main") } <= 1) {
            return "يجب الإبقاء على صندوق واحد على الأقل"
        }
        update { st -> st.cashboxes.removeAll { it.id == boxId } }
        return null
    }

    // ===== Seller Branch System (#accountBranches & #controlPage, data.js lines 1068-1611 + ui.js 282-298) =====
    data class SellerDayRow(
        val date: String,
        val qty: Double,
        val buy: Double,
        val exp: Double
    )

    data class SellerTransferResult(
        val transfer: BranchTransfer,
        val dayRows: List<SellerDayRow>,
        val oldTotal: Double,
        val oldPrice: Double,
        val newPrice: Double,
        val rentRada: Double,
        val rentShip: Double,
        val weeklySale: Double,
        val exchange: Double,
        val newTotal: Double,
        val totalExpenses: Double,
        val diff: Double,
        val label: String,
        val qty: Double,
        val gap: Double
    )

    data class SellerControlAmount(
        val amount: Double,
        val isDebit: Boolean,
        val title: String,
        val note: String
    )

    fun copiedGroupsFor(s: YafaceStore, customer: Account): List<DayGroup> {
        val cid = customer.id.toString()
        return s.dayGroups.filter { cid in it.accountIds }
    }

    fun sellerDayInvoicesIn(s: YafaceStore, customer: Account, group: DayGroup): List<SellerDayRow> {
        val manual = customer.dayInvoices
            .filter { (group.start.isBlank() || it.date >= group.start) && (group.end.isBlank() || it.date <= group.end) }
            .map { SellerDayRow(it.date, it.qty, it.buy, it.exp) }

        val dist = s.warehouses
            .filter { it.groupId == group.id }
            .mapNotNull { w ->
                val bought = s.purchases.filter { it.wh == w.id }.sumOf { it.qty }
                val spent = s.expenseInvoices.filter { it.dayId == w.id }.sumOf { it.total }
                var qtySum = 0.0
                var buySum = 0.0
                s.sales.filter { it.warehouse == w.id && it.customerId == customer.id }.forEach { sale ->
                    sale.items.forEach { x ->
                        var q = 0.0
                        var v = 0.0
                        x.lotAllocations.forEach { a ->
                            val p = s.purchases.find { it.id == a.purchaseId }
                            if (p != null) {
                                q += a.qty
                                v += a.qty * p.cost
                            }
                        }
                        qtySum += x.qty
                        buySum += v + kotlin.math.max(0.0, x.qty - q) * x.cost
                    }
                }
                if (qtySum > 0.0) {
                    val expShare = if (bought > 0.0) (spent / bought) * qtySum else 0.0
                    SellerDayRow(w.date, round2(qtySum), round2(buySum), round2(expShare))
                } else null
            }

        return (manual + dist).sortedBy { it.date }
    }

    fun calcSellerTransfer(s: YafaceStore, customer: Account, group: DayGroup): SellerTransferResult {
        val t = customer.transfers[group.id] ?: BranchTransfer()
        val rows = sellerDayInvoicesIn(s, customer, group)
        val byDate = linkedMapOf<String, SellerDayRow>()
        rows.forEach { r ->
            val cur = byDate[r.date]
            byDate[r.date] = if (cur == null) r else SellerDayRow(
                r.date,
                round2(cur.qty + r.qty),
                round2(cur.buy + r.buy),
                round2(cur.exp + r.exp)
            )
        }
        if (group.start.isNotBlank() && group.end.isNotBlank()) {
            try {
                val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                val startD = sdf.parse(group.start)
                val endD = sdf.parse(group.end)
                if (startD != null && endD != null && !startD.after(endD)) {
                    val cal = java.util.Calendar.getInstance()
                    cal.time = startD
                    var guard = 0
                    while (!cal.time.after(endD) && guard < 400) {
                        val key = sdf.format(cal.time)
                        if (!byDate.containsKey(key)) byDate[key] = SellerDayRow(key, 0.0, 0.0, 0.0)
                        cal.add(java.util.Calendar.DAY_OF_MONTH, 1)
                        guard++
                    }
                }
            } catch (_: Exception) {
            }
        }
        val dayRows = byDate.values.sortedBy { it.date }
        val oldTotal = round2(dayRows.sumOf { it.buy + it.exp })
        val exchange = if (t.oldPrice > 0.0) kotlin.math.round((oldTotal / t.oldPrice) * 1_000_000.0) / 1_000_000.0 else 0.0
        val newTotal = round2(exchange * t.newPrice)
        val totalExpenses = round2(newTotal + t.rentRada + t.rentShip)
        val diff = round2(t.weeklySale - totalExpenses)
        val label = when {
            diff > 1e-6 -> "ربح"
            diff < -1e-6 -> "خسارة"
            else -> "متوازن"
        }
        val qty = round2(rows.sumOf { it.qty })
        val gap = round2(t.weeklySale - newTotal)
        return SellerTransferResult(
            transfer = t,
            dayRows = dayRows,
            oldTotal = oldTotal,
            oldPrice = t.oldPrice,
            newPrice = t.newPrice,
            rentRada = t.rentRada,
            rentShip = t.rentShip,
            weeklySale = t.weeklySale,
            exchange = exchange,
            newTotal = newTotal,
            totalExpenses = totalExpenses,
            diff = diff,
            label = label,
            qty = qty,
            gap = gap
        )
    }

    fun sellerControlAmount(kind: String, r: SellerTransferResult): SellerControlAmount {
        if (kind == "sales") {
            return SellerControlAmount(round2(r.weeklySale), isDebit = false, title = "حوالات المبيعات", note = "لكم")
        }
        val half = round2(kotlin.math.abs(r.diff) / 2.0)
        val title = if (kind == "p1") "أرباح وسحوبات 1" else "أرباح وسحوبات 2"
        return when {
            r.diff > 0.0 -> SellerControlAmount(half, isDebit = false, title = title, note = "لكم")
            r.diff < 0.0 -> SellerControlAmount(half, isDebit = true, title = title, note = "عليكم (خسارة)")
            else -> SellerControlAmount(0.0, isDebit = false, title = "", note = "")
        }
    }

    fun saveSellerTransferInputs(
        customerId: Long,
        groupId: String,
        oldPrice: Double,
        newPrice: Double,
        rentRada: Double,
        rentShip: Double,
        weeklySale: Double
    ) {
        update { st ->
            st.customers.find { it.id == customerId }?.let { c ->
                c.transfers[groupId] = BranchTransfer(
                    oldPrice = oldPrice,
                    newPrice = newPrice,
                    rentRada = rentRada,
                    rentShip = rentShip,
                    weeklySale = weeklySale
                )
            }
        }
    }

    fun postSellerControl(customerId: Long, kind: String, groupId: String): String? {
        val cur = _store.value
        val c = cur.customers.find { it.id == customerId } ?: return "الحساب غير موجود"
        val g = cur.dayGroups.find { it.id == groupId } ?: return "المجموعة غير موجودة"
        val key = "${kind}_$groupId"
        if (c.postedBranch[key] == true) return "تم الترحيل مسبقاً"
        val amt = sellerControlAmount(kind, calcSellerTransfer(cur, c, g))
        if (amt.amount <= 0.0) return "لا يوجد مبلغ للترحيل"
        update { st ->
            val target = st.customers.find { it.id == customerId } ?: return@update
            val grp = st.dayGroups.find { it.id == groupId } ?: return@update
            val d = if (amt.isDebit) amt.amount else 0.0
            val cr = if (amt.isDebit) 0.0 else amt.amount
            target.balance = round2(target.balance + d - cr)
            target.transactions.add(
                AccountTxn(
                    id = "BR-${System.currentTimeMillis().toString().takeLast(6)}",
                    date = grp.end.ifBlank { todayIso() },
                    type = amt.title,
                    note = amt.note,
                    debit = d,
                    credit = cr,
                    balance = target.balance,
                    ref = grp.name,
                    groupId = grp.id,
                    kind = kind
                )
            )
            target.postedBranch[key] = true
        }
        return null
    }

    fun postAllPendingSellerControl(customerId: Long, kind: String): Int {
        val cur = _store.value
        val c = cur.customers.find { it.id == customerId } ?: return 0
        val pendingGroups = copiedGroupsFor(cur, c).filter { g ->
            c.postedBranch["${kind}_${g.id}"] != true &&
                sellerControlAmount(kind, calcSellerTransfer(cur, c, g)).amount > 0.0
        }
        var count = 0
        pendingGroups.forEach { g ->
            if (postSellerControl(customerId, kind, g.id) == null) count++
        }
        return count
    }

    fun addManualSellerDayInvoice(customerId: Long, groupId: String, date: String, qty: Double, buy: Double, exp: Double): String? {
        val cur = _store.value
        val g = cur.dayGroups.find { it.id == groupId } ?: return "المجموعة غير موجودة"
        if (date.isBlank()) return "اختر التاريخ"
        if ((g.start.isNotBlank() && date < g.start) || (g.end.isNotBlank() && date > g.end)) return "التاريخ خارج نطاق المجموعة"
        if (qty <= 0.0) return "أدخل عدد الحبة"
        if (buy < 0.0) return "أدخل سعر الشراء"
        update { st ->
            val c = st.customers.find { it.id == customerId } ?: return@update
            c.dayInvoices.add(DayInvoice(date, qty, buy, exp.coerceAtLeast(0.0)))
        }
        return null
    }
}


