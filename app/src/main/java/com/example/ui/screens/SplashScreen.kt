package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ThemedQatLogo
import com.example.ui.theme.darken
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(
    onFinished: () -> Unit
) {
    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.8f) }

    val titleAlpha = remember { Animatable(0f) }
    val titleOffsetY = remember { Animatable(16f) }

    val subtitleAlpha = remember { Animatable(0f) }
    val subtitleOffsetY = remember { Animatable(12f) }

    val tagAlpha = remember { Animatable(0f) }
    val tagOffsetY = remember { Animatable(12f) }

    val loaderAlpha = remember { Animatable(0f) }
    val progress = remember { Animatable(0f) }

    val footerAlpha = remember { Animatable(0f) }

    var statusText by remember { mutableStateOf("جاري تهيئة النظام والحسابات...") }

    LaunchedEffect(Unit) {
        val popEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
        launch { logoAlpha.animateTo(1f, tween(850, easing = popEasing)) }
        launch { logoScale.animateTo(1f, tween(850, easing = popEasing)) }

        launch {
            delay(300)
            launch { titleAlpha.animateTo(1f, tween(750, easing = FastOutSlowInEasing)) }
            launch { titleOffsetY.animateTo(0f, tween(750, easing = FastOutSlowInEasing)) }
        }

        launch {
            delay(500)
            launch { subtitleAlpha.animateTo(1f, tween(750, easing = FastOutSlowInEasing)) }
            launch { subtitleOffsetY.animateTo(0f, tween(750, easing = FastOutSlowInEasing)) }
        }

        launch {
            delay(700)
            launch { tagAlpha.animateTo(1f, tween(750, easing = FastOutSlowInEasing)) }
            launch { tagOffsetY.animateTo(0f, tween(750, easing = FastOutSlowInEasing)) }
        }

        launch {
            delay(850)
            launch { loaderAlpha.animateTo(1f, tween(600, easing = FastOutSlowInEasing)) }
            launch {
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = keyframes {
                        durationMillis = 3000
                        0f at 0 using FastOutSlowInEasing
                        0.58f at 1350 using FastOutSlowInEasing
                        0.88f at 2400 using FastOutSlowInEasing
                        1f at 3000
                    }
                )
            }
        }

        launch {
            delay(1000)
            footerAlpha.animateTo(1f, tween(800, easing = FastOutSlowInEasing))
        }

        delay(1400)
        statusText = "جاري تحميل بيانات الصرافين والموردين..."

        delay(1800)
        statusText = "جاهز للعمل!"

        delay(800)
        onFinished()
    }

    val splashPrimary = MaterialTheme.colorScheme.primary
    val splashDark = splashPrimary.darken(0.64f)
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.4f

    val bgTop = if (isDark) lerp(Color(0xFF070C14), splashPrimary, 0.30f) else lerp(Color.White, splashPrimary, 0.14f)
    val bgMid = if (isDark) lerp(Color(0xFF090F1A), splashPrimary, 0.18f) else lerp(Color.White, splashPrimary, 0.08f)
    val bgBottom = if (isDark) lerp(Color(0xFF060A12), splashPrimary, 0.34f) else lerp(Color.White, splashPrimary, 0.24f)

    val titleMainColor = if (isDark) lerp(Color.White, splashPrimary, 0.14f) else splashDark
    val titleAccentColor = if (isDark) lerp(Color.White, splashPrimary, 0.45f) else splashPrimary
    val subtitleColor = if (isDark) lerp(Color.White, splashPrimary, 0.30f).copy(alpha = 0.88f) else splashPrimary.darken(0.75f).copy(alpha = 0.88f)
    val statusColor = if (isDark) lerp(Color.White, splashPrimary, 0.28f).copy(alpha = 0.82f) else splashPrimary.darken(0.72f)
    val footerMainColor = if (isDark) lerp(Color.White, splashPrimary, 0.42f) else splashPrimary
    val footerSubColor = if (isDark) lerp(Color.White, splashPrimary, 0.30f).copy(alpha = 0.78f) else splashPrimary.darken(0.70f).copy(alpha = 0.82f)

    val splashContainer = if (isDark) splashPrimary.copy(alpha = 0.24f) else MaterialTheme.colorScheme.primaryContainer
    val splashOnContainer = if (isDark) Color.White else splashDark
    val splashOutline = if (isDark) Color.White.copy(alpha = 0.32f) else splashPrimary.copy(alpha = 0.48f)
    val trackBg = if (isDark) Color.White.copy(alpha = 0.20f) else splashPrimary.copy(alpha = 0.18f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0f to bgTop,
                        0.55f to bgMid,
                        1f to bgBottom
                    )
                )
            )
            .testTag("splash_screen")
    ) {
        // Decorative translucent theme glow behind logo
        Box(
            modifier = Modifier
                .size(280.dp)
                .align(Alignment.Center)
                .offset(y = (-68).dp)
                .clip(CircleShape)
                .background(splashPrimary.copy(alpha = if (isDark) 0.20f else 0.10f))
        )
        Box(
            modifier = Modifier
                .size(206.dp)
                .align(Alignment.Center)
                .offset(y = (-68).dp)
                .clip(CircleShape)
                .background(splashPrimary.copy(alpha = if (isDark) 0.18f else 0.08f))
        )

        // Top accent gradient strip matching active theme
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(splashDark, splashPrimary, lerp(splashPrimary, Color.White, 0.35f))
                    )
                )
                .align(Alignment.TopCenter)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Logo card displaying the dynamically themed app icon artwork
                Surface(
                    modifier = Modifier
                        .size(152.dp)
                        .graphicsLayer {
                            alpha = logoAlpha.value
                            scaleX = logoScale.value
                            scaleY = logoScale.value
                        },
                    shape = RoundedCornerShape(36.dp),
                    color = splashDark,
                    border = BorderStroke(2.5.dp, if (isDark) lerp(splashPrimary, Color.White, 0.35f) else splashPrimary),
                    shadowElevation = 16.dp
                ) {
                    ThemedQatLogo(
                        contentDescription = "شعار الإداري برو للقات",
                        themeColor = splashPrimary,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = titleMainColor)) { append("الإداري ") }
                        withStyle(SpanStyle(color = titleAccentColor)) { append("برو") }
                        withStyle(SpanStyle(color = titleMainColor)) { append(" للقات") }
                    },
                    fontSize = 29.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.graphicsLayer {
                        alpha = titleAlpha.value
                        translationY = titleOffsetY.value * density
                    }
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "نظام إدارة وحسابات القات (شمال - جنوب)",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = subtitleColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.graphicsLayer {
                        alpha = subtitleAlpha.value
                        translationY = subtitleOffsetY.value * density
                    }
                )

                Spacer(modifier = Modifier.height(18.dp))

                Surface(
                    modifier = Modifier.graphicsLayer {
                        alpha = tagAlpha.value
                        translationY = tagOffsetY.value * density
                    },
                    shape = RoundedCornerShape(20.dp),
                    color = splashContainer,
                    border = BorderStroke(1.dp, splashOutline)
                ) {
                    Text(
                        text = "الشراء من الرعية شمالاً ⇄ البيع والصرافين جنوباً",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = splashOnContainer,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                    )
                }

                Spacer(modifier = Modifier.height(36.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.68f)
                        .widthIn(max = 245.dp)
                        .graphicsLayer { alpha = loaderAlpha.value },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(trackBg)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(progress.value.coerceIn(0f, 1f))
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(splashDark, splashPrimary, lerp(splashPrimary, Color.White, 0.25f))
                                    )
                                )
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = statusText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = statusColor,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .graphicsLayer { alpha = footerAlpha.value },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "تطوير وإدارة: اليافعي سوفت",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = footerMainColor,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "مهندس برمجيات: رياض اليافعي",
                    fontSize = 11.sp,
                    color = footerSubColor,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "الإصدار 2.5 - برو",
                    fontSize = 10.sp,
                    color = footerSubColor.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
