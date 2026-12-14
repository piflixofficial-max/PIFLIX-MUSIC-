package com.example.player

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.compose.ui.graphics.Color
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min

data class ArtworkGlowColors(
    val dominant: Color,
    val accent: Color
)

object ArtworkColorExtractor {

    suspend fun extract(
        context: Context,
        imageLoader: ImageLoader,
        model: Any?,
        fallbackPrimary: Color,
        fallbackAccent: Color
    ): ArtworkGlowColors = withContext(Dispatchers.Default) {
        if (model == null) return@withContext ArtworkGlowColors(fallbackPrimary, fallbackAccent)
        val bitmap: Bitmap = runCatching {
            val request = ImageRequest.Builder(context)
                .data(model)
                .size(64, 64)
                .allowHardware(false)
                .build()
            val result = imageLoader.execute(request) as? SuccessResult
            (result?.drawable as? BitmapDrawable)?.bitmap
        }.getOrNull() ?: return@withContext ArtworkGlowColors(fallbackPrimary, fallbackAccent)

        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        var count = 0L

        var bestSatScore = -1f
        var bestR = 229
        var bestG = 9
        var bestB = 20

        val w = bitmap.width
        val h = bitmap.height
        val stepX = max(1, w / 16)
        val stepY = max(1, h / 16)

        for (y in 0 until h step stepY) {
            for (x in 0 until w step stepX) {
                val px = bitmap.getPixel(x, y)
                val alpha = (px ushr 24) and 0xFF
                if (alpha < 128) continue
                val r = (px ushr 16) and 0xFF
                val g = (px ushr 8) and 0xFF
                val b = px and 0xFF

                rSum += r
                gSum += g
                bSum += b
                count++

                val maxC = max(r, max(g, b)) / 255f
                val minC = min(r, min(g, b)) / 255f
                val lum = (maxC + minC) * 0.5f
                val sat = if (maxC == minC) 0f else (maxC - minC) / (1f - kotlin.math.abs(2f * lum - 1f))
                val score = sat * (1f - kotlin.math.abs(lum - 0.52f))
                if (score > bestSatScore && maxC > 0.18f) {
                    bestSatScore = score
                    bestR = r
                    bestG = g
                    bestB = b
                }
            }
        }

        if (count == 0L) return@withContext ArtworkGlowColors(fallbackPrimary, fallbackAccent)
        val dom = Color(
            red = (rSum / count).toInt().coerceIn(20, 220),
            green = (gSum / count).toInt().coerceIn(16, 220),
            blue = (bSum / count).toInt().coerceIn(20, 220)
        )
        val acc = if (bestSatScore > 0.15f) {
            Color(bestR, bestG, bestB)
        } else {
            fallbackAccent
        }
        ArtworkGlowColors(dominant = dom, accent = acc)
    }
}
