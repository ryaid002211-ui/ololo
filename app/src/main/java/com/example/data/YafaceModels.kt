package com.example.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.round

fun String.toEnglishDigits(): String {
    if (isEmpty()) return this
    var changed = false
    for (ch in this) {
        if (ch in '\u0660'..'\u0669' || ch in '\u06F0'..'\u06F9' || ch == '\u066B') {
            changed = true
            break
        }
    }
    if (!changed) return this
    val sb = StringBuilder(length)
    for (ch in this) {
        sb.append(
            when (ch) {
                in '\u0660'..'\u0669' -> ('0' + (ch - '\u0660'))
                in '\u06F0'..'\u06F9' -> ('0' + (ch - '\u06F0'))
                '\u066B' -> '.'
                else -> ch
            }
        )
    }
    return sb.toString()
}

fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

fun nowLabel(): String = SimpleDateFormat("yyyy-MM-dd، HH:mm", Locale.US).format(Date())

fun round2(value: Double): Double = round(value * 100.0) / 100.0

fun defaultMeasureUnits(): MutableList<String> = mutableListOf(
    "حبة", "كرتون", "كيلو", "جرام", "لتر", "علبة", "كيس", "قطعة", "متر"
)

fun createSeedStore(): YafaceStore = YafaceStore(
    settings = StoreSettings(),
    currencies = mutableListOf(CurrencyItem("ريال يمني", 1.0)),
    measureUnits = defaultMeasureUnits(),
    dayGroups = mutableListOf(),
    warehouses = mutableListOf(),
    items = mutableListOf(),
    itemGroups = mutableListOf(),
    customerFolders = mutableListOf(Folder("cus-general", "العملاء")),
    supplierFolders = mutableListOf(Folder("sup-general", "الموردون")),
    expenseOwnerFolders = mutableListOf(Folder("eo-general", "العمال والمواد")),
    rentOwnerFolders = mutableListOf(Folder("ro-general", "اجارات الخرج")),
    customers = mutableListOf(),
    suppliers = mutableListOf(),
    expenseOwners = mutableListOf(),
    rentOwners = mutableListOf(),
    cashboxes = mutableListOf(
        Cashbox(id = 1L, name = "الصندوق الرئيسي", opening = 0.0, scope = "main"),
        Cashbox(id = 2L, name = "صندوق الجنوب الرئيسي", opening = 0.0, scope = "south")
    ),
    expenseAccounts = mutableListOf()
)

data class StoreSettings(
    var store: String = "متجري",
    var owner: String = "المالك",
    var phone: String = "",
    var address: String = "",
    var email: String = "",
    var profileNote: String = "",
    var currency: String = "ريال يمني",
    var southCurrency: String = "ريال سعودي",
    var opening: Boolean = true,
    var negative: Boolean = true,
    var language: String = "ar",
    var themeColor: String = "emerald",
    var frameColor: String = "",
    var frameShape: String = "rounded",
    var frameWidth: String = "normal",
    var frameStyle: String = "solid",
    var buttonShape: String = "rounded",
    var backgroundEnabled: Boolean = true,
    var shadows: Boolean = true,
    var darkMode: Boolean = false,
    var compactUi: Boolean = false,
    var fontFamily: String = "Cairo",
    var fontWeight: String = "Normal",
    var waPhone: String = "",
    var sendInvoiceWhatsApp: Boolean = false,
    var sendPaymentWhatsApp: Boolean = false,
    var printPaper: String = "80mm",
    var printOrientation: String = "portrait",
    var printFont: String = "medium",
    var printColor: String = "black",
    var printStoreHeader: Boolean = true,
    var printDate: Boolean = true,
    var printTime: Boolean = true,
    var printAccountNote: Boolean = true,
    var privateAccountsEnabled: Boolean = false,
    var privateAccountsPrint: Boolean = false,
    var privateAccountsWhatsApp: Boolean = false,
    var appLockEnabled: Boolean = false,
    var fingerprintEnabled: Boolean = false,
    var appPin: String = "",
    var cameraPermission: Boolean = false,
    var notificationsPermission: Boolean = false,
    var storagePermission: Boolean = false,
    var aiEnabled: Boolean = false,
    var lowStockAlerts: Boolean = true,
    var expiryAlerts: Boolean = true,
    var profitAlerts: Boolean = true,
    var gdriveConnected: Boolean = false,
    var gdriveEmail: String = "",
    var gdriveDataEnabled: Boolean = false,
    var gdriveSchedule: String = "daily",
    var gdriveImagesEnabled: Boolean = false,
    var gdriveImagesSchedule: String = "weekly",
    var gdriveWifiOnly: Boolean = true,
    var gdriveBackupOnExit: Boolean = false,
    var youtubeUrl: String = "",
    var termsText: String = "",
    var privacyText: String = "",
    var contactPhone: String = "",
    var contactEmail: String = "",
    var supportPhone: String = "",
    var activated: Boolean = true,
    var activationCode: String = "",
    var deviceId: String = ""
)

