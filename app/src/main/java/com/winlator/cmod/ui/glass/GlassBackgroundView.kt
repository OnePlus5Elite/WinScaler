package com.winlator.cmod.ui.glass

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.toArgb

/** XML screens get the same AMOLED + ambient tint backdrop as the Compose GlassScene. */
class GlassBackgroundView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(Color.BLACK)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        drawBlob(canvas, w * 0.18f, h * 0.20f, w * 0.75f, GlassTokens.tintA, GlassTokens.tintAlpha)
        drawBlob(canvas, w * 0.85f, h * 0.35f, w * 0.65f, GlassTokens.tintB, GlassTokens.tintAlpha * 0.9f)
        drawBlob(canvas, w * 0.55f, h * 0.82f, w * 0.70f, GlassTokens.tintC, GlassTokens.tintAlpha * 0.75f)
    }

    private fun drawBlob(canvas: Canvas, x: Float, y: Float, radius: Float, color: ComposeColor, alpha: Float) {
        val argb = color.toArgb()
        val tint = Color.argb((255 * alpha).toInt(), Color.red(argb), Color.green(argb), Color.blue(argb))
        paint.shader = RadialGradient(x, y, radius, intArrayOf(tint, Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
        canvas.drawCircle(x, y, radius, paint)
    }
}
