package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

data class AppFontOption(
    val key: String,
    val label: String,
    val sample: String = "نموذج خط 123"
)

data class AppFontWeightOption(
    val key: String,
    val label: String,
    val numeric: Int
)

val APP_FONT_OPTIONS = listOf(
    AppFontOption("cairo", "القاهرة (Cairo)", "الإداري الشامل 123"),
    AppFontOption("tajawal", "تجوال (Tajawal)", "الإداري الشامل 123"),
    AppFontOption("almarai", "المراعي (Almarai)", "الإداري الشامل 123"),
    AppFontOption("ibm", "IBM Plex Arabic", "الإداري الشامل 123"),
    AppFontOption("kufi", "كوفي (Noto Kufi)", "الإداري الشامل 123"),
    AppFontOption("amiri", "أميري (Amiri)", "الإداري الشامل 123")
)

val APP_FONT_WEIGHT_OPTIONS = listOf(
    AppFontWeightOption("light", "خفيف", 300),
    AppFontWeightOption("normal", "عادي", 400),
    AppFontWeightOption("medium", "متوسط", 500),
    AppFontWeightOption("bold", "عريض", 700),
    AppFontWeightOption("extrabold", "ثقيل", 800)
)

private fun fontResFor(familyKey: String, weight: Int): Int {
    val w = weight.coerceIn(300, 800)
    return when (familyKey) {
        "tajawal" -> when {
            w <= 350 -> R.font.tajawal_300
            w <= 450 -> R.font.tajawal
            w <= 600 -> R.font.tajawal_500
            w <= 750 -> R.font.tajawal_700
            else -> R.font.tajawal_800
        }
        "almarai" -> when {
            w <= 350 -> R.font.almarai_300
            w <= 550 -> R.font.almarai
            w <= 750 -> R.font.almarai_700
            else -> R.font.almarai_800
        }
        "ibm" -> when {
            w <= 350 -> R.font.ibm_plex_sans_arabic_300
            w <= 450 -> R.font.ibm_plex_sans_arabic
            w <= 600 -> R.font.ibm_plex_sans_arabic_500
            else -> R.font.ibm_plex_sans_arabic_700
        }
        "kufi" -> when {
            w <= 350 -> R.font.noto_kufi_arabic_300
            w <= 450 -> R.font.noto_kufi_arabic
            w <= 600 -> R.font.noto_kufi_arabic_500
            w <= 750 -> R.font.noto_kufi_arabic_700
            else -> R.font.noto_kufi_arabic_800
        }
        "amiri" -> if (w >= 600) R.font.amiri_700 else R.font.amiri
        else -> when { // cairo
            w <= 350 -> R.font.cairo_300
            w <= 450 -> R.font.cairo
            w <= 600 -> R.font.cairo_500
            w <= 750 -> R.font.cairo_700
            else -> R.font.cairo_800
        }
    }
}

private fun weightTargetFor(baseWeight: Int, weightKey: String): Int = when (weightKey) {
    "light" -> when {
        baseWeight <= 400 -> 300
        baseWeight <= 500 -> 300
        baseWeight <= 600 -> 400
        baseWeight <= 700 -> 500
        else -> 700
    }
    "medium" -> when {
        baseWeight <= 400 -> 500
        baseWeight <= 500 -> 500
        baseWeight <= 600 -> 700
        baseWeight <= 700 -> 700
        else -> 800
    }
    "bold" -> when {
        baseWeight <= 500 -> 700
        baseWeight <= 600 -> 700
        else -> 800
    }
    "extrabold" -> 800
    else -> baseWeight // normal
}

private fun composeWeight(numeric: Int): FontWeight = when {
    numeric <= 350 -> FontWeight.Light
    numeric <= 450 -> FontWeight.Normal
    numeric <= 550 -> FontWeight.Medium
    numeric <= 650 -> FontWeight.SemiBold
    numeric <= 750 -> FontWeight.Bold
    else -> FontWeight.ExtraBold
}

fun buildFontFamily(familyKey: String, weightKey: String = "normal"): FontFamily {
    val wLight = weightTargetFor(300, weightKey)
    val wNormal = weightTargetFor(400, weightKey)
    val wMedium = weightTargetFor(500, weightKey)
    val wSemiBold = weightTargetFor(600, weightKey)
    val wBold = weightTargetFor(700, weightKey)
    val wExtraBold = weightTargetFor(800, weightKey)
    return FontFamily(
        Font(fontResFor(familyKey, wLight), FontWeight.Light),
        Font(fontResFor(familyKey, wNormal), FontWeight.Normal),
        Font(fontResFor(familyKey, wMedium), FontWeight.Medium),
        Font(fontResFor(familyKey, wSemiBold), FontWeight.SemiBold),
        Font(fontResFor(familyKey, wBold), FontWeight.Bold),
        Font(fontResFor(familyKey, wExtraBold), FontWeight.ExtraBold)
    )
}

fun buildSingleWeightPreviewFont(familyKey: String, weightNumeric: Int): FontFamily =
    FontFamily(Font(fontResFor(familyKey, weightNumeric), FontWeight.Normal))

fun buildYafaceTypography(
    familyKey: String = "cairo",
    weightKey: String = "normal"
): Typography {
    val family = buildFontFamily(familyKey, weightKey)
    val baseBody = composeWeight(weightTargetFor(400, weightKey))
    val baseMedium = composeWeight(weightTargetFor(500, weightKey))
    val baseSemiBold = composeWeight(weightTargetFor(600, weightKey))
    val baseBold = composeWeight(weightTargetFor(700, weightKey))
    val baseExtraBold = composeWeight(weightTargetFor(800, weightKey))
    return Typography(
        displaySmall = TextStyle(
            fontFamily = family,
            fontWeight = baseExtraBold,
            fontSize = 26.sp,
            lineHeight = 32.sp
        ),
        headlineSmall = TextStyle(
            fontFamily = family,
            fontWeight = baseBold,
            fontSize = 20.sp,
            lineHeight = 28.sp
        ),
        titleLarge = TextStyle(
            fontFamily = family,
            fontWeight = baseBold,
            fontSize = 18.sp,
            lineHeight = 24.sp
        ),
        titleMedium = TextStyle(
            fontFamily = family,
            fontWeight = baseBold,
            fontSize = 15.sp,
            lineHeight = 22.sp
        ),
        titleSmall = TextStyle(
            fontFamily = family,
            fontWeight = baseSemiBold,
            fontSize = 13.sp,
            lineHeight = 18.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = family,
            fontWeight = baseBody,
            fontSize = 14.sp,
            lineHeight = 20.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = family,
            fontWeight = baseBody,
            fontSize = 13.sp,
            lineHeight = 18.sp
        ),
        bodySmall = TextStyle(
            fontFamily = family,
            fontWeight = baseBody,
            fontSize = 11.sp,
            lineHeight = 16.sp
        ),
        labelLarge = TextStyle(
            fontFamily = family,
            fontWeight = baseBold,
            fontSize = 13.sp,
            lineHeight = 18.sp
        ),
        labelMedium = TextStyle(
            fontFamily = family,
            fontWeight = baseSemiBold,
            fontSize = 12.sp,
            lineHeight = 16.sp
        ),
        labelSmall = TextStyle(
            fontFamily = family,
            fontWeight = baseMedium,
            fontSize = 10.sp,
            lineHeight = 14.sp
        )
    )
}

val CairoFontFamily: FontFamily = buildFontFamily("cairo", "normal")
val YafaceTypography: Typography = buildYafaceTypography("cairo", "normal")
