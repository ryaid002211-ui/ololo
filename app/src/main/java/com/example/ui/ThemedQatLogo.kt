package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.example.R
import com.example.ui.theme.darken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

private object ThemedLogoCache {
    @Volatile
    private var baseBitmap: Bitmap? = null
    private val cache = ConcurrentHashMap<Int, ImageBitmap>()

    private fun getBase(context: Context): Bitmap {
        baseBitmap?.let { return it }
        synchronized(this) {
            baseBitmap?.let { return it }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = 2
                inPreferredConfig = Bitmap.Config.ARGB_8888
                inMutable = false
            }
            val decoded = BitmapFactory.decodeResource(
                context.resources,
                R.drawable.ic_qat_pro_logo,
                opts
            ) ?: error("Missing ic_qat_pro_logo")
            baseBitmap = decoded
            return decoded
        }
    }

    fun getCached(primaryArgb: Int): ImageBitmap? = cache[primaryArgb]

    fun getOrCreate(context: Context, primaryArgb: Int): ImageBitmap {
        cache[primaryArgb]?.let { return it }
        val src = getBase(context)
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        val targetHsv = FloatArray(3)
        AndroidColor.colorToHSV(primaryArgb, targetHsv)
        val targetH = targetHsv[0]
        val targetS = targetHsv[1].coerceIn(0.45f, 0.92f)
        val targetV = targetHsv[2]
        val vScale = (targetV.coerceIn(0.56f, 0.96f) / 0.56f)

        val pxHsv = FloatArray(3)
        val outHsv = FloatArray(3)

        for (i in pixels.indices) {
            val c = pixels[i]
            val a = (c ushr 24) and 0xFF
            if (a == 0) continue

            val r = (c ushr 16) and 0xFF
            val g = (c ushr 8) and 0xFF
            val b = c and 0xFF

            AndroidColor.RGBToHSV(r, g, b, pxHsv)
            val hue = pxHsv[0]
            val sat = pxHsv[1]
            val valB = pxHsv[2]

            // Match the dark emerald-teal background & subtle circuit lines (~148°–182°),
            // leaving gold artwork (~30°–65°) and bright yellow-green leaves (~72°–132°) untouched.
            val hFactor = when {
                hue in 148f..182f -> 1f
                hue in 135f..148f -> (hue - 135f) / 13f
                hue in 182f..205f -> (205f - hue) / 23f
                else -> 0f
            }
            if (hFactor <= 0f) continue

            val sFactor = when {
                sat >= 0.28f -> 1f
                sat <= 0.10f -> 0f
                else -> (sat - 0.10f) / 0.18f
            }
            if (sFactor <= 0f) continue

            val vFactor = when {
                valB <= 0.56f -> 1f
                valB >= 0.78f -> 0f
                else -> (0.78f - valB) / 0.22f
            }
            val mask = hFactor * sFactor * vFactor
            if (mask <= 0.01f) continue

            outHsv[0] = targetH
            outHsv[1] = (targetS * (0.85f + 0.15f * sat)).coerceIn(0f, 1f)
            outHsv[2] = (valB * vScale).coerceIn(0.06f, 0.85f)

            val recolored = AndroidColor.HSVToColor(a, outHsv)
            if (mask >= 0.99f) {
                pixels[i] = recolored
            } else {
                val rr = (recolored ushr 16) and 0xFF
                val rg = (recolored ushr 8) and 0xFF
                val rb = recolored and 0xFF
                val inv = 1f - mask
                val fr = (r * inv + rr * mask).toInt().coerceIn(0, 255)
                val fg = (g * inv + rg * mask).toInt().coerceIn(0, 255)
                val fb = (b * inv + rb * mask).toInt().coerceIn(0, 255)
                pixels[i] = (a shl 24) or (fr shl 16) or (fg shl 8) or fb
            }
        }

        val outBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        outBmp.setPixels(pixels, 0, w, 0, 0, w, h)
        val img = outBmp.asImageBitmap()
        // Keep cache bounded
        if (cache.size > 12) cache.clear()
        cache[primaryArgb] = img
        return img
    }
}

@Composable
fun ThemedQatLogo(
    contentDescription: String,
    modifier: Modifier = Modifier,
    themeColor: Color = MaterialTheme.colorScheme.primary,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current
    val primaryArgb = themeColor.toArgb()
    val logoBitmap by produceState<ImageBitmap?>(
        initialValue = ThemedLogoCache.getCached(primaryArgb),
        key1 = primaryArgb
    ) {
        value = withContext(Dispatchers.Default) {
            ThemedLogoCache.getOrCreate(context, primaryArgb)
        }
    }

    val bmp = logoBitmap
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        Box(modifier = modifier.background(themeColor.darken(0.60f)))
    }
}
