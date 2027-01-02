package com.example.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pure Canvas bitmap renderers for crisp home-screen widget charts, dials,
 * EQ rails, waveforms, and dual radial arc gauges.
 */
object WidgetCanvasRenderer {

    /**
     * 7-dot emerald green dial matching the center playback percentage widget.
     */
    fun drawDialDots(progressFraction: Float, widthPx: Int = 520, heightPx: Int = 156): Bitmap {
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cy = heightPx / 2f
        val cx = widthPx / 2f
        val clamped = progressFraction.coerceIn(0f, 1f)

        // Subtle outer halo behind active center orb
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, heightPx * 0.48f,
                intArrayOf(WidgetPalette.AccentGreenGlow, 0x0034D36A),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, heightPx * 0.48f, ringPaint)

        // Translucent outline ring around the central dot
        val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x33FFFFFF
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        canvas.drawCircle(cx, cy, heightPx * 0.42f, outlinePaint)

        val radii = floatArrayOf(13f, 20f, 30f, 44f, 30f, 20f, 13f)
        val offsets = floatArrayOf(-205f, -152f, -88f, 0f, 88f, 152f, 205f)
        val activeCount = (clamped * radii.size).roundToInt().coerceIn(0, radii.size)

        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        for (i in radii.indices) {
            val x = cx + offsets[i]
            val r = radii[i]
            val isCenter = i == 3
            val isFilled = i < activeCount || (isCenter && clamped > 0f) || (isCenter && clamped == 0f)
            if (isCenter) {
                dotPaint.shader = RadialGradient(
                    x, cy - r * 0.2f, r * 1.15f,
                    intArrayOf(0xFF7AF2A0.toInt(), WidgetPalette.AccentGreen, 0xFF145E30.toInt()),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
            } else if (isFilled) {
                dotPaint.shader = RadialGradient(
                    x, cy - r * 0.2f, r * 1.1f,
                    intArrayOf(WidgetPalette.AccentGreen, 0xFF113F22.toInt()),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP
                )
            } else {
                dotPaint.shader = RadialGradient(
                    x, cy - r * 0.2f, r * 1.1f,
                    intArrayOf(0xFF3E3E46.toInt(), 0xFF1A1A1F.toInt()),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(x, cy, r, dotPaint)
        }
        return bmp
    }

    /**
     * Vertical EQ capsule bars colored red/green/blue reflecting real saved
     * equalizer bands and audio processing toggles.
     */
    fun drawEqualizerRails(
        eqBassDb: Float,
        eqMidDb: Float,
        eqTrebleDb: Float,
        normalizeEnabled: Boolean,
        automixEnabled: Boolean,
        widthPx: Int = 520,
        heightPx: Int = 220
    ): Bitmap {
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val barCount = 12
        val padX = 24f
        val topY = 16f
        val bottomY = heightPx - 18f
        val railH = bottomY - topY
        val step = (widthPx - padX * 2f) / (barCount - 1)
        val railW = 12f

        val bassNorm = ((eqBassDb + 20f) / 40f).coerceIn(0.12f, 0.96f)
        val midNorm = ((eqMidDb + 20f) / 40f).coerceIn(0.12f, 0.96f)
        val trebleNorm = ((eqTrebleDb + 20f) / 40f).coerceIn(0.12f, 0.96f)
        val boostNorm = if (normalizeEnabled) 0.14f else 0f
        val mixNorm = if (automixEnabled) 0.12f else 0f

        val railPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = WidgetPalette.TrackRail
            style = Paint.Style.FILL
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

        val levels = floatArrayOf(
            0f,
            (bassNorm * 0.65f).coerceIn(0f, 1f),
            (bassNorm + 0.06f).coerceIn(0.12f, 0.95f),
            (bassNorm * 0.85f + midNorm * 0.2f).coerceIn(0.12f, 0.95f),
            (midNorm + boostNorm).coerceIn(0.15f, 0.98f),
            (midNorm + 0.10f + mixNorm).coerceIn(0.18f, 0.98f),
            (midNorm * 0.55f + trebleNorm * 0.45f).coerceIn(0.15f, 0.95f),
            (trebleNorm + boostNorm).coerceIn(0.12f, 0.95f),
            (trebleNorm * 0.72f).coerceIn(0.10f, 0.92f),
            (trebleNorm * 0.35f).coerceIn(0f, 0.70f),
            0f,
            0f
        )

        val colors = intArrayOf(
            WidgetPalette.TrackRail,
            WidgetPalette.AccentAmber,
            WidgetPalette.AccentRed,
            WidgetPalette.AccentGreen,
            WidgetPalette.AccentGreen,
            WidgetPalette.AccentGreen,
            WidgetPalette.AccentBlue,
            WidgetPalette.AccentGreen,
            WidgetPalette.AccentBlue,
            WidgetPalette.AccentGreen,
            WidgetPalette.TrackRail,
            WidgetPalette.TrackRail
        )

        for (i in 0 until barCount) {
            val cx = padX + i * step
            val railRect = RectF(cx - railW / 2f, topY, cx + railW / 2f, bottomY)
            canvas.drawRoundRect(railRect, railW / 2f, railW / 2f, railPaint)

            val lv = levels[i]
            if (lv > 0.05f) {
                val fillTop = bottomY - (railH * lv)
                fillPaint.color = colors[i]
                val fillRect = RectF(cx - railW / 2f, fillTop, cx + railW / 2f, bottomY)
                canvas.drawRoundRect(fillRect, railW / 2f, railW / 2f, fillPaint)
            }
        }
        return bmp
    }

    /**
     * Compact crisp white audio waveform bars for the queue/listening pill widget.
     */
    fun drawCompactWaveform(isPlaying: Boolean, widthPx: Int = 200, heightPx: Int = 64): Bitmap {
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val heights = floatArrayOf(
            0.22f, 0.34f, 0.56f, 0.32f, 0.86f, 0.60f, 0.94f, 0.48f,
            0.78f, 0.42f, 0.64f, 0.28f, 0.46f, 0.24f, 0.30f, 0.20f
        )
        val barCount = heights.size
        val step = widthPx.toFloat() / barCount
        val barW = (step * 0.45f).coerceAtLeast(3.5f)
        val cy = heightPx / 2f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        for (i in 0 until barCount) {
            val cx = i * step + step / 2f
            val h = heightPx * heights[i] * (if (isPlaying) 1f else 0.72f)
            paint.color = if (i < 10) WidgetPalette.InkLight else WidgetPalette.InkDim
            canvas.drawRoundRect(
                RectF(cx - barW / 2f, cy - h / 2f, cx + barW / 2f, cy + h / 2f),
                barW / 2f,
                barW / 2f,
                paint
            )
        }
        return bmp
    }

    /**
     * Sky-blue progress waveform scrubber bars for the 4x1 waveform capsule widget.
     */
    fun drawBlueWaveform(progressFraction: Float, widthPx: Int = 360, heightPx: Int = 68): Bitmap {
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val heights = floatArrayOf(
            0.24f, 0.36f, 0.28f, 0.48f, 0.62f, 0.38f, 0.84f, 0.52f, 0.96f, 0.66f,
            0.44f, 0.72f, 0.58f, 0.88f, 0.42f, 0.92f, 0.70f, 0.54f, 0.82f, 0.64f,
            0.38f, 0.74f, 0.52f, 0.36f, 0.44f, 0.28f, 0.34f, 0.22f
        )
        val clamped = progressFraction.coerceIn(0f, 1f)
        val playedIdx = (clamped * heights.size).roundToInt()
        val step = widthPx.toFloat() / heights.size
        val barW = (step * 0.46f).coerceAtLeast(3.5f)
        val cy = heightPx / 2f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

        for (i in heights.indices) {
            val cx = i * step + step / 2f
            val h = heightPx * heights[i]
            paint.color = if (i < playedIdx) WidgetPalette.AccentBlue else WidgetPalette.InkDim
            canvas.drawRoundRect(
                RectF(cx - barW / 2f, cy - h / 2f, cx + barW / 2f, cy + h / 2f),
                barW / 2f,
                barW / 2f,
                paint
            )
        }
        return bmp
    }

    /**
     * Golden listening statistic sparkline chart with dashed average guideline
     * and peak pill callout. Draws flat subtle baseline if no plays exist yet.
     */
    fun drawStatsSparkline(
        values: List<Float>,
        peakLabel: String,
        widthPx: Int = 420,
        heightPx: Int = 220
    ): Bitmap {
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val padX = 20f
        val padTop = 44f
        val padBottom = 26f
        val chartW = widthPx - padX * 2f
        val chartH = heightPx - padTop - padBottom

        // Dashed average midline
        val avgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x33FFFFFF
            strokeWidth = 2f
            pathEffect = DashPathEffect(floatArrayOf(10f, 10f), 0f)
        }
        val midY = padTop + chartH * 0.56f
        canvas.drawLine(padX, midY, widthPx - padX, midY, avgPaint)

        val ptsData = if (values.size >= 2 && values.any { it > 0f }) values else listOf(0f, 0f, 0f, 0f, 0f)
        val maxVal = (ptsData.maxOrNull() ?: 1f).coerceAtLeast(1f)
        val stepX = chartW / (ptsData.size - 1).coerceAtLeast(1)

        val linePath = Path()
        val fillPath = Path()
        var peakX = widthPx / 2f
        var peakY = midY
        var maxSeen = -1f

        ptsData.forEachIndexed { idx, v ->
            val x = padX + idx * stepX
            val norm = (v / maxVal).coerceIn(0f, 1f)
            val y = if (values.any { it > 0f }) {
                padTop + chartH * (1f - norm * 0.88f)
            } else {
                midY
            }
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, heightPx - padBottom)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
            if (v > maxSeen) {
                maxSeen = v
                peakX = x
                peakY = y
            }
        }
        fillPath.lineTo(widthPx - padX, heightPx - padBottom)
        fillPath.close()

        val areaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, padTop, 0f, heightPx - padBottom,
                intArrayOf(0x40F5C443, 0x00F5C443),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
            style = Paint.Style.FILL
        }
        canvas.drawPath(fillPath, areaPaint)

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = WidgetPalette.AccentAmber
            style = Paint.Style.STROKE
            strokeWidth = 5f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        canvas.drawPath(linePath, linePaint)

