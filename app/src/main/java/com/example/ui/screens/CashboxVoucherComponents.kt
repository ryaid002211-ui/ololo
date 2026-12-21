package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.StoreRepository
import com.example.data.toEnglishDigits
import com.example.ui.theme.themeHeaderBrush
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Exact visual tokens from attached style.css:
 * - #remitModal & #xferModal (lines 157-179, 332-354)
 * - #cbOpDialog (lines 288-296)
 */
internal object VoucherStyle {
    val SheetCream = Color(0xFFF5F1EA)
    val Black = Color(0xFF121212)
    val FieldBg = Color(0xFFFFFDF7)
    val FieldBorder = Color(0xFFCFC7B5)
    val LabelMuted = Color(0xFF555555)
    val PhotoPinkBorder = Color(0xFFE8B4BC)
    val TableDivider = Color(0xFFEEEEEE)
    val HintGoldText = Color(0xFF8A6D1D)
    val HintGoldBg = Color(0xFFFFF8E1)
    val HintGoldBorder = Color(0xFFE8D9A8)

    val CbOpHeadStart = Color(0xFF0F1729)
    val CbOpHeadEnd = Color(0xFF1C2B4A)
    val CbOpBorder = Color(0xFFD5DCE6)
    val PreviewOutBg = Color(0xFFFFE9E9)
    val PreviewOutText = Color(0xFFB5303A)
    val PreviewInBg = Color(0xFFE6F6EE)
    val PreviewInText = Color(0xFF16764E)
    val PreviewInfoBg = Color(0xFFF3F6FA)
    val PreviewInfoText = Color(0xFF334155)
    val SaveGreen = Color(0xFF16764E)
}

@Composable
internal fun VoucherBlackHeader(
    title: String,
    closeTestTag: String,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(themeHeaderBrush())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White.copy(alpha = 0.14f))
                .clickable(onClick = onClose)
                .testTag(closeTestTag),
            contentAlignment = Alignment.Center
        ) {
            Text("✕", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
internal fun CbOpGradientHeader(
    title: String,
    closeTestTag: String,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(themeHeaderBrush())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Surface(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(36.dp)
                .clickable(onClick = onClose)
                .testTag(closeTestTag),
            shape = RoundedCornerShape(10.dp),
            color = Color.White.copy(alpha = 0.13f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.38f))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text("✕", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
internal fun VoucherLabeledField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    readOnly: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    testTag: String? = null
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, fontSize = 11.sp, color = VoucherStyle.LabelMuted, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (readOnly) Color(0xFFEEECE6) else VoucherStyle.FieldBg,
            border = BorderStroke(1.dp, VoucherStyle.FieldBorder),
            modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty() && placeholder.isNotEmpty()) {
                    Text(placeholder, color = Color(0xFF9C968B), fontSize = 13.sp, maxLines = 1)
                }
                BasicTextField(
                    value = value,
                    onValueChange = { if (!readOnly) onValueChange(it.toEnglishDigits()) },
                    readOnly = readOnly,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = Color(0xFF171717),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    cursorBrush = SolidColor(VoucherStyle.Black),
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                    modifier = Modifier.fillMaxWidth().let { if (testTag != null) it.testTag(testTag) else it }
                )
            }
        }
    }
}

