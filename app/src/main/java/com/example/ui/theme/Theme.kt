package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

fun parseHexColor(hex: String, fallback: Color = NavBlue): Color {
    return try {
        val clean = hex.trim().removePrefix("#")
        val value = when (clean.length) {
            6 -> "FF$clean".toLong(16)
            8 -> clean.toLong(16)
            else -> return fallback
        }
        Color(value)
    } catch (_: Exception) {
        fallback
    }
}

fun Color.darken(factor: Float = 0.72f): Color = Color(
    red = (red * factor).coerceIn(0f, 1f),
    green = (green * factor).coerceIn(0f, 1f),
    blue = (blue * factor).coerceIn(0f, 1f),
    alpha = alpha
)

@Composable
fun themeHeaderBrush(): Brush {
    val primary = MaterialTheme.colorScheme.primary
    return Brush.verticalGradient(listOf(primary, primary.darken(0.70f)))
}

@Composable
fun themeHeaderHorizontalBrush(): Brush {
    val primary = MaterialTheme.colorScheme.primary
    return Brush.horizontalGradient(listOf(primary, primary.darken(0.70f)))
}

private fun yafaceLightColors(primary: Color) = lightColorScheme(
    primary = primary,
    onPrimary = Color.White,
    primaryContainer = lerp(Color.White, primary, 0.16f),
    onPrimaryContainer = primary.darken(0.55f),
    secondary = primary.darken(0.80f),
    onSecondary = Color.White,
    secondaryContainer = lerp(Color.White, primary, 0.12f),
    onSecondaryContainer = primary.darken(0.60f),
    tertiary = GreenSuccess,
    onTertiary = Color.White,
    tertiaryContainer = GreenContainer,
    onTertiaryContainer = GreenSuccess,
    background = lerp(AppBgLight, primary, 0.09f),
    onBackground = TextPrimaryLight,
    surface = SurfaceLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = lerp(SurfaceMutedLight, primary, 0.09f),
    onSurfaceVariant = TextMutedLight,
    outline = LineLight,
    outlineVariant = primary.copy(alpha = 0.45f),
    error = RedDanger,
    onError = Color.White,
    errorContainer = RedContainer,
    onErrorContainer = RedDanger
)

private fun yafaceDarkColors(primary: Color) = darkColorScheme(
    primary = primary,
    onPrimary = Color.White,
    primaryContainer = lerp(AppBgDark, primary, 0.34f),
    onPrimaryContainer = Color(0xFFEAF3FF),
    secondary = lerp(Color.White, primary, 0.45f),
    onSecondary = Color(0xFF0F172A),
    secondaryContainer = lerp(SurfaceDark, primary, 0.25f),
    onSecondaryContainer = TextPrimaryDark,
    tertiary = Color(0xFF34D399),
    onTertiary = Color(0xFF064E3B),
    background = lerp(AppBgDark, primary, 0.15f),
    onBackground = TextPrimaryDark,
    surface = lerp(SurfaceDark, primary, 0.08f),
    onSurface = TextPrimaryDark,
    surfaceVariant = lerp(SurfaceMutedDark, primary, 0.15f),
    onSurfaceVariant = TextMutedDark,
    outline = LineDark,
    outlineVariant = primary.copy(alpha = 0.58f),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF5A1D22),
    onErrorContainer = Color(0xFFFECACA)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = false,
    primaryHex: String = "#07549B",
    frameShape: String = "rounded",
    language: String = "ar",
    fontFamily: String = "cairo",
    fontWeight: String = "normal",
    content: @Composable () -> Unit
) {
    val primary = parseHexColor(primaryHex, NavBlue)
    val colors = if (darkTheme) yafaceDarkColors(primary) else yafaceLightColors(primary)
    val typography = remember(fontFamily, fontWeight) {
        buildYafaceTypography(fontFamily, fontWeight)
    }
    val cornerDp = when (frameShape) {
        "square" -> 4.dp
        "soft" -> 10.dp
        "round" -> 22.dp
        else -> 15.dp
    }
    val shapes = Shapes(
        small = RoundedCornerShape((cornerDp - 5.dp).coerceAtLeast(2.dp)),
        medium = RoundedCornerShape(cornerDp),
        large = RoundedCornerShape(cornerDp + 3.dp)
    )
    val direction = if (language == "en") LayoutDirection.Ltr else LayoutDirection.Rtl

    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        MaterialTheme(
            colorScheme = colors,
            typography = typography,
            shapes = shapes,
            content = content
        )
    }
}