        if (peakLabel.isNotBlank() && values.any { it > 0f }) {
            val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = WidgetPalette.InkDark
                textSize = 22f
                isFakeBoldText = true
                textAlign = Paint.Align.CENTER
            }
            val tw = pillTextPaint.measureText(peakLabel) + 28f
            val th = 34f
            val px = peakX.coerceIn(tw / 2f + 10f, widthPx - tw / 2f - 10f)
            val py = (peakY - 40f).coerceAtLeast(8f)
            val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = WidgetPalette.InnerPillWhite
                style = Paint.Style.FILL
            }
            canvas.drawRoundRect(RectF(px - tw / 2f, py, px + tw / 2f, py + th), th / 2f, th / 2f, pillPaint)
            canvas.drawText(peakLabel, px, py + 24.5f, pillTextPaint)
        }
        return bmp
    }

    /**
     * Horizontal multi-color pill-bar chart for the Favorites card.
     */
    fun drawFavoritesBars(values: List<Float>, widthPx: Int = 460, heightPx: Int = 200): Bitmap {
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = WidgetPalette.TrackRail
            strokeWidth = 2f
        }
        val rows = 4
        val padY = 18f
        val padX = 14f
        val rowGap = (heightPx - padY * 2f) / rows
        for (i in 0..rows) {
            val y = padY + i * rowGap
            canvas.drawLine(padX, y, widthPx - padX, y, gridPaint)
        }

        val palette = intArrayOf(
            WidgetPalette.AccentRed,
            WidgetPalette.AccentGreen,
            WidgetPalette.AccentBlue,
            WidgetPalette.AccentAmber
        )
        val hasReal = values.any { it > 0f }
        val maxVal = (values.maxOrNull() ?: 1f).coerceAtLeast(1f)
        val usableW = widthPx - padX * 2f - 28f
        val barH = (rowGap * 0.48f).coerceAtLeast(14f)
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

        for (r in 0 until rows) {
            val raw = values.getOrNull(r) ?: 0f
            val norm = if (hasReal && raw > 0f) (raw / maxVal).coerceIn(0.18f, 0.94f) else 0.14f
            val barW = usableW * norm * 0.72f
            val startOffset = (r * 0.18f % 0.42f) * (usableW - barW).coerceAtLeast(0f)
            val left = padX + 12f + startOffset
            val cy = padY + r * rowGap + rowGap / 2f
            barPaint.color = if (hasReal && raw > 0f) palette[r % palette.size] else WidgetPalette.TrackRail
            canvas.drawRoundRect(
                RectF(left, cy - barH / 2f, left + barW, cy + barH / 2f),
                barH / 2f,
                barH / 2f,
                barPaint
            )
        }
        return bmp
    }

    /**
     * Emerald green radial arc gauge (for Volume % and Track/Offline Progress %).
     */
    fun drawArcGauge(
        fraction: Float,
        isLeft: Boolean,
        sizePx: Int = 200
    ): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val pad = 18f
        val rect = RectF(pad, pad, sizePx - pad, sizePx - pad)
        val stroke = 12f

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = WidgetPalette.TrackRail
            style = Paint.Style.STROKE
            strokeWidth = stroke
            strokeCap = Paint.Cap.ROUND
        }
        val activePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = WidgetPalette.AccentGreen
            style = Paint.Style.STROKE
            strokeWidth = stroke
            strokeCap = Paint.Cap.ROUND
        }
        val clamped = fraction.coerceIn(0f, 1f)
        if (isLeft) {
            // Left arc curving on left side
            canvas.drawArc(rect, 110f, 185f, false, trackPaint)
            canvas.drawArc(rect, 110f, 185f * clamped, false, activePaint)
        } else {
            // Right arc curving on right side
            canvas.drawArc(rect, 70f, -185f, false, trackPaint)
            canvas.drawArc(rect, 70f, -185f * clamped, false, activePaint)
        }
        return bmp
    }

    /**
     * Golden/amber progress line with slate track and metallic circular thumb
     * matching the white Hero Player widget card.
     */
    fun drawAmberScrubber(
        progressFraction: Float,
        widthPx: Int = 520,
        heightPx: Int = 40
    ): Bitmap {
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cy = heightPx / 2f
        val thumbR = 13f
        val startX = thumbR + 2f
        val endX = widthPx - thumbR - 2f
        val trackW = (endX - startX).coerceAtLeast(1f)
        val clamped = progressFraction.coerceIn(0f, 1f)
        val thumbX = startX + trackW * clamped

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFD1D5DB.toInt()
            strokeWidth = 6f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(startX, cy, endX, cy, trackPaint)

        val activePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = WidgetPalette.AccentAmber
            strokeWidth = 6f
            strokeCap = Paint.Cap.ROUND
        }
        if (thumbX > startX) {
            canvas.drawLine(startX, cy, thumbX, cy, activePaint)
        }

        val thumbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                thumbX - thumbR, cy - thumbR, thumbX + thumbR, cy + thumbR,
                intArrayOf(0xFFE5E7EB.toInt(), 0xFF6B7280.toInt(), 0xFFF3F4F6.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawCircle(thumbX, cy, thumbR, thumbPaint)
        canvas.drawCircle(thumbX, cy, thumbR, borderPaint)
        return bmp
    }

    fun formatMmSs(ms: Long): String {
        val totalSec = (abs(ms) / 1000L).coerceAtLeast(0L)
        val mins = totalSec / 60L
        val secs = totalSec % 60L
        return "$mins:${secs.toString().padStart(2, '0')}"
    }
}