@Composable
internal fun <T> VoucherDropdownField(
    label: String,
    items: List<T>,
    selected: T?,
    itemLabel: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "اختر...",
    testTag: String? = null
) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, fontSize = 11.sp, color = VoucherStyle.LabelMuted, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Box {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { if (items.isNotEmpty()) expanded = true }
                    .let { if (testTag != null) it.testTag(testTag) else it },
                shape = RoundedCornerShape(12.dp),
                color = VoucherStyle.FieldBg,
                border = BorderStroke(1.dp, VoucherStyle.FieldBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = selected?.let(itemLabel) ?: placeholder,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (selected != null) Color(0xFF171717) else Color(0xFF9C968B),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = VoucherStyle.LabelMuted)
                }
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                items.forEach { item ->
                    DropdownMenuItem(
                        text = { Text(itemLabel(item), fontSize = 13.sp) },
                        onClick = {
                            onSelect(item)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VoucherDatePickerField(
    label: String,
    dateIso: String,
    onDateSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    useCreamStyle: Boolean = true,
    testTag: String? = null
) {
    var showPicker by remember { mutableStateOf(false) }
    val sdf = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, fontSize = 11.sp, color = VoucherStyle.LabelMuted, fontWeight = FontWeight.SemiBold)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable { showPicker = true }
                .let { if (testTag != null) it.testTag(testTag) else it },
            shape = RoundedCornerShape(12.dp),
            color = if (useCreamStyle) VoucherStyle.FieldBg else Color.White,
            border = BorderStroke(1.dp, if (useCreamStyle) VoucherStyle.FieldBorder else VoucherStyle.CbOpBorder)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = dateIso.toEnglishDigits().ifBlank { "اختر من التقويم" },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (dateIso.isNotBlank()) Color(0xFF171717) else Color(0xFF9C968B)
                )
                Icon(Icons.Default.CalendarMonth, contentDescription = "اختيار التاريخ", tint = VoucherStyle.LabelMuted, modifier = Modifier.size(18.dp))
            }
        }
    }

    if (showPicker) {
        EnglishDatePickerDialog(
            initialDateIso = dateIso,
            onDateSelected = {
                onDateSelected(it.toEnglishDigits())
                showPicker = false
            },
            onDismiss = { showPicker = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EnglishDatePickerDialog(
    initialDateIso: String,
    onDateSelected: (String) -> Unit,
    onDismiss: () -> Unit,
    onClear: (() -> Unit)? = null
) {
    val sdf = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
    }
    val initialMillis = remember(initialDateIso) {
        runCatching { sdf.parse(initialDateIso.toEnglishDigits())?.time }.getOrNull() ?: System.currentTimeMillis()
    }
    val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { ms ->
                    onDateSelected(sdf.format(Date(ms)).toEnglishDigits())
                }
            }) { Text("اختيار") }
        },
        dismissButton = {
            Row {
                if (onClear != null) {
                    TextButton(onClick = onClear) { Text("مسح") }
                }
                TextButton(onClick = onDismiss) { Text("إلغاء") }
            }
        }
    ) {
        DatePicker(state = state, showModeToggle = false)
    }
}

@Composable
internal fun VoucherTableInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color.White,
        border = BorderStroke(1.dp, VoucherStyle.FieldBorder),
        modifier = modifier.heightIn(min = 42.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            if (value.isEmpty()) {
                Text(placeholder, color = Color(0xFFA09A8E), fontSize = 12.sp, textAlign = TextAlign.Center, maxLines = 1)
            }
            BasicTextField(
                value = value,
                onValueChange = { onValueChange(it.toEnglishDigits()) },
                singleLine = true,
                textStyle = TextStyle(
                    color = Color(0xFF171717),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                ),
                cursorBrush = SolidColor(VoucherStyle.Black),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth().let { if (testTag != null) it.testTag(testTag) else it }
            )
        }
    }
}

/**
 * Zero-permission Android Photo Picker button matching HTML .remit-photo (border: 2px solid #e8b4bc).
 * Encodes selected image down to <= 800px JPEG Data URL (matching remitPhoto / xferPhoto in data.js).
 */
@Composable
internal fun VoucherPhotoPickerButton(
    hasPhoto: Boolean,
    onPhotoEncoded: (String) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "voucher_photo_button"
) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val encoded = encodeUriToCompactDataUrl(context, uri)
            if (encoded != null) {
                onPhotoEncoded(encoded)
                StoreRepository.showToast("تم إرفاق الصورة")
            } else {
                StoreRepository.showToast("تعذر قراءة الصورة")
            }
        }
    }

    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable {
                launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(2.dp, if (hasPhoto) VoucherStyle.SaveGreen else VoucherStyle.PhotoPinkBorder)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (hasPhoto) "📷 ✔" else "📷 صورة",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = if (hasPhoto) VoucherStyle.SaveGreen else Color(0xFF171717)
            )
        }
    }
}

private fun encodeUriToCompactDataUrl(context: Context, uri: Uri): String? {
    return runCatching {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        val scale = min(1f, 800f / max(decoded.width, decoded.height).coerceAtLeast(1))
        val targetW = (decoded.width * scale).roundToInt().coerceAtLeast(1)
        val targetH = (decoded.height * scale).roundToInt().coerceAtLeast(1)
        val resized = if (scale < 1f) Bitmap.createScaledBitmap(decoded, targetW, targetH, true) else decoded
        val out = ByteArrayOutputStream()
        resized.compress(Bitmap.CompressFormat.JPEG, 70, out)
        val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        if (resized !== decoded) resized.recycle()
        decoded.recycle()
        "data:image/jpeg;base64,$b64"
    }.getOrNull()
}
