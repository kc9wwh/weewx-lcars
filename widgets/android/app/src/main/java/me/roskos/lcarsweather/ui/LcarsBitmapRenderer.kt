package me.roskos.lcarsweather.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlin.math.max
import kotlin.math.min

object LcarsBitmapRenderer {

    fun renderElbow(
        widthPx: Int,
        heightPx: Int,
        railWidthPx: Float,
        barHeightPx: Float,
        outerRadiusPx: Float,
        innerRadiusPx: Float,
        topPosition: Boolean,
        fillColor: Color,
        label: String = "",
        labelColor: Color = LcarsPalette.text
    ): Bitmap {
        val w = max(4, widthPx)
        val h = max(4, heightPx)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val rW = min(railWidthPx, w.toFloat())
        val bH = min(barHeightPx, h.toFloat())
        val rOut = min(outerRadiusPx, min(w.toFloat(), h.toFloat()))
        val rIn = min(innerRadiusPx, min(max(0f, w - rW), max(0f, h - bH)))

        val path = Path()
        if (topPosition) {
            path.moveTo(rOut, 0f)
            path.lineTo(w.toFloat(), 0f)
            path.lineTo(w.toFloat(), bH)
            path.lineTo(rW + rIn, bH)
            if (rIn > 0f) {
                val innerOval = RectF(rW, bH, rW + 2f * rIn, bH + 2f * rIn)
                path.arcTo(innerOval, -90f, -90f, false)
            } else {
                path.lineTo(rW, bH)
            }
            path.lineTo(rW, h.toFloat())
            path.lineTo(0f, h.toFloat())
            path.lineTo(0f, rOut)
            if (rOut > 0f) {
                val outerOval = RectF(0f, 0f, 2f * rOut, 2f * rOut)
                path.arcTo(outerOval, 180f, 90f, false)
            } else {
                path.lineTo(0f, 0f)
            }
        } else {
            path.moveTo(rOut, h.toFloat())
            path.lineTo(w.toFloat(), h.toFloat())
            path.lineTo(w.toFloat(), h - bH)
            path.lineTo(rW + rIn, h - bH)
            if (rIn > 0f) {
                val innerOval = RectF(rW, h - bH - 2f * rIn, rW + 2f * rIn, h - bH)
                path.arcTo(innerOval, 90f, 90f, false)
            } else {
                path.lineTo(rW, h - bH)
            }
            path.lineTo(rW, 0f)
            path.lineTo(0f, 0f)
            path.lineTo(0f, h - rOut)
            if (rOut > 0f) {
                val outerOval = RectF(0f, h - 2f * rOut, 2f * rOut, h.toFloat())
                path.arcTo(outerOval, 180f, -90f, false)
            } else {
                path.lineTo(0f, h.toFloat())
            }
        }
        path.close()

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fillColor.toArgb()
            style = Paint.Style.FILL
        }
        canvas.drawPath(path, paint)

        if (label.isNotBlank()) {
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = labelColor.toArgb()
                textSize = max(14f, bH * 0.62f)
                typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
                letterSpacing = 0.08f
            }
            val yPos = if (topPosition) h - 8f else bH + 6f
            canvas.drawText(label, 12f, yPos, textPaint)
        }

        return bmp
    }

    fun renderGauge(
        widthPx: Int,
        heightPx: Int,
        valueFrac: Float?,
        loFrac: Float?,
        hiFrac: Float?,
        fillColor: Color,
        bandColor: Color,
        tickColor: Color,
        trackColor: Color,
        knobColor: Color
    ): Bitmap {
        val w = max(40, widthPx)
        val h = max(24, heightPx)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val padX = h * 0.35f
        val trackW = max(10f, w - 2f * padX)

        val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tickColor.toArgb()
            strokeWidth = max(1.5f, h * 0.045f)
        }
        val tickH = h * 0.20f
        for (i in 0..10) {
            val tx = padX + trackW * (i / 10f)
            canvas.drawLine(tx, 0f, tx, tickH, tickPaint)
        }

        val trackTop = h * 0.32f
        val trackBot = h * 0.58f
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = trackColor.toArgb()
            style = Paint.Style.FILL
        }
        canvas.drawRect(padX, trackTop, padX + trackW, trackBot, trackPaint)

        if (valueFrac != null) {
            val clamped = valueFrac.coerceIn(0f, 1f)
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = fillColor.toArgb()
                style = Paint.Style.FILL
            }
            canvas.drawRect(padX, trackTop, padX + trackW * clamped, trackBot, fillPaint)
        }

        if (loFrac != null && hiFrac != null && hiFrac >= loFrac) {
            val a = padX + trackW * loFrac.coerceIn(0f, 1f)
            val b = max(a + 4f, padX + trackW * hiFrac.coerceIn(0f, 1f))
            val bandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = bandColor.toArgb()
                style = Paint.Style.FILL
            }
            canvas.drawRect(a, h * 0.72f, b, h * 0.86f, bandPaint)
        }

        if (valueFrac != null) {
            val cx = padX + trackW * valueFrac.coerceIn(0f, 1f)
            val cy = (trackTop + trackBot) * 0.5f
            val rx = h * 0.30f
            val ry = h * 0.25f
            val knobRect = RectF(cx - rx, cy - ry, cx + rx, cy + ry)

            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.BLACK
                style = Paint.Style.FILL
            }
            val outerRect = RectF(knobRect.left - 2f, knobRect.top - 2f, knobRect.right + 2f, knobRect.bottom + 2f)
            canvas.drawOval(outerRect, borderPaint)

            val knobPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = knobColor.toArgb()
                style = Paint.Style.FILL
            }
            canvas.drawOval(knobRect, knobPaint)
        }

        return bmp
    }

    fun renderRoundedCap(
        widthPx: Int,
        heightPx: Int,
        roundLeft: Boolean,
        fillColor: Color,
        dotColor: Color? = null
    ): Bitmap {
        val w = max(8, widthPx)
        val h = max(8, heightPx)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fillColor.toArgb()
            style = Paint.Style.FILL
        }
        val r = h / 2f
        val radii = if (roundLeft) {
            floatArrayOf(r, r, 0f, 0f, 0f, 0f, r, r)
        } else {
            floatArrayOf(0f, 0f, r, r, r, r, 0f, 0f)
        }
        val path = Path().apply {
            addRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), radii, Path.Direction.CW)
        }
        canvas.drawPath(path, paint)

        if (dotColor != null) {
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = dotColor.toArgb()
                style = Paint.Style.FILL
            }
            canvas.drawCircle(w * 0.52f, h * 0.5f, min(w, h) * 0.16f, dotPaint)
        }
        return bmp
    }
}
