package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.AndroidActions
import com.example.ui.YafaceDropdown
import com.example.ui.theme.*
import java.util.UUID

data class SettingsMenuItem(
    val key: String,
    val icon: String,
    val label: String,
    val subtitle: String = ""
)

val ALL_SETTINGS_ITEMS = listOf(
    SettingsMenuItem("activation", "🔑", "تفعيل التطبيق"),
    SettingsMenuItem("profile", "👤", "الملف الشخصي"),
    SettingsMenuItem("baseCurrency", "💱", "عملة التطبيق"),
    SettingsMenuItem("currencies", "🪙", "العملات"),
    SettingsMenuItem("appearance", "🎨", "اللغة ومظهر التطبيق"),
    SettingsMenuItem("trash", "♻️", "سلة المحذوفات"),
    SettingsMenuItem("messages", "💬", "الرسائل والواتس"),
    SettingsMenuItem("printing", "🖨️", "إعدادات الطباعة"),
    SettingsMenuItem("privateAccounts", "👥", "الحسابات الخصوصية", "إعدادات الصفحة والإرسال والطباعة"),
    SettingsMenuItem("appLock", "🔒", "قفل التطبيق", "رمز سري / بصمة الإصبع"),
    SettingsMenuItem("permissions", "🛡️", "الأذونات", "إدارة صلاحيات التطبيق"),
    SettingsMenuItem("ai", "🔔", "الذكاء الاصطناعي والتنبيهات"),
    SettingsMenuItem("askAi", "🤖", "اسأل الذكاء الاصطناعي"),
    SettingsMenuItem("gdriveBackup", "☁️", "النسخ الاحتياطي لجوجل درايف", "حساب Google + جدولة تلقائية"),
    SettingsMenuItem("backup", "🗃️", "النسخ الاحتياطي والاستعادة"),
    SettingsMenuItem("tutorial", "▶️", "شرح التطبيق على اليوتيوب"),
    SettingsMenuItem("terms", "📄", "شروط الخدمة"),
    SettingsMenuItem("privacy", "🔐", "سياسة الخصوصية"),
    SettingsMenuItem("contact", "📞", "تواصل معنا"),
    SettingsMenuItem("support", "🎧", "واتساب الدعم"),
    SettingsMenuItem("share", "↗️", "مشاركة التطبيق"),
    SettingsMenuItem("about", "ℹ️", "عن التطبيق")
)

