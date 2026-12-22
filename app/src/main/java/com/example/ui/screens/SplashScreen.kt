package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.*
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

        // logoPop 0.65s forwards
        launch { logoAlpha.animateTo(1f, tween(650, easing = popEasing)) }
        launch { logoScale.animateTo(1f, tween(650, easing = popEasing)) }

        // app-title fadeUp 0.55s delay 0.2s
        launch {
            delay(200)
            launch { titleAlpha.animateTo(1f, tween(550, easing = FastOutSlowInEasing)) }
            launch { titleOffsetY.animateTo(0f, tween(550, easing = FastOutSlowInEasing)) }
        }

        // app-subtitle fadeUp 0.55s delay 0.35s
        launch {
            delay(350)
            launch { subtitleAlpha.animateTo(1f, tween(550, easing = FastOutSlowInEasing)) }
            launch { subtitleOffsetY.animateTo(0f, tween(550, easing = FastOutSlowInEasing)) }
        }

        // flow-tag fadeUp 0.55s delay 0.5s
        launch {
            delay(500)
            launch { tagAlpha.animateTo(1f, tween(550, easing = FastOutSlowInEasing)) }
            launch { tagOffsetY.animateTo(0f, tween(550, easing = FastOutSlowInEasing)) }
        }

        // loader-section fadeIn 0.45s delay 0.6s & loadProgress 2s delay 0.6s
        launch {
            delay(600)
            launch { loaderAlpha.animateTo(1f, tween(450, easing = FastOutSlowInEasing)) }
            launch {
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = keyframes {
                        durationMillis = 2000
                        0f at 0 using FastOutSlowInEasing
                        0.58f at 900 using FastOutSlowInEasing
                        0.88f at 1600 using FastOutSlowInEasing
                        1f at 2000
                    }
                )
            }
        }

        // footer fadeIn 0.6s delay 0.7s
        launch {
            delay(700)
            footerAlpha.animateTo(1f, tween(600, easing = FastOutSlowInEasing))
        }

        // Status text milestones matching the HTML script
        delay(930)
        statusText = "جاري تحميل بيانات الصرافين والموردين..."

        delay(1200) // total 2130ms
        statusText = "جاهز للعمل!"

        delay(540) // total 2670ms
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0f to SplashBgTop,
                        0.60f to SplashBgMid,
                        1f to SplashBgBottom
                    )
                )
            )
            .testTag("splash_screen")
    ) {
        // Top accent bar: 6.dp horizontal emerald-to-gold gradient
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(SplashEmerald, SplashEmeraldMid, SplashGold)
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
                // Logo wrapper: 152.dp rounded 36.dp emerald gradient with 2.5.dp gold border
                Surface(
                    modifier = Modifier
                        .size(152.dp)
                        .graphicsLayer {
                            alpha = logoAlpha.value
                            scaleX = logoScale.value
                            scaleY = logoScale.value
                        },
                    shape = RoundedCornerShape(36.dp),
                    color = SplashEmerald,
                    border = BorderStroke(2.5.dp, SplashGold),
                    shadowElevation = 18.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    colorStops = arrayOf(
                                        0f to SplashEmeraldLight,
                                        0.60f to SplashEmerald,
                                        1f to SplashEmeraldDark
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_qat_pro_logo),
                            contentDescription = "شعار الإداري برو للقات",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Title: الإداري برو للقات
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = SplashEmerald)) { append("الإداري ") }
                        withStyle(SpanStyle(color = SplashGoldText)) { append("برو") }
                        withStyle(SpanStyle(color = SplashEmerald)) { append(" للقات") }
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

                // Subtitle
                Text(
                    text = "نظام إدارة وحسابات القات (شمال - جنوب)",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SplashSubtitle,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.graphicsLayer {
                        alpha = subtitleAlpha.value
                        translationY = subtitleOffsetY.value * density
                    }
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Flow tag pill
                Surface(
                    modifier = Modifier.graphicsLayer {
                        alpha = tagAlpha.value
                        translationY = tagOffsetY.value * density
                    },
                    shape = RoundedCornerShape(20.dp),
                    color = SplashEmerald.copy(alpha = 0.06f),
                    border = BorderStroke(1.dp, SplashGold.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "الشراء من الرعية شمالاً ⇄ البيع والصرافين جنوباً",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SplashTagText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                    )
                }

                Spacer(modifier = Modifier.height(36.dp))

                // Thick progress bar section (74% width, max 265.dp, 12.dp height)
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.74f)
                        .widthIn(max = 265.dp)
                        .graphicsLayer { alpha = loaderAlpha.value },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(SplashTrackBg)
                            .border(
                                width = 1.dp,
                                color = SplashEmerald.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(999.dp)
                            )
                            .padding(1.5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(progress.value.coerceIn(0f, 1f))
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(SplashEmerald, SplashEmeraldFill, SplashGold)
                                    )
                                )
                        )
                    }
                    Spacer(modifier = Modifier.height(9.dp))
                    Text(
                        text = statusText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SplashStatusText,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Footer credits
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
                    color = SplashEmerald,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "مهندس برمجيات: رياض اليافعي",
                    fontSize = 11.sp,
                    color = SplashFooterEngineer,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "الإصدار 2.5 - برو",
                    fontSize = 10.sp,
                    color = SplashFooterVersion,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 1.dp)
                )
            }
        }
    }
}