data class CurrencyItem(
    var name: String,
    var rate: Double
)

data class DayGroup(
    var id: String,
    var name: String,
    var start: String,
    var end: String,
    var accountIds: MutableList<String> = mutableListOf()
)

data class WarehouseDay(
    var id: Long,
    var name: String,
    var date: String,
    var location: String,
    var groupId: String
)

data class StoreItem(
    var id: Long,
    var name: String,
    var barcode: String,
    var category: String,
    var unit: String,
    var cost: Double,
    var margin: Double,
    var price: Double,
    var min: Double,
    var stock: MutableMap<Long, Double> = mutableMapOf()
)

data class ItemGroup(
    var id: Long,
    var name: String,
    var unit: String
)

data class Folder(
    var id: String,
    var name: String
)

data class DayInvoice(
    var date: String,
    var qty: Double,
    var buy: Double,
    var exp: Double
)

data class BranchTransfer(
    var oldPrice: Double = 0.0,
    var newPrice: Double = 0.0,
    var rentShip: Double = 0.0,
    var rentRada: Double = 0.0,
    var weeklySale: Double = 0.0
)

data class Account(
    var id: Long,
    var name: String,
    var phone: String = "",
    var balance: Double = 0.0,
    var folderId: String = "",
    var creditLimit: Double = 0.0,
    var messageMethod: String = "whatsapp",
    var messageTiming: String = "manual",
    var verifiedAt: String = "",
    var transactions: MutableList<AccountTxn> = mutableListOf(),
    var transfers: MutableMap<String, BranchTransfer> = mutableMapOf(),
    var dayInvoices: MutableMap<String, DayInvoice> = mutableMapOf(),
    var postedBranch: MutableMap<String, Boolean> = mutableMapOf()
)

data class AccountTxn(
    var id: String,
    var date: String,
    var type: String,
    var note: String,
    var debit: Double,
    var credit: Double,
    var balance: Double,
    var ref: String = "",
    var groupId: String = "",
    var field: String = "",
    var kind: String = "",
    var receipt: String? = null
)

data class Cashbox(
    var id: Long,
    var name: String,
    var opening: Double = 0.0,
    var scope: String = "main"
)

data class ExpenseAccount(
    var id: Long,
    var name: String,
    var fixed: String = ""
)

data class CashTransaction(
    var date: String,
    var type: String,
    var ref: String,
    var amount: Double,
    var boxId: Long,
    var currency: String,
    var units: Double? = null,
    var rate: Double? = null,
    var cost: Double? = null,
    var invoiceId: String? = null,
    var vid: String? = null,
    var receipt: String? = null
)

data class SaleInvoice(
    var id: String,
    var date: String,
    var key: String,
    var customerId: Long,
    var customer: String,
    var warehouse: Long,
    var subtotal: Double,
    var discount: Double,
    var total: Double,
    var paid: Double,
    var due: Double,
    var cost: Double,
    var profit: Double,
    var paidCurrency: String,
    var paidUnits: Double,
    var paidRate: Double,
    var status: String,
    var items: MutableList<SaleLine> = mutableListOf()
)

data class SaleLine(
    var itemId: Long,
    var name: String,
    var qty: Double,
    var price: Double,
    var cost: Double,
    var total: Double,
    var lotAllocations: MutableList<LotAllocation> = mutableListOf()
)

data class LotAllocation(
    var purchaseId: Long,
    var qty: Double
)

data class SalesReturn(
    var id: String,
    var date: String,
    var invoiceId: String,
    var customer: String,
    var total: Double,
    var cost: Double,
    var cashPart: Double,
    var method: String
)

data class PurchaseItem(
    var id: Long = 0L,
    var date: String = "",
    var ref: String = "",
    var itemId: Long = 0L,
    var wh: Long = 0L,
    var qty: Double = 0.0,
    var cost: Double = 0.0,
    var total: Double = 0.0,
    var supplierId: Long? = null,
    var boxId: Long? = null,
    var invoiceTotal: Double = 0.0,
    var paidAmount: Double = 0.0,
    var dueAmount: Double = 0.0,
    var expiryDate: String = "",
    var remainingQty: Double = 0.0
)

typealias PurchaseInvoice = PurchaseItem

