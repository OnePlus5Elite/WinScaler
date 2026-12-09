package com.winlator.cmod.ui.glass

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import androidx.compose.ui.graphics.toArgb
import kotlin.math.roundToInt

/**
 * The portrait bottom fade. It sits under the floating nav pill, over the scrolling content, and
 * has no hard top edge: transparent at the top and dense behind the pill.
 */
class GlassBottomScrimView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {
    private val density = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var shader: Shader? = null

    init {
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = (GlassTokens.bottomScrimHeight.value * density).roundToInt()
        setMeasuredDimension(width, height)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        shader = if (w > 0 && h > 0) {
            LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                intArrayOf(
                    GlassTokens.bottomScrimTop.toArgb(),
                    GlassTokens.bottomScrimMid.toArgb(),
                    GlassTokens.bottomScrimBottom.toArgb()
                ),
                floatArrayOf(0f, GlassTokens.bottomScrimMidStop, 1f),
                Shader.TileMode.CLAMP
            )
        } else null
    }

    override fun onDraw(canvas: Canvas) {
        val gradient = shader ?: return
        paint.shader = gradient
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
    }
}