@Composable
fun SettingsDrawerSheet(
    onSelectPage: (String) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x6B0A0F1E))
            .clickable(onClick = onClose)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .widthIn(max = 400.dp)
                .fillMaxHeight()
                .align(Alignment.CenterStart)
                .clickable(enabled = false) {},
            shape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
            color = MaterialTheme.colorScheme.background,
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
                    Column {
                        Text("الإعدادات", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp)
                        Text("تخصيص التطبيق", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.16f))
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = "إغلاق", tint = Color.White)
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(ALL_SETTINGS_ITEMS) { item ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectPage(item.key) },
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
                                    Text(item.icon, fontSize = 19.sp)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        item.label,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (item.subtitle.isNotBlank()) {
                                        Text(
                                            item.subtitle,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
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
}

@Composable
fun SettingsSubPageScreen(
    pageKey: String,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val context = LocalContext.current
    val store by StoreRepository.store.collectAsState()
    val s = store.settings
    val title = ALL_SETTINGS_ITEMS.find { it.key == pageKey }?.label ?: "الإعدادات"

    // Backup / Restore file launchers
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val json = StoreRepository.exportJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
                StoreRepository.update { st ->
                    st.backupHistory.add(0, BackupEntry(nowLabel(), json.length.toLong(), "نسخة احتياطية JSON"))
                }
                StoreRepository.showToast("تم حفظ النسخة الاحتياطية بنجاح")
            }.onFailure {
                StoreRepository.showToast("تعذر حفظ النسخة: ${it.message}")
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("ملف فارغ")
                StoreRepository.importJson(raw).getOrThrow()
                StoreRepository.showToast("تمت استعادة النسخة الاحتياطية بنجاح")
            }.onFailure {
                StoreRepository.showToast("تعذر الاستعادة: ${it.message}")
            }
        }
    }

    var confirmWipe by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Page header unified with active app theme
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(themeHeaderBrush())
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.16f))
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = Color.White)
            }
            Column {
                Text(title, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                Text("تخصيص التطبيق", color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp)
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(14.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SettingsCard {
                when (pageKey) {
                    "activation" -> {
                        var code by remember { mutableStateOf(s.activationCode) }
                        Text("🔑 تفعيل التطبيق", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        SettingsNote(
                            if (s.activated) "حالة التطبيق: مفعّل محليًا"
                            else "حالة التطبيق: يعمل بالوضع التجريبي — لا يوجد خادم تحقق ترخيص مرفق."
                        )
                        SettingsRowText("رقم الجهاز", s.deviceId.ifBlank { "سيتم إنشاؤه عند الحفظ" })
                        OutlinedTextField(value = code, onValueChange = { code = it.toEnglishDigits() }, label = { Text("رمز التفعيل") }, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                if (code.isBlank()) {
                                    StoreRepository.showToast("أدخل رمز التفعيل أولاً")
                                } else {
                                    StoreRepository.update { st ->
                                        st.settings.activated = true
                                        st.settings.activationCode = code.trim()
                                        if (st.settings.deviceId.isBlank()) {
                                            st.settings.deviceId = "DEV-" + UUID.randomUUID().toString().take(8).uppercase()
                                        }
                                    }
                                    StoreRepository.showToast("تم حفظ التفعيل المحلي")
                                }
                            }, modifier = Modifier.weight(1f)) { Text("حفظ رمز التفعيل") }
                            OutlinedButton(onClick = {
                                StoreRepository.update { st ->
                                    st.settings.activated = false
                                    st.settings.activationCode = ""
                                }
                                code = ""
                                StoreRepository.showToast("تم إلغاء التفعيل المحلي")
                            }, modifier = Modifier.weight(1f)) { Text("إلغاء التفعيل") }
                        }
                        SettingsRowText("الإصدار", "الإداري الشامل برو")
                    }

                    "profile" -> {
                        var storeName by remember { mutableStateOf(s.store) }
                        var owner by remember { mutableStateOf(s.owner) }
                        var phone by remember { mutableStateOf(s.phone) }
                        var address by remember { mutableStateOf(s.address) }
                        var email by remember { mutableStateOf(s.email) }
                        var note by remember { mutableStateOf(s.profileNote) }
                        Text("👤 الملف الشخصي", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        OutlinedTextField(value = storeName, onValueChange = { storeName = it.toEnglishDigits() }, label = { Text("اسم المنشأة") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = owner, onValueChange = { owner = it.toEnglishDigits() }, label = { Text("اسم صاحب المنشأة") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = phone, onValueChange = { phone = it.toEnglishDigits() }, label = { Text("رقم الهاتف") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = address, onValueChange = { address = it.toEnglishDigits() }, label = { Text("العنوان") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = email, onValueChange = { email = it.toEnglishDigits() }, label = { Text("البريد الإلكتروني") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = note, onValueChange = { note = it.toEnglishDigits() }, label = { Text("ملاحظات الملف الشخصي") }, modifier = Modifier.fillMaxWidth())
                        Button(onClick = {
                            StoreRepository.update { st ->
                                st.settings.store = storeName.trim().ifBlank { st.settings.store }
                                st.settings.owner = owner.trim()
                                st.settings.phone = phone.trim()
                                st.settings.address = address.trim()
                                st.settings.email = email.trim()
                                st.settings.profileNote = note.trim()
                            }
                            StoreRepository.showToast("تم حفظ بيانات الملف الشخصي")
                        }, modifier = Modifier.fillMaxWidth()) { Text("💾 حفظ بيانات الملف الشخصي") }
                    }

                    "baseCurrency" -> {
                        var baseCur by remember { mutableStateOf(s.currency) }
                        var southCur by remember { mutableStateOf(s.southCurrency) }
                        val southOptions = listOf("نفس العملة الأساسية") + store.currencies.map { it.name }
                        Text("💱 عملة التطبيق الأساسية", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        YafaceDropdown(
                            label = "العملة الأساسية (صناديق الشمال - القديم)",
                            items = store.currencies,
                            selected = store.currencies.find { it.name == baseCur },
                            itemLabel = { it.name },
                            onSelect = { baseCur = it.name }
                        )
                        YafaceDropdown(
                            label = "عملة صناديق الجنوب (الجديد)",
                            items = southOptions,
                            selected = if (southCur.isBlank()) "نفس العملة الأساسية" else southCur,
                            itemLabel = { it },
                            onSelect = { southCur = if (it == "نفس العملة الأساسية") "" else it }
                        )
                        SettingsNote("العملة الأساسية = عملة صناديق الشمال (القديم). أضف عملة الجنوب الجديدة من «العملات» أولاً.")
                        Button(onClick = {
                            StoreRepository.update { st ->
                                val factor = st.currencies.find { it.name == baseCur }?.rate ?: 1.0
                                if (factor > 0) {
                                    st.currencies.forEach { it.rate = round2(it.rate / factor).coerceAtLeast(0.0001) }
                                }
                                st.currencies.find { it.name == baseCur }?.rate = 1.0
                                st.settings.currency = baseCur
                                st.settings.southCurrency = if (southCur == baseCur) "" else southCur
                            }
                            StoreRepository.showToast("تم تحديث العملة الأساسية")
                        }, modifier = Modifier.fillMaxWidth()) { Text("حفظ العملة") }
                    }

                    "currencies" -> {
                        var showAdd by remember { mutableStateOf(false) }
                        var editTarget by remember { mutableStateOf<CurrencyItem?>(null) }
                        Text("🪙 العملات وأسعار الصرف", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        store.currencies.forEach { cur ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(cur.name, fontWeight = FontWeight.Bold)
                                    Text("سعر الصرف: ${cur.rate}", fontSize = 12.sp, color = TextMutedLight)
                                }
                                OutlinedButton(onClick = { editTarget = cur }) { Text("تعديل") }
                            }
                            HorizontalDivider()
                        }
                        Button(onClick = { showAdd = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("＋ إضافة عملة")
                        }
                        if (showAdd || editTarget != null) {
                            var name by remember(editTarget) { mutableStateOf(editTarget?.name ?: "") }
                            var rate by remember(editTarget) { mutableStateOf(editTarget?.rate?.toString() ?: "1") }
                            AlertDialog(
                                onDismissRequest = { showAdd = false; editTarget = null },
                                title = { Text(if (editTarget == null) "إضافة عملة" else "تعديل سعر الصرف") },
                                text = {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(value = name, onValueChange = { name = it.toEnglishDigits() }, label = { Text("اسم العملة") }, enabled = editTarget == null)
                                        OutlinedTextField(value = rate, onValueChange = { rate = it.toEnglishDigits() }, label = { Text("كم تساوي بالعملة الأساسية؟") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                                    }
                                },
                                confirmButton = {
                                    Button(onClick = {
                                        val r = rate.toDoubleOrNull() ?: 0.0
                                        if (name.isBlank() || r <= 0.0) {
                                            StoreRepository.showToast("أدخل اسماً وسعراً صحيحاً")
                                            return@Button
                                        }
                                        StoreRepository.update { st ->
                                            if (editTarget == null) {
                                                if (st.currencies.none { it.name == name.trim() }) {
                                                    st.currencies.add(CurrencyItem(name.trim(), r))
                                                }
                                            } else {
                                                st.currencies.find { it.name == editTarget!!.name }?.rate = r
                                            }
                                        }
                                        showAdd = false; editTarget = null
                                        StoreRepository.showToast("تم الحفظ")
                                    }) { Text("حفظ") }
                                },
                                dismissButton = { TextButton(onClick = { showAdd = false; editTarget = null }) { Text("إلغاء") } }
                            )
                        }
                    }

                    "appearance" -> {
                        val colorSwatches = listOf("#07549B", "#102F83", "#16845B", "#9D2025", "#7A3F17", "#6B21A8")
                        var themeHex by remember { mutableStateOf(s.themeColor) }
                        var lang by remember { mutableStateOf(s.language) }
                        var shape by remember { mutableStateOf(s.frameShape) }
                        var fontFam by remember { mutableStateOf(s.fontFamily) }
                        var fontWt by remember { mutableStateOf(s.fontWeight) }
                        var darkMode by remember { mutableStateOf(s.darkMode) }
                        var compact by remember { mutableStateOf(s.compactUi) }
                        var shadows by remember { mutableStateOf(s.shadows) }
                        Text("🌐 اللغة ومظهر التطبيق", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("ar" to "العربية", "en" to "English").forEach { (code, lbl) ->
                                FilterChip(selected = lang == code, onClick = { lang = code }, label = { Text(lbl) })
                            }
                        }
                        Text("لون التطبيق الرئيسي:", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            colorSwatches.forEach { hex ->
                                val c = parseHexColor(hex)
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(c)
                                        .clickable { themeHex = hex },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (themeHex.equals(hex, ignoreCase = true)) {
                                        Text("✓", color = Color.White, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                        }
                        Text("شكل الإطارات:", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("square" to "مربع", "soft" to "ناعم", "rounded" to "مستدير", "round" to "دائري").forEach { (k, lbl) ->
                                FilterChip(selected = shape == k, onClick = { shape = k }, label = { Text(lbl, fontSize = 11.sp) })
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                        Text("نوع الخط:", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            APP_FONT_OPTIONS.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pair.forEach { option ->
                                        val selected = fontFam == option.key
                                        val previewFamily = remember(option.key) {
                                            buildSingleWeightPreviewFont(option.key, 500)
                                        }
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 56.dp)
                                                .clickable { fontFam = option.key },
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(
                                                if (selected) 1.8.dp else 1.dp,
                                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = option.label,
                                                        fontFamily = previewFamily,
                                                        fontSize = 13.sp,
                                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1
                                                    )
                                                    Text(
                                                        text = option.sample,
                                                        fontFamily = previewFamily,
                                                        fontSize = 10.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1
                                                    )
                                                }
                                                if (selected) {
                                                    Text(
                                                        "✓",
                                                        color = MaterialTheme.colorScheme.primary,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 14.sp
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (pair.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        Text("وزن الخط:", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            APP_FONT_WEIGHT_OPTIONS.chunked(3).forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    rowItems.forEach { wOpt ->
                                        val selected = fontWt == wOpt.key
                                        val chipFont = remember(fontFam, wOpt.numeric) {
                                            buildSingleWeightPreviewFont(fontFam, wOpt.numeric)
                                        }
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .clickable { fontWt = wOpt.key },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(
                                                if (selected) 1.5.dp else 1.dp,
                                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                            )
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Text(
                                                    text = wOpt.label,
                                                    fontFamily = chipFont,
                                                    fontSize = 13.sp,
                                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = "${wOpt.numeric}",
                                                    fontSize = 10.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                    repeat(3 - rowItems.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        val livePreviewFamily = remember(fontFam, fontWt) {
                            buildFontFamily(fontFam, fontWt)
                        }
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "معاينة مباشرة للخط:",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontFamily = livePreviewFamily,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "الإداري الشامل — إدارة التحويلات للقات",
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontFamily = livePreviewFamily,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "الرصيد الحالي: 125,400.50 | 2026-12-21",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontFamily = livePreviewFamily,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                        SettingsSwitchRow("إظهار الظلال", shadows) { shadows = it }
                        SettingsSwitchRow("الوضع الداكن", darkMode) { darkMode = it }
                        SettingsSwitchRow("تقليل المسافات", compact) { compact = it }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                StoreRepository.update { st ->
                                    st.settings.themeColor = themeHex
                                    st.settings.language = lang
                                    st.settings.frameShape = shape
                                    st.settings.fontFamily = fontFam
                                    st.settings.fontWeight = fontWt
                                    st.settings.darkMode = darkMode
                                    st.settings.compactUi = compact
                                    st.settings.shadows = shadows
                                }
                                StoreRepository.showToast("تم تطبيق المظهر والخط")
                            }, modifier = Modifier.weight(1f)) { Text("حفظ وتطبيق") }
                            OutlinedButton(onClick = {
                                themeHex = "#07549B"; lang = "ar"; shape = "rounded"; fontFam = "cairo"; fontWt = "normal"; darkMode = false; compact = false; shadows = true
                                StoreRepository.update { st ->
                                    st.settings.themeColor = "#07549B"
                                    st.settings.language = "ar"
                                    st.settings.frameShape = "rounded"
                                    st.settings.fontFamily = "cairo"
                                    st.settings.fontWeight = "normal"
                                    st.settings.darkMode = false
                                    st.settings.compactUi = false
                                    st.settings.shadows = true
                                }
                                StoreRepository.showToast("تمت استعادة المظهر الافتراضي")
                            }, modifier = Modifier.weight(1f)) { Text("الافتراضي") }
                        }
                    }

                    "trash" -> {
                        Text("♻️ سلة المحذوفات", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        if (store.trashItems.isEmpty()) {
                            SettingsNote("لا توجد عناصر محذوفة محفوظة في سلة Yaface الحالية.")
                        } else {
                            store.trashItems.forEach { t ->
                                SettingsRowText(t.title, "${t.kind} — ${t.date}")
                            }
                        }
                    }

                    "messages" -> {
                        var wa by remember { mutableStateOf(s.waPhone) }
                        var sendInv by remember { mutableStateOf(s.sendInvoiceWhatsApp) }
                        var sendPay by remember { mutableStateOf(s.sendPaymentWhatsApp) }
                        Text("💬 إعدادات الرسائل والواتساب", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        OutlinedTextField(value = wa, onValueChange = { wa = it.toEnglishDigits() }, label = { Text("رقم واتساب الإرسال مع رمز الدولة") }, placeholder = { Text("967xxxxxxxxx") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                        SettingsSwitchRow("إتاحة إرسال الفواتير عبر واتساب", sendInv) { sendInv = it }
                        SettingsSwitchRow("إتاحة إشعارات السداد عبر واتساب", sendPay) { sendPay = it }
                        Button(onClick = {
                            StoreRepository.update { st ->
                                st.settings.waPhone = wa.trim()
                                st.settings.sendInvoiceWhatsApp = sendInv
                                st.settings.sendPaymentWhatsApp = sendPay
                            }
                            StoreRepository.showToast("تم حفظ إعدادات الرسائل")
                        }, modifier = Modifier.fillMaxWidth()) { Text("حفظ الإعدادات") }
                    }

                    "printing" -> {
                        var paper by remember { mutableStateOf(s.printPaper) }
                        var orient by remember { mutableStateOf(s.printOrientation) }
                        var pHeader by remember { mutableStateOf(s.printStoreHeader) }
                        var pDate by remember { mutableStateOf(s.printDate) }
                        var pTime by remember { mutableStateOf(s.printTime) }
                        var pNote by remember { mutableStateOf(s.printAccountNote) }
                        Text("🖨️ إعدادات الطباعة", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        YafaceDropdown("حجم الورق", listOf("A4", "A5", "80mm", "58mm"), paper, { it }, { paper = it })
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("portrait" to "عمودي", "landscape" to "أفقي").forEach { (k, lbl) ->
                                FilterChip(selected = orient == k, onClick = { orient = k }, label = { Text(lbl) })
                            }
                        }
                        SettingsSwitchRow("طباعة اسم المنشأة في الترويسة", pHeader) { pHeader = it }
                        SettingsSwitchRow("طباعة التاريخ", pDate) { pDate = it }
                        SettingsSwitchRow("طباعة الوقت", pTime) { pTime = it }
                        SettingsSwitchRow("طباعة ملاحظة الحساب", pNote) { pNote = it }
                        Button(onClick = {
                            StoreRepository.update { st ->
                                st.settings.printPaper = paper
                                st.settings.printOrientation = orient
                                st.settings.printStoreHeader = pHeader
                                st.settings.printDate = pDate
                                st.settings.printTime = pTime
                                st.settings.printAccountNote = pNote
                            }
                            StoreRepository.showToast("تم حفظ إعدادات الطباعة")
                        }, modifier = Modifier.fillMaxWidth()) { Text("حفظ وتطبيق إعدادات الطباعة") }
                    }

                    "privateAccounts" -> {
                        Text("👥 إعدادات الحسابات الخصوصية", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        SettingsSwitchRow("تفعيل الحسابات الخصوصية", s.privateAccountsEnabled) { v ->
                            StoreRepository.update { it.settings.privateAccountsEnabled = v }
                        }
                        SettingsSwitchRow("إتاحة طباعة كشوف الحسابات الخصوصية", s.privateAccountsPrint) { v ->
                            StoreRepository.update { it.settings.privateAccountsPrint = v }
                        }
                        SettingsSwitchRow("إتاحة إرسال كشوف الحسابات عبر واتساب", s.privateAccountsWhatsApp) { v ->
                            StoreRepository.update { it.settings.privateAccountsWhatsApp = v }
                        }
                        SettingsNote("تتحكم هذه الخيارات في ظهور الصفحة ووسائل الإرسال والطباعة فقط.")
                    }

                    "appLock" -> {
                        var lockOn by remember { mutableStateOf(s.appLockEnabled) }
                        var bioOn by remember { mutableStateOf(s.fingerprintEnabled) }
                        var pin by remember { mutableStateOf("") }
                        var pinConfirm by remember { mutableStateOf("") }
                        Text("🔒 قفل التطبيق", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        SettingsSwitchRow("تفعيل قفل التطبيق", lockOn) { lockOn = it }
                        SettingsSwitchRow("السماح بفتح القفل بالبصمة", bioOn) { bioOn = it }
                        OutlinedTextField(value = pin, onValueChange = { pin = it.toEnglishDigits() }, label = { Text("رمز القفل (4 أرقام أو أكثر)") }, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = pinConfirm, onValueChange = { pinConfirm = it.toEnglishDigits() }, label = { Text("تأكيد الرمز") }, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), modifier = Modifier.fillMaxWidth())
                        Button(onClick = {
                            if (lockOn && (pin.length < 4 || pin != pinConfirm)) {
                                StoreRepository.showToast("تحقق من الرمز وتأكيده (4 أرقام على الأقل)")
                                return@Button
                            }
                            StoreRepository.update { st ->
                                st.settings.appLockEnabled = lockOn
                                st.settings.fingerprintEnabled = bioOn
                                if (pin.isNotBlank()) st.settings.appPin = pin
                            }
                            StoreRepository.showToast("تم حفظ إعدادات القفل")
                        }, modifier = Modifier.fillMaxWidth()) { Text("حفظ رمز القفل") }
                    }

                    "permissions" -> {
                        Text("🛡️ أذونات التطبيق", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        SettingsSwitchRow("السماح بالكاميرا (لإرفاق صور الفواتير)", s.cameraPermission) { v ->
                            StoreRepository.update { it.settings.cameraPermission = v }
                        }
                        SettingsSwitchRow("السماح بالإشعارات", s.notificationsPermission) { v ->
                            StoreRepository.update { it.settings.notificationsPermission = v }
                        }
                        SettingsSwitchRow("السماح بالملفات (للنسخ الاحتياطي)", s.storagePermission) { v ->
                            StoreRepository.update { it.settings.storagePermission = v }
                        }
                        SettingsNote("تُحفظ تفضيلات الأذونات داخل هذا الجهاز. قد يطلب نظام الهاتف الإذن الفعلي عند الاستخدام.")
                    }

                    "ai" -> {
                        Text("🔔 الذكاء الاصطناعي والتنبيهات", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        SettingsSwitchRow("تفعيل ميزات الذكاء الاصطناعي", s.aiEnabled) { v ->
                            StoreRepository.update { it.settings.aiEnabled = v }
                        }
                        SettingsSwitchRow("تنبيهات انخفاض المخزون", s.lowStockAlerts) { v ->
                            StoreRepository.update { it.settings.lowStockAlerts = v }
                        }
                        SettingsSwitchRow("تنبيهات تواريخ الانتهاء", s.expiryAlerts) { v ->
                            StoreRepository.update { it.settings.expiryAlerts = v }
                        }
                        SettingsSwitchRow("تنبيهات الأرباح والمصروفات", s.profitAlerts) { v ->
                            StoreRepository.update { it.settings.profitAlerts = v }
                        }
                        SettingsNote("تفعيل خدمة الذكاء الاصطناعي يحتاج ربط API صالحاً.")
                    }

                    "askAi" -> {
                        var question by remember { mutableStateOf("") }
                        var reply by remember { mutableStateOf("لم يتم ربط مزود ذكاء اصطناعي بهذه النسخة بعد.") }
                        Text("💡 اسأل الذكاء الاصطناعي", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        OutlinedTextField(
                            value = question, onValueChange = { question = it.toEnglishDigits() },
                            label = { Text("اكتب سؤالك عن المبيعات أو المخزون أو الأرباح") },
                            minLines = 3, modifier = Modifier.fillMaxWidth()
                        )
                        Button(onClick = {
                            if (question.isBlank()) {
                                StoreRepository.showToast("اكتب سؤالك أولاً")
                            } else {
                                reply = "ميزة الذكاء الاصطناعي غير مرتبطة بخادم حالياً في هذه النسخة المحلية."
                            }
                        }, modifier = Modifier.fillMaxWidth()) { Text("إرسال السؤال") }
                        SettingsNote(reply)
                    }

                    "gdriveBackup" -> {
                        Text("☁️ النسخ الاحتياطي لجوجل درايف", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        SettingsNote(
                            if (s.gdriveConnected) "تم تسجيل حساب Google محليًا: ${s.gdriveEmail}"
                            else "الاتصال السحابي الفعلي يحتاج Google OAuth. توفر هذه النسخة النسخ المحلي والتنزيل والاستعادة."
                        )
                        SettingsSwitchRow("النسخ المجدول للبيانات", s.gdriveDataEnabled) { v ->
                            StoreRepository.update { it.settings.gdriveDataEnabled = v }
                        }
                        SettingsSwitchRow("تضمين الصور والمرفقات", s.gdriveImagesEnabled) { v ->
                            StoreRepository.update { it.settings.gdriveImagesEnabled = v }
                        }
                        SettingsSwitchRow("استخدام Wi‑Fi فقط", s.gdriveWifiOnly) { v ->
                            StoreRepository.update { it.settings.gdriveWifiOnly = v }
                        }
                        SettingsSwitchRow("النسخ الاحتياطي عند الخروج", s.gdriveBackupOnExit) { v ->
                            StoreRepository.update { it.settings.gdriveBackupOnExit = v }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { exportLauncher.launch("yaface_backup_${todayIso()}.json") }, modifier = Modifier.weight(1f)) {
                                Text("⬇️ نسخ احتياطي الآن")
                            }
                            OutlinedButton(onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) }, modifier = Modifier.weight(1f)) {
                                Text("♻️ استعادة")
                            }
                        }
                        if (store.backupHistory.isNotEmpty()) {
                            Text("📋 سجل النسخ الاحتياطي", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            store.backupHistory.take(10).forEach { b ->
                                SettingsRowText(b.label, "${b.date} (${b.sizeBytes} بايت)")
                            }
                        }
                    }

                    "backup" -> {
                        Text("🗃️ النسخ الاحتياطي والاستعادة", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        Text("احفظ نسخة من بيانات المتجر أو استعد نسخة سابقة.", fontSize = 13.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { exportLauncher.launch("yaface_backup_${todayIso()}.json") }, modifier = Modifier.weight(1f)) {
                                Text("⬇️ تنزيل نسخة")
                            }
                            OutlinedButton(onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) }, modifier = Modifier.weight(1f)) {
                                Text("♻️ استعادة نسخة")
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        Text("⚠️ حذف جميع البيانات", fontWeight = FontWeight.Bold, color = RedDanger)
                        SettingsNote("تحذير: سيؤدي هذا الإجراء إلى حذف بيانات المتجر المحلية، ولا يمكن التراجع عنه.")
                        Button(
                            onClick = { confirmWipe = true },
                            colors = ButtonDefaults.buttonColors(containerColor = RedDanger),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("🗑️ حذف جميع البيانات نهائياً") }
                    }

                    "tutorial" -> {
                        var url by remember { mutableStateOf(s.youtubeUrl) }
                        Text("▶️ شرح التطبيق", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        OutlinedTextField(value = url, onValueChange = { url = it.toEnglishDigits() }, label = { Text("رابط شرح التطبيق على YouTube") }, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                StoreRepository.update { it.settings.youtubeUrl = url.trim() }
                                StoreRepository.showToast("تم حفظ الرابط")
                            }, modifier = Modifier.weight(1f)) { Text("حفظ الرابط") }
                            OutlinedButton(onClick = {
                                if (url.isNotBlank()) AndroidActions.openUrl(context, url.trim())
                                else StoreRepository.showToast("أدخل رابطاً أولاً")
                            }, modifier = Modifier.weight(1f)) { Text("فتح الشرح") }
                        }
                    }

                    "terms" -> {
                        var text by remember { mutableStateOf(s.termsText) }
                        Text("📄 شروط الخدمة", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        OutlinedTextField(value = text, onValueChange = { text = it.toEnglishDigits() }, minLines = 6, modifier = Modifier.fillMaxWidth())
                        Button(onClick = {
                            StoreRepository.update { it.settings.termsText = text }
                            StoreRepository.showToast("تم حفظ النص")
                        }, modifier = Modifier.fillMaxWidth()) { Text("حفظ النص") }
                    }

                    "privacy" -> {
                        var text by remember { mutableStateOf(s.privacyText) }
                        Text("🔐 سياسة الخصوصية", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        OutlinedTextField(value = text, onValueChange = { text = it.toEnglishDigits() }, minLines = 6, modifier = Modifier.fillMaxWidth())
                        Button(onClick = {
                            StoreRepository.update { it.settings.privacyText = text }
                            StoreRepository.showToast("تم حفظ النص")
                        }, modifier = Modifier.fillMaxWidth()) { Text("حفظ النص") }
                    }

                    "contact" -> {
                        var phone by remember { mutableStateOf(s.contactPhone) }
                        var email by remember { mutableStateOf(s.contactEmail) }
                        Text("📞 تواصل معنا", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        OutlinedTextField(value = phone, onValueChange = { phone = it.toEnglishDigits() }, label = { Text("رقم التواصل") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = email, onValueChange = { email = it.toEnglishDigits() }, label = { Text("البريد الإلكتروني") }, modifier = Modifier.fillMaxWidth())
                        Button(onClick = {
                            StoreRepository.update { st ->
                                st.settings.contactPhone = phone.trim()
                                st.settings.contactEmail = email.trim()
                            }
                            StoreRepository.showToast("تم حفظ بيانات التواصل")
                        }, modifier = Modifier.fillMaxWidth()) { Text("حفظ بيانات التواصل") }
                    }

                    "support" -> {
                        var phone by remember { mutableStateOf(s.supportPhone) }
                        Text("🟢 واتساب الدعم", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        OutlinedTextField(value = phone, onValueChange = { phone = it.toEnglishDigits() }, label = { Text("رقم واتساب الدعم مع رمز الدولة") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                StoreRepository.update { it.settings.supportPhone = phone.trim() }
                                StoreRepository.showToast("تم حفظ الرقم")
                            }, modifier = Modifier.weight(1f)) { Text("حفظ الرقم") }
                            OutlinedButton(onClick = {
                                AndroidActions.openWhatsApp(context, phone, "مرحباً، أحتاج دعماً لتطبيق الإداري الشامل برو")
                            }, modifier = Modifier.weight(1f)) { Text("فتح واتساب الدعم") }
                        }
                    }

                    "share" -> {
                        Text("↗️ مشاركة التطبيق", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        Text("شارك بيانات التطبيق أو ملخصه مع الآخرين.", fontSize = 13.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                AndroidActions.shareText(context, "الإداري الشامل برو", "الإداري الشامل برو — إدارة التحويلات للقات شمال وجنوب")
                            }, modifier = Modifier.weight(1f)) { Text("مشاركة التطبيق") }
                            OutlinedButton(onClick = {
                                AndroidActions.copyText(context, "app", "الإداري الشامل برو — ${s.store}")
                            }, modifier = Modifier.weight(1f)) { Text("نسخ الوصف") }
                        }
                    }

                    "about" -> {
                        Text("ℹ️ عن التطبيق", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        SettingsRowText("الاسم", "الإداري الشامل برو")
                        SettingsRowText("الوصف", "إدارة التحويلات للقات شمال وجنوب")
                        SettingsRowText("نوع التطبيق", "تطبيق أندرويد أصلي (Jetpack Compose)")
                        SettingsNote("تُحفظ جميع البيانات محلياً على الجهاز.")
                    }
                }
            }
        }
    }

    if (confirmWipe) {
        AlertDialog(
            onDismissRequest = { confirmWipe = false },
            title = { Text("تأكيد حذف جميع البيانات") },
            text = { Text("لا يمكن التراجع عن هذه العملية. هل أنت متأكد من حذف جميع البيانات وإعادة التهيئة؟") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = RedDanger),
                    onClick = {
                        StoreRepository.resetAll()
                        confirmWipe = false
                        StoreRepository.showToast("تم حذف جميع البيانات وإعادة التهيئة")
                        onClose()
                    }
                ) { Text("نعم، احذف") }
            },
            dismissButton = { TextButton(onClick = { confirmWipe = false }) { Text("إلغاء") } }
        )
    }
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(17.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

@Composable
private fun SettingsNote(text: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(text, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(10.dp))
    }
}

@Composable
private fun SettingsRowText(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
        Text(value, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SettingsSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