data class PurchaseReturn(
    var id: Long,
    var date: String,
    var ref: String,
    var supplier: String,
    var total: Double,
    var debtPart: Double,
    var cashPart: Double,
    var items: MutableList<PurchaseReturnItem> = mutableListOf()
)

data class PurchaseReturnItem(
    var itemId: Long,
    var qty: Double,
    var cost: Double
)

data class StockTransfer(
    var date: String = "",
    var itemId: Long = 0L,
    var itemName: String = "",
    var fromWh: Long = 0L,
    var toWh: Long = 0L,
    var qty: Double = 0.0
)

typealias CashTransfer = StockTransfer

data class StockMovement(
    var date: String,
    var type: String,
    var itemId: Long,
    var wh: Long,
    var inQty: Double,
    var outQty: Double,
    var note: String
)

data class ExpiryLoss(
    var id: Long,
    var date: String,
    var itemId: Long,
    var itemName: String,
    var wh: Long,
    var qty: Double,
    var cost: Double,
    var amount: Double,
    var note: String
)

data class TrashEntry(
    var id: Long = 0L,
    var date: String = "",
    var kind: String = "",
    var title: String = ""
)

typealias TrashItem = TrashEntry

data class BackupEntry(
    var date: String,
    var sizeBytes: Long,
    var label: String
)

data class SupplierPayment(
    var id: Long,
    var date: String,
    var supplierId: Long,
    var amount: Double,
    var boxId: Long,
    var note: String
)

data class ExpenseInvoice(
    var id: String,
    var ref: String,
    var date: String,
    var dayId: Long,
    var total: Double,
    var lines: MutableList<ExpenseInvoiceLine> = mutableListOf()
)

data class ExpenseInvoiceLine(
    var accountId: Long,
    var category: String,
    var ownerId: Long,
    var ownerName: String,
    var note: String,
    var amount: Double
)

data class OperatingExpense(
    var id: Long,
    var date: String,
    var accountId: Long,
    var amount: Double,
    var boxId: Long,
    var beneficiary: String,
    var ref: String,
    var note: String,
    var category: String = ""
)

data class YafaceStore(
    var settings: StoreSettings = StoreSettings(),
    var currencies: MutableList<CurrencyItem> = mutableListOf(CurrencyItem("ريال يمني", 1.0)),
    var measureUnits: MutableList<String> = defaultMeasureUnits(),
    var dayGroups: MutableList<DayGroup> = mutableListOf(),
    var warehouses: MutableList<WarehouseDay> = mutableListOf(),
    var items: MutableList<StoreItem> = mutableListOf(),
    var itemGroups: MutableList<ItemGroup> = mutableListOf(),
    var customerFolders: MutableList<Folder> = mutableListOf(),
    var supplierFolders: MutableList<Folder> = mutableListOf(),
    var expenseOwnerFolders: MutableList<Folder> = mutableListOf(),
    var rentOwnerFolders: MutableList<Folder> = mutableListOf(),
    var customers: MutableList<Account> = mutableListOf(),
    var suppliers: MutableList<Account> = mutableListOf(),
    var expenseOwners: MutableList<Account> = mutableListOf(),
    var rentOwners: MutableList<Account> = mutableListOf(),
    var supplierPayments: MutableList<SupplierPayment> = mutableListOf(),
    var cashboxes: MutableList<Cashbox> = mutableListOf(),
    var expenseAccounts: MutableList<ExpenseAccount> = mutableListOf(),
    var purchases: MutableList<PurchaseItem> = mutableListOf(),
    var purchaseReturns: MutableList<PurchaseReturn> = mutableListOf(),
    var sales: MutableList<SaleInvoice> = mutableListOf(),
    var salesReturns: MutableList<SalesReturn> = mutableListOf(),
    var cash: MutableList<CashTransaction> = mutableListOf(),
    var transfers: MutableList<StockTransfer> = mutableListOf(),
    var exchangeOps: MutableList<ExchangeOperation> = mutableListOf(),
    var expenseInvoices: MutableList<ExpenseInvoice> = mutableListOf(),
    var operatingExpenses: MutableList<OperatingExpense> = mutableListOf(),
    var trashItems: MutableList<TrashEntry> = mutableListOf(),
    var backupHistory: MutableList<BackupEntry> = mutableListOf(),
    var movements: MutableList<StockMovement> = mutableListOf(),
    var expiryLosses: MutableList<ExpiryLoss> = mutableListOf()
)

data class ExchangeOperation(
    var id: Long,
    var date: String,
    var fromCurrency: String,
    var toCurrency: String,
    var fromAmount: Double,
    var toAmount: Double,
    var rate: Double
)
