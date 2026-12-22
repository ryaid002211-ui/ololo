package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.StoreRepository
import com.example.data.toEnglishDigits
import com.example.ui.ThemedQatLogo
import com.example.ui.screens.*
import com.example.ui.theme.*
import kotlinx.coroutines.delay

private val PAGE_TITLES = mapOf(
    "dashboard" to "الرئيسية",
    "pos" to "موزع القات",
    "purchases" to "الشرائ من الرعيه",
    "expenseInvoice" to "تقسيم الخرج قديم",
    "expenseAccountsPage" to "فواتير المصروفات",
    "customers" to "حسابات البياعين",
    "suppliers" to "حسابات الموردين",
    "expenseOwners" to "حسابات المصروفات للعمال والمواد",
    "rentAccounts" to "حسابات الاجارات جديد",
    "accountsHub" to "حسابات الموردين / والمصروفات",
    "cashboxes" to "الصرافين شمال",
    "cashboxesSouth" to "الصرافين جنوب",
    "warehouses" to "الايام",
    "items" to "اسم الشروات",
    "transfers" to "تحويلات بين الايام",
    "reports" to "تقارير الأرباح",
    "activity" to "ملخص النشاط",
    "fxAccounts" to "حساب تنقيص من حسابات الرعيه",
    "sales" to "المبيعات والمرتجعات",
    "annualInventory" to "الجرد السنوي",
    "movement" to "حركة المخزون"
)

private val FOCUS_HEADER_PAGES = setOf(
    "customers", "suppliers", "expenseOwners", "rentAccounts", "cashboxes", "cashboxesSouth"
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        java.util.Locale.setDefault(java.util.Locale.Category.FORMAT, java.util.Locale.US)
        StoreRepository.init(applicationContext)
        enableEdgeToEdge()
        setContent {
            val store by StoreRepository.store.collectAsState()
            val toastMsg by StoreRepository.toast.collectAsState()

            MyApplicationTheme(
                darkTheme = store.settings.darkMode,
                primaryHex = store.settings.themeColor,
                frameShape = store.settings.frameShape,
                language = store.settings.language,
                fontFamily = store.settings.fontFamily,
                fontWeight = store.settings.fontWeight
            ) {
                var showSplash by remember { mutableStateOf(true) }
                var unlocked by remember {
                    mutableStateOf(!store.settings.appLockEnabled || store.settings.appPin.isBlank())
                }

                LaunchedEffect(toastMsg) {
                    if (toastMsg != null) {
                        delay(2400)
                        StoreRepository.clearToast()
                    }
                }

                androidx.compose.animation.Crossfade(
                    targetState = showSplash,
                    animationSpec = androidx.compose.animation.core.tween(450),
                    label = "splash_transition"
                ) { isSplash ->
                    if (isSplash) {
                        SplashScreen(onFinished = { showSplash = false })
                    } else if (!unlocked) {
                        AppLockGate(
                            expectedPin = store.settings.appPin,
                            onUnlocked = { unlocked = true }
                        )
                    } else {
                        YafaceAppShell(toastMsg = toastMsg)
                    }
                }
            }
        }
    }
}

