package com.example.torchvignette

import android.content.Context
import android.graphics.*
import android.view.View

class VignetteView(context: Context) : View(context) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var gradient: RadialGradient? = null

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0) {
            val centerX = w / 2f
            val centerY = h / 2f
            val radius = maxOf(w, h) * 0.72f

            // Sfuma dal trasparente al centro fino al bianco semitrasparente sui bordi
            gradient = RadialGradient(
                centerX,
                centerY,
                radius,
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.TRANSPARENT,
                    Color.argb(90, 255, 255, 255),  // Bianco leggero
                    Color.argb(190, 255, 255, 255)  // Bianco più intenso sul bordo estremo
                ),
                floatArrayOf(0f, 0.68f, 0.88f, 1f),
                Shader.TileMode.CLAMP
            )
            paint.shader = gradient
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
    }
}
