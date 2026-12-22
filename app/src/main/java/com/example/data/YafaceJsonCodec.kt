package com.example.data

import org.json.JSONArray
import org.json.JSONObject

object YafaceJsonCodec {

    fun encode(store: YafaceStore): String = JSONObject().apply {
        put("settings", encodeSettings(store.settings))
        put("currencies", JSONArray().apply {
            store.currencies.forEach { c ->
                put(JSONObject().put("name", c.name).put("rate", c.rate))
            }
        })
        put("measureUnits", JSONArray().apply { store.measureUnits.forEach { put(it) } })
        put("dayGroups", JSONArray().apply {
            store.dayGroups.forEach { g ->
                put(JSONObject().apply {
                    put("id", g.id)
                    put("name", g.name)
                    put("start", g.start)
                    put("end", g.end)
                    put("accountIds", JSONArray().apply { g.accountIds.forEach { put(it) } })
                })
            }
        })
        put("warehouses", JSONArray().apply {
            store.warehouses.forEach { w ->
                put(JSONObject().apply {
                    put("id", w.id)
                    put("name", w.name)
                    put("date", w.date)
                    put("location", w.location)
                    put("groupId", w.groupId)
                })
            }
        })
        put("items", JSONArray().apply {
            store.items.forEach { i ->
                put(JSONObject().apply {
                    put("id", i.id)
                    put("name", i.name)
                    put("barcode", i.barcode)
                    put("category", i.category)
                    put("unit", i.unit)
                    put("cost", i.cost)
                    put("margin", i.margin)
                    put("price", i.price)
                    put("min", i.min)
                    put("stock", JSONObject().apply {
                        i.stock.forEach { (k, v) -> put(k.toString(), v) }
                    })
                })
            }
        })
        put("itemGroups", JSONArray().apply {
            store.itemGroups.forEach { g ->
                put(JSONObject().put("id", g.id).put("name", g.name).put("unit", g.unit))
            }
        })
        put("customerFolders", encodeFolders(store.customerFolders))
        put("supplierFolders", encodeFolders(store.supplierFolders))
        put("expenseOwnerFolders", encodeFolders(store.expenseOwnerFolders))
        put("rentOwnerFolders", encodeFolders(store.rentOwnerFolders))
        put("customers", encodeAccounts(store.customers))
        put("suppliers", encodeAccounts(store.suppliers))
        put("expenseOwners", encodeAccounts(store.expenseOwners))
        put("rentOwners", encodeAccounts(store.rentOwners))
        put("supplierPayments", JSONArray().apply {
            store.supplierPayments.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("date", p.date)
                    put("supplierId", p.supplierId)
                    put("amount", p.amount)
                    put("boxId", p.boxId)
                    put("note", p.note)
                })
            }
        })
        put("cashboxes", JSONArray().apply {
            store.cashboxes.forEach { b ->
                put(JSONObject().apply {
                    put("id", b.id)
                    put("name", b.name)
                    put("opening", b.opening)
                    put("scope", b.scope)
                })
            }
        })
        put("cash", JSONArray().apply {
            store.cash.forEach { t ->
                put(JSONObject().apply {
                    put("date", t.date)
                    put("type", t.type)
                    put("ref", t.ref)
                    put("amount", t.amount)
                    put("boxId", t.boxId)
                    put("currency", t.currency)
                    if (t.units != null) put("units", t.units)
                    if (t.rate != null) put("rate", t.rate)
                    if (t.cost != null) put("cost", t.cost)
                    if (t.invoiceId != null) put("invoiceId", t.invoiceId)
                    if (t.vid != null) put("vid", t.vid)
                    if (!t.receipt.isNullOrBlank()) put("receipt", t.receipt)
                })
            }
        })
        put("sales", JSONArray().apply {
            store.sales.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("date", s.date)
                    put("key", s.key)
                    put("customerId", s.customerId)
                    put("customer", s.customer)
                    put("warehouse", s.warehouse)
                    put("subtotal", s.subtotal)
                    put("discount", s.discount)
                    put("total", s.total)
                    put("paid", s.paid)
                    put("due", s.due)
                    put("cost", s.cost)
                    put("profit", s.profit)
                    put("paidCurrency", s.paidCurrency)
                    put("paidUnits", s.paidUnits)
                    put("paidRate", s.paidRate)
                    put("status", s.status)
                    put("items", JSONArray().apply {
                        s.items.forEach { l ->
                            put(JSONObject().apply {
                                put("itemId", l.itemId)
                                put("name", l.name)
                                put("qty", l.qty)
                                put("price", l.price)
                                put("cost", l.cost)
                                put("total", l.total)
                                put("lotAllocations", JSONArray().apply {
                                    l.lotAllocations.forEach { a ->
                                        put(JSONObject().put("purchaseId", a.purchaseId).put("qty", a.qty))
                                    }
                                })
                            })
                        }
                    })
                })
            }
        })
        put("salesReturns", JSONArray().apply {
            store.salesReturns.forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id)
                    put("date", r.date)
                    put("invoiceId", r.invoiceId)
                    put("customer", r.customer)
                    put("total", r.total)
                    put("cost", r.cost)
                    put("cashPart", r.cashPart)
                    put("method", r.method)
                })
            }
        })
        put("purchases", JSONArray().apply {
            store.purchases.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("date", p.date)
                    put("ref", p.ref)
                    put("itemId", p.itemId)
                    put("wh", p.wh)
                    put("qty", p.qty)
                    put("cost", p.cost)
                    put("total", p.total)
                    put("supplierId", p.supplierId ?: -1L)
                    put("boxId", p.boxId ?: -1L)
                    put("invoiceTotal", p.invoiceTotal)
                    put("paidAmount", p.paidAmount)
                    put("dueAmount", p.dueAmount)
                    put("expiryDate", p.expiryDate)
                    put("remainingQty", p.remainingQty)
                })
            }
        })
        put("purchaseReturns", JSONArray().apply {
            store.purchaseReturns.forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id)
                    put("date", r.date)
                    put("ref", r.ref)
                    put("supplier", r.supplier)
                    put("total", r.total)
                    put("debtPart", r.debtPart)
                    put("cashPart", r.cashPart)
                    put("items", JSONArray().apply {
                        r.items.forEach { itx ->
                            put(JSONObject().put("itemId", itx.itemId).put("qty", itx.qty).put("cost", itx.cost))
                        }
                    })
                })
            }
        })
        put("transfers", JSONArray().apply {
            store.transfers.forEach { t ->
                put(JSONObject().apply {
                    put("date", t.date)
                    put("itemId", t.itemId)
                    put("itemName", t.itemName)
                    put("fromWh", t.fromWh)
                    put("toWh", t.toWh)
                    put("qty", t.qty)
                })
            }
        })
        put("movements", JSONArray().apply {
            store.movements.forEach { m ->
                put(JSONObject().apply {
                    put("date", m.date)
                    put("type", m.type)
                    put("itemId", m.itemId)
                    put("wh", m.wh)
                    put("inQty", m.inQty)
                    put("outQty", m.outQty)
                    put("note", m.note)
                })
            }
        })
        put("expiryLosses", JSONArray().apply {
            store.expiryLosses.forEach { l ->
                put(JSONObject().apply {
                    put("id", l.id)
                    put("date", l.date)
                    put("itemId", l.itemId)
                    put("itemName", l.itemName)
                    put("wh", l.wh)
                    put("qty", l.qty)
                    put("cost", l.cost)
                    put("amount", l.amount)
                    put("note", l.note)
                })
            }
        })
        put("expenseAccounts", JSONArray().apply {
            store.expenseAccounts.forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id)
                    put("name", a.name)
                    if (a.fixed != null) put("fixed", a.fixed)
                })
            }
        })
        put("expenseInvoices", JSONArray().apply {
            store.expenseInvoices.forEach { inv ->
                put(JSONObject().apply {
                    put("id", inv.id)
                    put("ref", inv.ref)
                    put("date", inv.date)
                    put("dayId", inv.dayId)
                    put("total", inv.total)
                    put("lines", JSONArray().apply {
                        inv.lines.forEach { l ->
                            put(JSONObject().apply {
                                put("accountId", l.accountId)
                                put("category", l.category)
                                put("ownerId", l.ownerId)
                                put("ownerName", l.ownerName)
                                put("note", l.note)
                                put("amount", l.amount)
                            })
                        }
                    })
                })
            }
        })
        put("operatingExpenses", JSONArray().apply {
            store.operatingExpenses.forEach { e ->
                put(JSONObject().apply {
                    put("id", e.id)
                    put("date", e.date)
                    put("accountId", e.accountId)
                    put("category", e.category)
                    put("amount", e.amount)
                    put("boxId", e.boxId)
                    put("beneficiary", e.beneficiary)
                    put("ref", e.ref)
                    put("note", e.note)
                })
            }
        })
        put("backupHistory", JSONArray().apply {
            store.backupHistory.forEach { b ->
                put(JSONObject().put("date", b.date).put("sizeBytes", b.sizeBytes).put("label", b.label))
            }
        })
        put("trashItems", JSONArray().apply {
            store.trashItems.forEach { t ->
                put(JSONObject().put("id", t.id).put("date", t.date).put("kind", t.kind).put("title", t.title))
            }
        })
    }.toString()

    fun decode(raw: String): YafaceStore {
        val obj = JSONObject(raw)
        val seed = createSeedStore()
        val settings = obj.optJSONObject("settings")?.let { decodeSettings(it) } ?: seed.settings
        val currencies = mutableListOf<CurrencyItem>().apply {
            val arr = obj.optJSONArray("currencies")
            if (arr != null) for (i in 0 until arr.length()) {
                val c = arr.optJSONObject(i) ?: continue
                add(CurrencyItem(c.optString("name", "ريال يمني"), c.optDouble("rate", 1.0)))
            }
            if (isEmpty()) add(CurrencyItem(settings.currency.ifBlank { "ريال يمني" }, 1.0))
        }
        val measureUnits = mutableListOf<String>().apply {
            val arr = obj.optJSONArray("measureUnits")
            if (arr != null) for (i in 0 until arr.length()) add(arr.optString(i))
            if (isEmpty()) addAll(defaultMeasureUnits())
        }
        val dayGroups = mutableListOf<DayGroup>().apply {
            val arr = obj.optJSONArray("dayGroups")
            if (arr != null) for (i in 0 until arr.length()) {
                val g = arr.optJSONObject(i) ?: continue
                val ids = mutableListOf<String>()
                g.optJSONArray("accountIds")?.let { a ->
                    for (j in 0 until a.length()) ids.add(a.optString(j))
                }
                add(DayGroup(g.optString("id"), g.optString("name"), g.optString("start"), g.optString("end"), ids))
            }
        }
        val warehouses = mutableListOf<WarehouseDay>().apply {
            val arr = obj.optJSONArray("warehouses")
            if (arr != null) for (i in 0 until arr.length()) {
                val w = arr.optJSONObject(i) ?: continue
                add(
                    WarehouseDay(
                        id = w.optLong("id", i + 1L),
                        name = w.optString("name", "يوم ${i + 1}"),
                        date = w.optString("date", todayIso()),
                        location = w.optString("location", "الرئيسي"),
                        groupId = w.optString("groupId", dayGroups.firstOrNull()?.id ?: "")
                    )
                )
            }
        }
        val items = mutableListOf<StoreItem>().apply {
            val arr = obj.optJSONArray("items")
            if (arr != null) for (i in 0 until arr.length()) {
                val x = arr.optJSONObject(i) ?: continue
                val stock = mutableMapOf<Long, Double>()
                x.optJSONObject("stock")?.let { st ->
                    val keys = st.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        k.toLongOrNull()?.let { stock[it] = st.optDouble(k, 0.0) }
                    }
                }
                add(
                    StoreItem(
                        id = x.optLong("id"),
                        name = x.optString("name"),
                        barcode = x.optString("barcode"),
                        category = x.optString("category", "عام"),
                        unit = x.optString("unit", "حبة"),
                        cost = x.optDouble("cost", 0.0),
                        margin = x.optDouble("margin", 0.0),
                        price = x.optDouble("price", 0.0),
                        min = x.optDouble("min", 5.0),
                        stock = stock
                    )
                )
            }
        }
        val itemGroups = mutableListOf<ItemGroup>().apply {
            val arr = obj.optJSONArray("itemGroups")
            if (arr != null) for (i in 0 until arr.length()) {
                val g = arr.optJSONObject(i) ?: continue
                add(ItemGroup(g.optLong("id", i + 1L), g.optString("name"), g.optString("unit", "حبة")))
            }
        }
        val customerFolders = decodeFolders(obj.optJSONArray("customerFolders"), "", "")
        val supplierFolders = decodeFolders(obj.optJSONArray("supplierFolders"), "", "")
        val expenseOwnerFolders = decodeFolders(obj.optJSONArray("expenseOwnerFolders"), "", "")
        val rentOwnerFolders = decodeFolders(obj.optJSONArray("rentOwnerFolders"), "", "")
        val customers = decodeAccounts(obj.optJSONArray("customers"), customerFolders.firstOrNull()?.id ?: "")
        val suppliers = decodeAccounts(obj.optJSONArray("suppliers"), supplierFolders.firstOrNull()?.id ?: "")
        val expenseOwners = decodeAccounts(obj.optJSONArray("expenseOwners"), expenseOwnerFolders.firstOrNull()?.id ?: "")
        val rentOwners = decodeAccounts(obj.optJSONArray("rentOwners"), rentOwnerFolders.firstOrNull()?.id ?: "")
        val cashboxes = mutableListOf<Cashbox>().apply {
            val arr = obj.optJSONArray("cashboxes")
            if (arr != null) for (i in 0 until arr.length()) {
                val b = arr.optJSONObject(i) ?: continue
                add(Cashbox(b.optLong("id", i + 1L), b.optString("name"), b.optDouble("opening", 0.0), b.optString("scope", "main")))
            }
            if (isEmpty()) {
                add(Cashbox(1L, "الصندوق الرئيسي", 0.0, "main"))
                add(Cashbox(2L, "صندوق الجنوب الرئيسي", 0.0, "south"))
            }
        }
        val cash = mutableListOf<CashTransaction>().apply {
            val arr = obj.optJSONArray("cash")
            if (arr != null) for (i in 0 until arr.length()) {
                val t = arr.optJSONObject(i) ?: continue
                add(
                    CashTransaction(
                        date = t.optString("date"),
                        type = t.optString("type"),
                        ref = t.optString("ref"),
                        amount = t.optDouble("amount", 0.0),
                        boxId = t.optLong("boxId", cashboxes.first().id),
                        currency = t.optString("currency", settings.currency),
                        units = if (t.has("units")) t.optDouble("units") else null,
                        rate = if (t.has("rate")) t.optDouble("rate") else null,
                        cost = if (t.has("cost")) t.optDouble("cost") else null,
                        invoiceId = if (t.has("invoiceId")) t.optString("invoiceId") else null,
                        vid = if (t.has("vid")) t.optString("vid") else null,
                        receipt = if (t.has("receipt")) t.optString("receipt").takeIf { it.isNotBlank() } else null
                    )
                )
            }
        }
        val sales = mutableListOf<SaleInvoice>().apply {
            val arr = obj.optJSONArray("sales")
            if (arr != null) for (i in 0 until arr.length()) {
                val s = arr.optJSONObject(i) ?: continue
                val lines = mutableListOf<SaleLine>()
                s.optJSONArray("items")?.let { la ->
                    for (j in 0 until la.length()) {
                        val l = la.optJSONObject(j) ?: continue
                        val lots = mutableListOf<LotAllocation>()
                        l.optJSONArray("lotAllocations")?.let { aa ->
                            for (k in 0 until aa.length()) {
                                val a = aa.optJSONObject(k) ?: continue
                                lots.add(LotAllocation(a.optLong("purchaseId"), a.optDouble("qty")))
                            }
                        }
                        lines.add(
                            SaleLine(
                                l.optLong("itemId"),
                                l.optString("name"),
                                l.optDouble("qty"),
                                l.optDouble("price"),
                                l.optDouble("cost"),
                                l.optDouble("total"),
                                lots
                            )
                        )
                    }
                }
                add(
                    SaleInvoice(
                        id = s.optString("id"),
                        date = s.optString("date"),
                        key = s.optString("key"),
                        customerId = s.optLong("customerId"),
                        customer = s.optString("customer"),
                        warehouse = s.optLong("warehouse"),
                        items = lines,
                        subtotal = s.optDouble("subtotal"),
                        discount = s.optDouble("discount"),
                        total = s.optDouble("total"),
                        paid = s.optDouble("paid"),
                        due = s.optDouble("due"),
                        cost = s.optDouble("cost"),
                        profit = s.optDouble("profit"),
                        paidCurrency = s.optString("paidCurrency"),
                        paidUnits = s.optDouble("paidUnits", 0.0),
                        paidRate = s.optDouble("paidRate", 1.0),
                        status = s.optString("status", "مكتملة")
                    )
                )
            }
        }
        val salesReturns = mutableListOf<SalesReturn>().apply {
            val arr = obj.optJSONArray("salesReturns")
            if (arr != null) for (i in 0 until arr.length()) {
                val r = arr.optJSONObject(i) ?: continue
                add(
                    SalesReturn(
                        r.optString("id"), r.optString("date"), r.optString("invoiceId"),
                        r.optString("customer"), r.optDouble("total"), r.optDouble("cost"),
                        r.optDouble("cashPart"), r.optString("method", "نقدي")
                    )
                )
            }
        }
        val purchases = mutableListOf<PurchaseItem>().apply {
            val arr = obj.optJSONArray("purchases")
            if (arr != null) for (i in 0 until arr.length()) {
                val p = arr.optJSONObject(i) ?: continue
                val sid = p.optLong("supplierId", -1L)
                val bid = p.optLong("boxId", -1L)
                add(
                    PurchaseItem(
                        id = p.optLong("id"),
                        date = p.optString("date"),
                        ref = p.optString("ref"),
                        itemId = p.optLong("itemId"),
                        wh = p.optLong("wh"),
                        qty = p.optDouble("qty"),
                        cost = p.optDouble("cost"),
                        total = p.optDouble("total"),
                        supplierId = if (sid >= 0) sid else null,
                        boxId = if (bid >= 0) bid else null,
                        invoiceTotal = p.optDouble("invoiceTotal", p.optDouble("total")),
                        paidAmount = p.optDouble("paidAmount", 0.0),
                        dueAmount = p.optDouble("dueAmount", 0.0),
                        expiryDate = p.optString("expiryDate"),
                        remainingQty = p.optDouble("remainingQty", p.optDouble("qty"))
                    )
                )
            }
        }
        val purchaseReturns = mutableListOf<PurchaseReturn>().apply {
            val arr = obj.optJSONArray("purchaseReturns")
            if (arr != null) for (i in 0 until arr.length()) {
                val r = arr.optJSONObject(i) ?: continue
                val its = mutableListOf<PurchaseReturnItem>()
                r.optJSONArray("items")?.let { ia ->
                    for (j in 0 until ia.length()) {
                        val itx = ia.optJSONObject(j) ?: continue
                        its.add(PurchaseReturnItem(itx.optLong("itemId"), itx.optDouble("qty"), itx.optDouble("cost")))
                    }
                }
                add(
                    PurchaseReturn(
                        r.optLong("id", i + 1L), r.optString("date"), r.optString("ref"),
                        r.optString("supplier"), r.optDouble("total"),
                        r.optDouble("debtPart"), r.optDouble("cashPart"), its
                    )
                )
            }
        }
        val transfers = mutableListOf<StockTransfer>().apply {
            val arr = obj.optJSONArray("transfers")
            if (arr != null) for (i in 0 until arr.length()) {
                val t = arr.optJSONObject(i) ?: continue
                add(StockTransfer(t.optString("date"), t.optLong("itemId"), t.optString("itemName"), t.optLong("fromWh"), t.optLong("toWh"), t.optDouble("qty")))
            }
        }
        val movements = mutableListOf<StockMovement>().apply {
            val arr = obj.optJSONArray("movements")
            if (arr != null) for (i in 0 until arr.length()) {
                val m = arr.optJSONObject(i) ?: continue
                add(StockMovement(m.optString("date"), m.optString("type"), m.optLong("itemId"), m.optLong("wh"), m.optDouble("inQty"), m.optDouble("outQty"), m.optString("note")))
            }
        }
        val expiryLosses = mutableListOf<ExpiryLoss>().apply {
            val arr = obj.optJSONArray("expiryLosses")
            if (arr != null) for (i in 0 until arr.length()) {
                val l = arr.optJSONObject(i) ?: continue
                add(ExpiryLoss(l.optLong("id", i + 1L), l.optString("date"), l.optLong("itemId"), l.optString("itemName"), l.optLong("wh"), l.optDouble("qty"), l.optDouble("cost"), l.optDouble("amount"), l.optString("note")))
            }
        }
        val expenseAccounts = mutableListOf<ExpenseAccount>().apply {
            val arr = obj.optJSONArray("expenseAccounts")
            if (arr != null) for (i in 0 until arr.length()) {
                val a = arr.optJSONObject(i) ?: continue
                add(ExpenseAccount(a.optLong("id"), a.optString("name"), a.optString("fixed", "")))
            }
            if (none { it.fixed == "fx" }) add(ExpenseAccount(900001L, "حساب تنقيص من حسابات الرعيه", "fx"))
            if (none { it.fixed == "expired" }) add(ExpenseAccount(900002L, "بضايع انتهت الصلاحية", "expired"))
        }
        val expenseInvoices = mutableListOf<ExpenseInvoice>().apply {
            val arr = obj.optJSONArray("expenseInvoices")
            if (arr != null) for (i in 0 until arr.length()) {
                val inv = arr.optJSONObject(i) ?: continue
                val lines = mutableListOf<ExpenseInvoiceLine>()
                inv.optJSONArray("lines")?.let { la ->
                    for (j in 0 until la.length()) {
                        val l = la.optJSONObject(j) ?: continue
                        lines.add(
                            ExpenseInvoiceLine(
                                l.optLong("accountId"), l.optString("category"),
                                l.optLong("ownerId"), l.optString("ownerName"),
                                l.optString("note"), l.optDouble("amount")
                            )
                        )
                    }
                }
                add(ExpenseInvoice(inv.optString("id"), inv.optString("ref"), inv.optString("date"), inv.optLong("dayId"), inv.optDouble("total"), lines))
            }
        }
        val operatingExpenses = mutableListOf<OperatingExpense>().apply {
            val arr = obj.optJSONArray("operatingExpenses")
            if (arr != null) for (i in 0 until arr.length()) {
                val e = arr.optJSONObject(i) ?: continue
                add(
                    OperatingExpense(
                        id = e.optLong("id", i + 1L),
                        date = e.optString("date"),
                        accountId = e.optLong("accountId", 5L),
                        amount = e.optDouble("amount", 0.0),
                        boxId = e.optLong("boxId", 1L),
                        beneficiary = e.optString("beneficiary"),
                        ref = e.optString("ref"),
                        note = e.optString("note"),
                        category = e.optString("category")
                    )
                )
            }
        }
        val supplierPayments = mutableListOf<SupplierPayment>().apply {
            val arr = obj.optJSONArray("supplierPayments")
            if (arr != null) for (i in 0 until arr.length()) {
                val p = arr.optJSONObject(i) ?: continue
                add(SupplierPayment(p.optLong("id", i + 1L), p.optString("date"), p.optLong("supplierId"), p.optDouble("amount"), p.optLong("boxId"), p.optString("note")))
            }
        }
        val backupHistory = mutableListOf<BackupEntry>().apply {
            val arr = obj.optJSONArray("backupHistory")
            if (arr != null) for (i in 0 until arr.length()) {
                val b = arr.optJSONObject(i) ?: continue
                add(BackupEntry(b.optString("date"), b.optLong("sizeBytes", 0L), b.optString("label")))
            }
        }
        val trashItems = mutableListOf<TrashEntry>().apply {
            val arr = obj.optJSONArray("trashItems")
            if (arr != null) for (i in 0 until arr.length()) {
                val t = arr.optJSONObject(i) ?: continue
                add(TrashEntry(t.optLong("id", i + 1L), t.optString("date"), t.optString("kind"), t.optString("title")))
            }
        }
        return YafaceStore(
            settings = settings,
            currencies = currencies,
            measureUnits = measureUnits,
            dayGroups = dayGroups,
            warehouses = warehouses,
            items = items,
            itemGroups = itemGroups,
            customerFolders = customerFolders,
            supplierFolders = supplierFolders,
            expenseOwnerFolders = expenseOwnerFolders,
            rentOwnerFolders = rentOwnerFolders,
            customers = customers,
            suppliers = suppliers,
            expenseOwners = expenseOwners,
            rentOwners = rentOwners,
            supplierPayments = supplierPayments,
            cashboxes = cashboxes,
            cash = cash,
            sales = sales,
            salesReturns = salesReturns,
            purchases = purchases,
            purchaseReturns = purchaseReturns,
            transfers = transfers,
            movements = movements,
            expiryLosses = expiryLosses,
            expenseAccounts = expenseAccounts,
            expenseInvoices = expenseInvoices,
            operatingExpenses = operatingExpenses,
            backupHistory = backupHistory,
            trashItems = trashItems
        )
    }

    private fun encodeSettings(s: StoreSettings): JSONObject = JSONObject().apply {
        put("store", s.store)
        put("owner", s.owner)
        put("phone", s.phone)
        put("address", s.address)
        put("email", s.email)
        put("profileNote", s.profileNote)
        put("currency", s.currency)
        put("southCurrency", s.southCurrency)
        put("opening", s.opening)
        put("negative", s.negative)
        put("language", s.language)
        put("themeColor", s.themeColor)
        put("frameColor", s.frameColor)
        put("frameShape", s.frameShape)
        put("frameWidth", s.frameWidth)
        put("frameStyle", s.frameStyle)
        put("buttonShape", s.buttonShape)
        put("backgroundEnabled", s.backgroundEnabled)
        put("shadows", s.shadows)
        put("darkMode", s.darkMode)
        put("compactUi", s.compactUi)
        put("fontFamily", s.fontFamily)
        put("fontWeight", s.fontWeight)
        put("waPhone", s.waPhone)
        put("sendInvoiceWhatsApp", s.sendInvoiceWhatsApp)
        put("sendPaymentWhatsApp", s.sendPaymentWhatsApp)
        put("printPaper", s.printPaper)
        put("printOrientation", s.printOrientation)
        put("printFont", s.printFont)
        put("printColor", s.printColor)
        put("printStoreHeader", s.printStoreHeader)
        put("printDate", s.printDate)
        put("printTime", s.printTime)
        put("printAccountNote", s.printAccountNote)
        put("privateAccountsEnabled", s.privateAccountsEnabled)
        put("privateAccountsPrint", s.privateAccountsPrint)
        put("privateAccountsWhatsApp", s.privateAccountsWhatsApp)
        put("appLockEnabled", s.appLockEnabled)
        put("fingerprintEnabled", s.fingerprintEnabled)
        put("appPin", s.appPin)
        put("cameraPermission", s.cameraPermission)
        put("notificationsPermission", s.notificationsPermission)
        put("storagePermission", s.storagePermission)
        put("aiEnabled", s.aiEnabled)
        put("lowStockAlerts", s.lowStockAlerts)
        put("expiryAlerts", s.expiryAlerts)
        put("profitAlerts", s.profitAlerts)
        put("gdriveConnected", s.gdriveConnected)
        put("gdriveEmail", s.gdriveEmail)
        put("gdriveDataEnabled", s.gdriveDataEnabled)
        put("gdriveSchedule", s.gdriveSchedule)
        put("gdriveImagesEnabled", s.gdriveImagesEnabled)
        put("gdriveImagesSchedule", s.gdriveImagesSchedule)
        put("gdriveWifiOnly", s.gdriveWifiOnly)
        put("gdriveBackupOnExit", s.gdriveBackupOnExit)
        put("youtubeUrl", s.youtubeUrl)
        put("termsText", s.termsText)
        put("privacyText", s.privacyText)
        put("contactPhone", s.contactPhone)
        put("contactEmail", s.contactEmail)
        put("supportPhone", s.supportPhone)
        put("activated", s.activated)
        put("activationCode", s.activationCode)
        put("deviceId", s.deviceId)
    }

    private fun decodeSettings(o: JSONObject): StoreSettings = StoreSettings(
        store = o.optString("store", "متجر اليافعي"),
        owner = o.optString("owner"),
        phone = o.optString("phone"),
        address = o.optString("address"),
        email = o.optString("email"),
        profileNote = o.optString("profileNote"),
        currency = o.optString("currency", "ريال يمني"),
        southCurrency = o.optString("southCurrency"),
        opening = o.optBoolean("opening", true),
        negative = o.optBoolean("negative", false),
        language = o.optString("language", "ar"),
        themeColor = o.optString("themeColor", "#07549B"),
        frameColor = o.optString("frameColor", "#D8C27D"),
        frameShape = o.optString("frameShape", "rounded"),
        frameWidth = o.optString("frameWidth", "thin"),
        frameStyle = o.optString("frameStyle", "solid"),
        buttonShape = o.optString("buttonShape", "classic"),
        backgroundEnabled = o.optBoolean("backgroundEnabled", false),
        shadows = o.optBoolean("shadows", true),
        darkMode = o.optBoolean("darkMode", false),
        compactUi = o.optBoolean("compactUi", false),
        fontFamily = o.optString("fontFamily", "cairo"),
        fontWeight = o.optString("fontWeight", "normal"),
        waPhone = o.optString("waPhone"),
        sendInvoiceWhatsApp = o.optBoolean("sendInvoiceWhatsApp", true),
        sendPaymentWhatsApp = o.optBoolean("sendPaymentWhatsApp", true),
        printPaper = o.optString("printPaper", "A4"),
        printOrientation = o.optString("printOrientation", "portrait"),
        printFont = o.optString("printFont", "normal"),
        printColor = o.optString("printColor", "#111111"),
        printStoreHeader = o.optBoolean("printStoreHeader", true),
        printDate = o.optBoolean("printDate", true),
        printTime = o.optBoolean("printTime", true),
        printAccountNote = o.optBoolean("printAccountNote", true),
        privateAccountsEnabled = o.optBoolean("privateAccountsEnabled", false),
        privateAccountsPrint = o.optBoolean("privateAccountsPrint", true),
        privateAccountsWhatsApp = o.optBoolean("privateAccountsWhatsApp", true),
        appLockEnabled = o.optBoolean("appLockEnabled", false),
        fingerprintEnabled = o.optBoolean("fingerprintEnabled", false),
        appPin = o.optString("appPin"),
        cameraPermission = o.optBoolean("cameraPermission", true),
        notificationsPermission = o.optBoolean("notificationsPermission", true),
        storagePermission = o.optBoolean("storagePermission", true),
        aiEnabled = o.optBoolean("aiEnabled", false),
        lowStockAlerts = o.optBoolean("lowStockAlerts", true),
        expiryAlerts = o.optBoolean("expiryAlerts", true),
        profitAlerts = o.optBoolean("profitAlerts", true),
        gdriveConnected = o.optBoolean("gdriveConnected", false),
        gdriveEmail = o.optString("gdriveEmail"),
        gdriveDataEnabled = o.optBoolean("gdriveDataEnabled", false),
        gdriveSchedule = o.optString("gdriveSchedule", "24h"),
        gdriveImagesEnabled = o.optBoolean("gdriveImagesEnabled", false),
        gdriveImagesSchedule = o.optString("gdriveImagesSchedule", "daily"),
        gdriveWifiOnly = o.optBoolean("gdriveWifiOnly", true),
        gdriveBackupOnExit = o.optBoolean("gdriveBackupOnExit", false),
        youtubeUrl = o.optString("youtubeUrl"),
        termsText = o.optString("termsText", "استخدام التطبيق مسؤولية المستخدم، ويُنصح بأخذ نسخ احتياطية دورية."),
        privacyText = o.optString("privacyText", "تُحفظ بيانات التطبيق محلياً على جهاز المستخدم ما لم يشاركها بنفسه."),
        contactPhone = o.optString("contactPhone"),
        contactEmail = o.optString("contactEmail"),
        supportPhone = o.optString("supportPhone", "967773544574"),
        activated = o.optBoolean("activated", false),
        activationCode = o.optString("activationCode"),
        deviceId = o.optString("deviceId")
    )

    private fun encodeFolders(list: List<Folder>): JSONArray = JSONArray().apply {
        list.forEach { put(JSONObject().put("id", it.id).put("name", it.name)) }
    }

    private fun decodeFolders(arr: JSONArray?, defaultId: String, defaultName: String): MutableList<Folder> =
        mutableListOf<Folder>().apply {
            if (arr != null) for (i in 0 until arr.length()) {
                val f = arr.optJSONObject(i) ?: continue
                val id = f.optString("id").trim()
                val name = f.optString("name").trim()
                if (id.isNotEmpty() || name.isNotEmpty()) {
                    add(Folder(id, name))
                }
            }
        }

    private fun encodeAccounts(list: List<Account>): JSONArray = JSONArray().apply {
        list.forEach { a ->
            put(JSONObject().apply {
                put("id", a.id)
                put("name", a.name)
                put("phone", a.phone)
                put("balance", a.balance)
                put("folderId", a.folderId)
                put("creditLimit", a.creditLimit)
                put("messageMethod", a.messageMethod)
                put("messageTiming", a.messageTiming)
                put("verifiedAt", a.verifiedAt)
                put("transactions", JSONArray().apply {
                    a.transactions.forEach { t ->
                        put(JSONObject().apply {
                            put("id", t.id)
                            put("date", t.date)
                            put("type", t.type)
                            put("note", t.note)
                            put("debit", t.debit)
                            put("credit", t.credit)
                            put("balance", t.balance)
                            put("ref", t.ref)
                            put("groupId", t.groupId)
                            put("field", t.field)
                            put("kind", t.kind)
                            if (!t.receipt.isNullOrBlank()) put("receipt", t.receipt)
                        })
                    }
                })
                put("transfers", JSONObject().apply {
                    a.transfers.forEach { (k, v) ->
                        put(
                            k,
                            JSONObject()
                                .put("oldPrice", v.oldPrice)
                                .put("newPrice", v.newPrice)
                                .put("rentShip", v.rentShip)
                                .put("rentRada", v.rentRada)
                                .put("weeklySale", v.weeklySale)
                        )
                    }
                })
                put("dayInvoices", JSONArray().apply {
                    a.dayInvoices.forEach { d ->
                        put(
                            JSONObject()
                                .put("date", d.date)
                                .put("qty", d.qty)
                                .put("buy", d.buy)
                                .put("exp", d.exp)
                        )
                    }
                })
                put("postedBranch", JSONObject().apply {
                    a.postedBranch.forEach { (k, v) -> put(k, v) }
                })
            })
        }
    }

    private fun decodeAccounts(arr: JSONArray?, defaultFolderId: String): MutableList<Account> =
        mutableListOf<Account>().apply {
            if (arr != null) for (i in 0 until arr.length()) {
                val a = arr.optJSONObject(i) ?: continue
                val txns = mutableListOf<AccountTxn>()
                a.optJSONArray("transactions")?.let { ta ->
                    for (j in 0 until ta.length()) {
                        val t = ta.optJSONObject(j) ?: continue
                        txns.add(
                            AccountTxn(
                                id = t.optString("id"),
                                date = t.optString("date"),
                                type = t.optString("type"),
                                note = t.optString("note"),
                                debit = t.optDouble("debit", 0.0),
                                credit = t.optDouble("credit", 0.0),
                                balance = t.optDouble("balance", 0.0),
                                ref = t.optString("ref"),
                                groupId = t.optString("groupId"),
                                field = t.optString("field"),
                                kind = t.optString("kind"),
                                receipt = if (t.has("receipt")) t.optString("receipt").takeIf { it.isNotBlank() } else null
                            )
                        )
                    }
                }
                val transfers = mutableMapOf<String, BranchTransfer>()
                a.optJSONObject("transfers")?.let { tr ->
                    val keys = tr.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val v = tr.optJSONObject(k) ?: continue
                        transfers[k] = BranchTransfer(
                            oldPrice = v.optDouble("oldPrice", 0.0),
                            newPrice = v.optDouble("newPrice", 0.0),
                            rentShip = v.optDouble("rentShip", 0.0),
                            rentRada = v.optDouble("rentRada", 0.0),
                            weeklySale = v.optDouble("weeklySale", 0.0)
                        )
                    }
                }
                val dayInvoices = mutableListOf<DayInvoice>()
                a.optJSONArray("dayInvoices")?.let { da ->
                    for (j in 0 until da.length()) {
                        val d = da.optJSONObject(j) ?: continue
                        dayInvoices.add(
                            DayInvoice(
                                date = d.optString("date"),
                                qty = d.optDouble("qty", 0.0),
                                buy = d.optDouble("buy", 0.0),
                                exp = d.optDouble("exp", 0.0)
                            )
                        )
                    }
                }
                val postedBranch = mutableMapOf<String, Boolean>()
                a.optJSONObject("postedBranch")?.let { pb ->
                    val keys = pb.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        postedBranch[k] = pb.optBoolean(k, false)
                    }
                }
                add(
                    Account(
                        id = a.optLong("id"),
                        name = a.optString("name"),
                        phone = a.optString("phone"),
                        balance = a.optDouble("balance", 0.0),
                        folderId = a.optString("folderId", defaultFolderId),
                        creditLimit = a.optDouble("creditLimit", 0.0),
                        messageMethod = a.optString("messageMethod", "whatsapp"),
                        messageTiming = a.optString("messageTiming", "confirm"),
                        verifiedAt = a.optString("verifiedAt", ""),
                        transactions = txns,
                        transfers = transfers,
                        dayInvoices = dayInvoices,
                        postedBranch = postedBranch
                    )
                )
            }
        }
}