@Composable
private fun AppLockGate(expectedPin: String, onUnlocked: () -> Unit) {
    var input by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(themeHeaderBrush())
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 360.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 12.dp
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("🔒", fontSize = 40.sp)
                Text("الإداري الشامل برو", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)
                Text("أدخل رمز القفل للمتابعة", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it.toEnglishDigits(); error = false },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    label = { Text("رمز القفل") },
                    isError = error,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error) {
                    Text("رمز القفل غير صحيح", color = RedDanger, fontSize = 12.sp)
                }
                Button(
                    onClick = {
                        if (input == expectedPin) onUnlocked() else error = true
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("دخول", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun YafaceAppShell(toastMsg: String?) {
    var currentPage by remember { mutableStateOf("dashboard") }
    var navOpen by remember { mutableStateOf(false) }
    var settingsDrawerOpen by remember { mutableStateOf(false) }
    var settingsPageKey by remember { mutableStateOf<String?>(null) }

    // Global modal dialogs
    var remitRequest by remember { mutableStateOf<Pair<String, Long?>?>(null) }
    var xferRequest by remember { mutableStateOf<Pair<Boolean, Long?>>(false to null) }
    var exchangeRequest by remember { mutableStateOf<Pair<Boolean, Long?>>(false to null) }
    var transferBetweenRequest by remember { mutableStateOf<Pair<Boolean, String?>>(false to null) }
    var showHomeSearch by remember { mutableStateOf(false) }
    var showHomeNotifications by remember { mutableStateOf(false) }
    var showHomeQuickAdd by remember { mutableStateOf(false) }

    val store by StoreRepository.store.collectAsState()
    val homeAlertCount = remember(store) { computeHomeAlerts(store).size }

    val navigate: (String) -> Unit = { route ->
        currentPage = route
        navOpen = false
    }

    if (navOpen) {
        BackHandler { navOpen = false }
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Custom royal-blue Home top bar matching user screenshot on dashboard
            if (currentPage == "dashboard") {
                HomeTopBar(
                    alertCount = homeAlertCount,
                    onOpenMenu = { navOpen = !navOpen },
                    onOpenSearch = { showHomeSearch = true },
                    onOpenNotifications = { showHomeNotifications = true },
                    onOpenExchange = { exchangeRequest = true to null },
                    onOpenQuickAdd = { showHomeQuickAdd = true }
                )
            } else if (currentPage !in FOCUS_HEADER_PAGES) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(themeHeaderBrush())
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (currentPage != "dashboard") {
                        IconButton(
                            onClick = { navigate("dashboard") },
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.14f))
                                .testTag("back_to_home_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "الرجوع للرئيسية",
                                tint = Color.White
                            )
                        }
                    } else {
                        IconButton(
                            onClick = { navOpen = !navOpen },
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.14f))
                                .testTag("open_nav_button")
                        ) {
                            Icon(Icons.Default.Menu, contentDescription = "فتح القائمة", tint = Color.White)
                        }
                    }
                    Surface(
                        modifier = Modifier.size(40.dp),
                        shape = RoundedCornerShape(11.dp),
                        color = MaterialTheme.colorScheme.primary.darken(0.60f),
                        border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.45f))
                    ) {
                        ThemedQatLogo(
                            contentDescription = "شعار التطبيق",
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = PAGE_TITLES[currentPage] ?: "الرئيسية",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "إدارة التحويلات للقات شمال وجنوب",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Main content area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                when (currentPage) {
                    "dashboard" -> HomeScreen(
                        onNavigate = navigate,
                        onOpenRemit = { kind -> remitRequest = kind to null },
                        onOpenXfer = { xferRequest = true to null }
                    )
                    "pos" -> PosScreen(
                        onNavigateCashboxes = { navigate("cashboxes") },
                        onBack = { navigate("dashboard") }
                    )
                    "purchases" -> PurchasesScreen(onBack = { navigate("dashboard") })
                    "expenseInvoice" -> ExpenseInvoiceScreen(onBack = { navigate("dashboard") })
                    "expenseAccountsPage" -> ExpensesScreen(
                        onOpenExpenseInvoice = { navigate("expenseInvoice") },
                        onBack = { navigate("dashboard") }
                    )
                    "accountsHub" -> AccountsHubScreen(
                        onOpenSuppliers = { navigate("suppliers") },
                        onOpenExpenseOwners = { navigate("expenseOwners") },
                        onBack = { navigate("dashboard") }
                    )
                    "customers" -> AccountsScreen(
                        kind = "customer",
                        onOpenRemit = { kind -> remitRequest = kind to null },
                        onOpenTransferBetween = { key -> transferBetweenRequest = true to key },
                        onBack = { navigate("dashboard") }
                    )
                    "suppliers" -> AccountsScreen(
                        kind = "supplier",
                        onOpenRemit = { kind -> remitRequest = kind to null },
                        onOpenTransferBetween = { key -> transferBetweenRequest = true to key },
                        onBack = { navigate("accountsHub") }
                    )
                    "expenseOwners" -> AccountsScreen(
                        kind = "expenseOwner",
                        onOpenRemit = { kind -> remitRequest = kind to null },
                        onOpenTransferBetween = { key -> transferBetweenRequest = true to key },
                        onBack = { navigate("accountsHub") }
                    )
                    "rentAccounts" -> AccountsScreen(
                        kind = "rentOwner",
                        onOpenRemit = { kind -> remitRequest = kind to null },
                        onOpenTransferBetween = { key -> transferBetweenRequest = true to key },
                        onBack = { navigate("dashboard") }
                    )
                    "cashboxes" -> CashboxesScreen(
                        scope = "main",
                        onOpenRemit = { kind, boxId -> remitRequest = kind to boxId },
                        onOpenXfer = { boxId -> xferRequest = true to boxId },
                        onOpenExchange = { boxId -> exchangeRequest = true to boxId },
                        onOpenTransferBetween = { key -> transferBetweenRequest = true to key },
                        onBack = { navigate("dashboard") }
                    )
                    "cashboxesSouth" -> CashboxesScreen(
                        scope = "south",
                        onOpenRemit = { kind, boxId -> remitRequest = kind to boxId },
                        onOpenXfer = { boxId -> xferRequest = true to boxId },
                        onOpenExchange = { boxId -> exchangeRequest = true to boxId },
                        onOpenTransferBetween = { key -> transferBetweenRequest = true to key },
                        onBack = { navigate("dashboard") }
                    )
                    "warehouses" -> WarehousesScreen(onBack = { navigate("dashboard") })
                    "items" -> ItemsScreen(onBack = { navigate("dashboard") })
                    "transfers" -> TransfersScreen(onBack = { navigate("dashboard") })
                    "reports" -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("قريباً", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    "activity" -> ActivityScreen(onBack = { navigate("dashboard") })
                    "fxAccounts" -> FxAccountsScreen(onBack = { navigate("dashboard") })
                    "sales" -> SalesScreen(onBack = { navigate("dashboard") })
                    "annualInventory" -> AnnualInventoryScreen(onBack = { navigate("dashboard") })
                    "movement" -> MovementScreen(onBack = { navigate("dashboard") })
                    else -> HomeScreen(
                        onNavigate = navigate,
                        onOpenRemit = { kind -> remitRequest = kind to null },
                        onOpenXfer = { xferRequest = true to null }
                    )
                }
            }
        }

        // White Side Navigation Drawer with framed pill items matching SettingsDrawerSheet
        if (navOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x6B0A0F1E))
                    .clickable { navOpen = false }
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth(0.86f)
                        .widthIn(max = 360.dp)
                        .fillMaxHeight()
                        .align(Alignment.CenterStart)
                        .clickable(enabled = false) {}
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures { _, dragAmount ->
                                if (dragAmount < -15) navOpen = false
                            }
                        },
                    shape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 16.dp
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Header unified with active app theme
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(themeHeaderBrush())
                                .statusBarsPadding()
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "القائمة الجانبية",
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 19.sp
                                )
                                Text(
                                    text = "إدارة التحويلات للقات شمال وجنوب",
                                    color = Color.White.copy(alpha = 0.85f),
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            IconButton(
                                onClick = { navOpen = false },
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.16f))
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "إغلاق",
                                    tint = Color.White
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .navigationBarsPadding()
                                .verticalScroll(rememberScrollState())
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val navItems = listOf(
                                Triple("dashboard", "🏠", "الرئيسية"),
                                Triple("warehouses", "📆", "الايام"),
                                Triple("reports", "📊", "تقارير الأرباح"),
                                Triple("items", "📦", "اسم الشروات"),
                                Triple("transfers", "🔄", "تحويلات بين الايام"),
                                Triple("fxAccounts", "💱", "حساب تنقيص من حسابات الرعيه"),
                                Triple("expenseAccountsPage", "💵", "فواتير المصروفات"),
                                Triple("privateAccountsDrawer", "👥", "الحسابات الخصوصية"),
                                Triple("dailySellers", "📋", "تفصيل البياعين اليومي")
                            )
                            navItems.forEach { (route, icon, label) ->
                                val active = currentPage == route
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (route == "reports") {
                                                navOpen = false
                                                StoreRepository.showToast("قريباً — تقارير الأرباح")
                                            } else if (route == "privateAccountsDrawer" || route == "dailySellers") {
                                                navOpen = false
                                                StoreRepository.showToast("قريباً — $label")
                                            } else {
                                                navigate(route)
                                            }
                                        },
                                    shape = RoundedCornerShape(30.dp),
                                    color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        if (active) 1.5.dp else 1.dp,
                                        if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    shadowElevation = if (active) 3.dp else 2.dp
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(13.dp))
                                                .background(
                                                    if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                                    else MaterialTheme.colorScheme.primaryContainer
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(icon, fontSize = 19.sp)
                                        }
                                        Text(
                                            text = label,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            Icons.Default.ChevronLeft,
                                            contentDescription = null,
                                            tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                            Spacer(Modifier.height(4.dp))
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        navOpen = false
                                        settingsDrawerOpen = true
                                    }
                                    .testTag("open_settings_drawer"),
                                shape = RoundedCornerShape(30.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                shadowElevation = 2.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(13.dp))
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("⚙️", fontSize = 19.sp)
                                    }
                                    Text(
                                        text = "الإعدادات",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        Icons.Default.ChevronLeft,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Crimson Settings Drawer
        if (settingsDrawerOpen) {
            SettingsDrawerSheet(
                onSelectPage = { key ->
                    settingsDrawerOpen = false
                    settingsPageKey = key
                },
                onClose = { settingsDrawerOpen = false }
            )
        }

        // Settings Sub-page Full Overlay
        settingsPageKey?.let { key ->
            SettingsSubPageScreen(
                pageKey = key,
                onClose = { settingsPageKey = null }
            )
        }

        // Global Operation Modals
        remitRequest?.let { (kind, boxId) ->
            RemitDialog(kind = kind, initialBoxId = boxId, onDismiss = { remitRequest = null })
        }
        if (xferRequest.first) {
            XferDialog(initialBoxId = xferRequest.second, onDismiss = { xferRequest = false to null })
        }
        if (exchangeRequest.first) {
            ExchangeWindowDialog(initialBoxId = exchangeRequest.second, onDismiss = { exchangeRequest = false to null })
        }
        if (transferBetweenRequest.first) {
            TransferBetweenDialog(initialFromKey = transferBetweenRequest.second, onDismiss = { transferBetweenRequest = false to null })
        }
        if (showHomeSearch) {
            HomeQuickSearchDialog(
                store = store,
                onNavigate = navigate,
                onDismiss = { showHomeSearch = false }
            )
        }
        if (showHomeNotifications) {
            HomeNotificationsDialog(
                store = store,
                onNavigate = navigate,
                onDismiss = { showHomeNotifications = false }
            )
        }
        if (showHomeQuickAdd) {
            com.example.ui.LongPressSheetDialog(
                title = "إضافة سريعة",
                items = listOf(
                    com.example.ui.LpSheetItem("🌾", "الشراء من الرعية") { navigate("purchases") },
                    com.example.ui.LpSheetItem("🌿", "موزع القات") { navigate("pos") },
                    com.example.ui.LpSheetItem("🧮", "تقسيم الخرج قديم") { navigate("expenseInvoice") },
                    com.example.ui.LpSheetItem("💵", "استلام من بياع") { remitRequest = "customer" to null },
                    com.example.ui.LpSheetItem("🏭", "تسديد مورد") { remitRequest = "supplier" to null },
                    com.example.ui.LpSheetItem("🚚", "تسديد اجارات") { remitRequest = "rentOwner" to null },
                    com.example.ui.LpSheetItem("⇄", "تحويل بين صرافين الشمال والجنوب") { xferRequest = true to null }
                ),
                onDismiss = { showHomeQuickAdd = false }
            )
        }

        // Toast Banner matching .toast
        AnimatedVisibility(
            visible = toastMsg != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 26.dp, start = 20.dp, end = 20.dp)
                .navigationBarsPadding()
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primary.darken(0.65f),
                shadowElevation = 6.dp
            ) {
                Text(
                    text = toastMsg.orEmpty(),
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                )
            }
        }
    }
}
