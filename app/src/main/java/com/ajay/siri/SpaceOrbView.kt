package com.ajay.siri

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class SpaceOrbView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.6f
        color = Color.parseColor("#557DD3FC")
    }
    private val orbitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.8f
        color = Color.parseColor("#387DD3FC")
    }
    private val nodePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#BAE6FD")
    }
    private val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FFFFFF")
    }
    private val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#B8FFFFFF")
    }

    private val stars = Random(77).let { r ->
        List(70) { Triple(r.nextFloat(), r.nextFloat(), 1.1f + r.nextFloat() * 2.5f) }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        for ((nx, ny, rad) in stars) {
            canvas.drawCircle(nx * w, ny * h, rad, starPaint)
        }

        val cx = w / 2f
        val cy = h / 2f
        val baseR = minOf(w, h) * 0.42f

        glowPaint.shader = RadialGradient(
            cx, cy, baseR * 1.15f,
            intArrayOf(
                Color.parseColor("#FFFFFF"),
                Color.parseColor("#38BDF8"),
                Color.parseColor("#1D4ED8"),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.22f, 0.58f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, baseR * 1.15f, glowPaint)

        val nodes = 36
        val innerR = baseR * 0.26f
        val outerR = baseR * 0.62f
        for (i in 0 until nodes) {
            val a1 = (i * 2.0 * Math.PI / nodes)
            val a2 = ((i + 1) * 2.0 * Math.PI / nodes)
            val x1 = cx + (cos(a1) * innerR).toFloat()
            val y1 = cy + (sin(a1) * innerR).toFloat()
            val x2 = cx + (cos(a2) * outerR).toFloat()
            val y2 = cy + (sin(a2) * outerR).toFloat()
            canvas.drawLine(x1, y1, x2, y2, linePaint)
            canvas.drawCircle(x2, y2, 3.2f, nodePaint)
        }

        canvas.save()
        canvas.rotate(-15f, cx, cy)
        canvas.drawOval(cx - baseR * 1.35f, cy - baseR * 0.34f, cx + baseR * 1.35f, cy + baseR * 0.34f, orbitPaint)
        canvas.restore()

        canvas.save()
        canvas.rotate(16f, cx, cy)
        canvas.drawOval(cx - baseR * 1.12f, cy - baseR * 0.25f, cx + baseR * 1.12f, cy + baseR * 0.25f, orbitPaint)
        canvas.restore()

        canvas.drawCircle(cx, cy, baseR * 0.13f, corePaint)
    }
}
