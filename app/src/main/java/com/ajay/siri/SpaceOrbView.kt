package com.ajay.siri

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import kotlin.random.Random

class SpaceOrbView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        color = Color.parseColor("#337DD3FC")
    }
    private val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#E0F2FE")
    }
    private val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#99FFFFFF")
    }

    private val stars: List<Triple<Float, Float, Float>> = run {
        val r = Random(42)
        List(45) { Triple(r.nextFloat(), r.nextFloat(), 1.2f + r.nextFloat() * 2.4f) }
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
        val radius = minOf(w, h) * 0.42f

        glowPaint.shader = RadialGradient(
            cx, cy, radius,
            intArrayOf(
                Color.parseColor("#FFFFFF"),
                Color.parseColor("#38BDF8"),
                Color.parseColor("#1D4ED8"),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.25f, 0.65f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, radius, glowPaint)

        canvas.save()
        canvas.rotate(-14f, cx, cy)
        canvas.drawOval(cx - radius * 1.15f, cy - radius * 0.36f, cx + radius * 1.15f, cy + radius * 0.36f, ringPaint)
        canvas.restore()

        canvas.save()
        canvas.rotate(18f, cx, cy)
        canvas.drawOval(cx - radius * 0.95f, cy - radius * 0.28f, cx + radius * 0.95f, cy + radius * 0.28f, ringPaint)
        canvas.restore()

        canvas.drawCircle(cx, cy, radius * 0.14f, corePaint)
    }
}
