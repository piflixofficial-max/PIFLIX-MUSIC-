package com.example.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.util.LruCache
import com.example.PiFlixApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.util.Collections

object WidgetArtworkLoader {
    private const val MAX_ART_BYTES = 4 * 1024 * 1024
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val artCache = LruCache<Int, Bitmap>(16)
    private val inFlightIds = Collections.synchronizedSet(mutableSetOf<Int>())

    fun getCached(trackId: Int): Bitmap? = artCache.get(trackId)

    fun requestLoad(
        context: Context,
        app: PiFlixApplication,
        trackId: Int,
        localPosterPath: String?,
        posterUrl: String?,
        onLoaded: () -> Unit
    ) {
        if (trackId <= 0 || artCache.get(trackId) != null) return
        if (!inFlightIds.add(trackId)) return
        scope.launch {
            try {
                val bmp = runCatching {
                    val localFile = localPosterPath?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }
                    if (localFile != null) {
                        localFile.inputStream().use { stream ->
                            decodeScaledBitmap(readBytesCapped(stream, MAX_ART_BYTES))
                        }
                    } else if (!posterUrl.isNullOrBlank()) {
                        val req = Request.Builder().url(posterUrl).get().build()
                        app.container.networkModule.okHttpClient.newCall(req).execute().use { resp ->
                            if (resp.isSuccessful) {
                                val body = resp.body ?: return@use null
                                if (body.contentLength() > MAX_ART_BYTES) return@use null
                                body.byteStream().use { stream ->
                                    decodeScaledBitmap(readBytesCapped(stream, MAX_ART_BYTES))
                                }
                            } else null
                        }
                    } else null
                }.getOrNull()
                if (bmp != null) {
                    artCache.put(trackId, bmp)
                    onLoaded()
                }
            } finally {
                inFlightIds.remove(trackId)
            }
        }
    }

    fun roundedBitmap(source: Bitmap, targetSizePx: Int, radiusPx: Float): Bitmap {
        val out = Bitmap.createBitmap(targetSizePx, targetSizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val scaled = Bitmap.createScaledBitmap(source, targetSizePx, targetSizePx, true)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        canvas.drawRoundRect(
            RectF(0f, 0f, targetSizePx.toFloat(), targetSizePx.toFloat()),
            radiusPx,
            radiusPx,
            paint
        )
        return out
    }

    fun topRoundedBitmap(source: Bitmap, widthPx: Int, heightPx: Int, radiusPx: Float): Bitmap {
        val out = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val srcRatio = source.width.toFloat() / source.height.coerceAtLeast(1).toFloat()
        val dstRatio = widthPx.toFloat() / heightPx.coerceAtLeast(1).toFloat()
        val cropW: Int
        val cropH: Int
        val cropX: Int
        val cropY: Int
        if (srcRatio > dstRatio) {
            cropH = source.height
            cropW = (cropH * dstRatio).toInt().coerceIn(1, source.width)
            cropX = (source.width - cropW) / 2
            cropY = 0
        } else {
            cropW = source.width
            cropH = (cropW / dstRatio).toInt().coerceIn(1, source.height)
            cropX = 0
            cropY = (source.height - cropH) / 2
        }
        val cropped = Bitmap.createBitmap(source, cropX, cropY, cropW, cropH)
        val scaled = Bitmap.createScaledBitmap(cropped, widthPx, heightPx, true)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        val path = android.graphics.Path().apply {
            addRoundRect(
                RectF(0f, 0f, widthPx.toFloat(), heightPx.toFloat()),
                floatArrayOf(radiusPx, radiusPx, radiusPx, radiusPx, 0f, 0f, 0f, 0f),
                android.graphics.Path.Direction.CW
            )
        }
        canvas.drawPath(path, paint)
        return out
    }

    fun stackedCirclesBitmap(bitmaps: List<Bitmap>, diameterPx: Int, overlapPx: Int): Bitmap {
        val count = bitmaps.size.coerceIn(1, 3)
        val totalW = diameterPx + (count - 1) * (diameterPx - overlapPx)
        val out = Bitmap.createBitmap(totalW, diameterPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = WidgetPalette.CardBg
            style = Paint.Style.FILL
        }
        val radius = diameterPx / 2f
        val innerR = radius - 3f
        for (i in 0 until count) {
            val left = i * (diameterPx - overlapPx).toFloat()
            val cx = left + radius
            canvas.drawCircle(cx, radius, radius, borderPaint)
            val src = bitmaps[i]
            val scaled = Bitmap.createScaledBitmap(src, (innerR * 2).toInt().coerceAtLeast(1), (innerR * 2).toInt().coerceAtLeast(1), true)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            }
            canvas.save()
            canvas.translate(cx - innerR, radius - innerR)
            canvas.drawCircle(innerR, innerR, innerR, paint)
            canvas.restore()
        }
        return out
    }

    fun placeholderCirclesBitmap(count: Int, diameterPx: Int, overlapPx: Int): Bitmap {
        val safeCount = count.coerceIn(1, 3)
        val totalW = diameterPx + (safeCount - 1) * (diameterPx - overlapPx)
        val out = Bitmap.createBitmap(totalW, diameterPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val shades = listOf(WidgetPalette.CardSurface, WidgetPalette.AccentGreenDim, WidgetPalette.AccentBlueDim)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = WidgetPalette.CardBg
            style = Paint.Style.FILL
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val r = diameterPx / 2f
        for (i in 0 until safeCount) {
            val cx = i * (diameterPx - overlapPx) + r
            canvas.drawCircle(cx, r, r, strokePaint)
            fillPaint.color = shades[i % shades.size]
            canvas.drawCircle(cx, r, r - 3f, fillPaint)
        }
        return out
    }

    private fun readBytesCapped(input: InputStream, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(16 * 1024)
        var total = 0
        while (true) {
            val read = input.read(buf)
            if (read <= 0) break
            total += read
            if (total > maxBytes) error("Artwork exceeds maximum size")
            out.write(buf, 0, read)
        }
        return out.toByteArray()
    }

    private fun decodeScaledBitmap(bytes: ByteArray): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        while (bounds.outWidth / sample > 240 || bounds.outHeight / sample > 240) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }
}
