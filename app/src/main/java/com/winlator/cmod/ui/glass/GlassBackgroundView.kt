package com.winlator.cmod.ui.glass

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.PowerManager
import android.util.AttributeSet
import android.view.Choreographer
import android.view.View
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

private const val TWO_PI = (2.0 * PI).toFloat()

/**
 * XML screens get the same AMOLED + ambient tint backdrop as the Compose GlassScene. While it is
 * visible and the app is in front the five soft blobs drift slowly; a full-screen dialog, the
 * background, the simplified glass or battery saver freezes them on a still frame.
 */
class GlassBackgroundView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    private var powerSave = powerManager?.isPowerSaveMode ?: false
    private var animating = false
    private var startNanos = 0L

    private val powerReceiver = object : BroadcastReceiver() {
        override fun onReceive(receiverContext: Context?, intent: Intent?) {
            powerSave = powerManager?.isPowerSaveMode ?: false
            if (powerSave) {
                stopAnimation()
                invalidate()
            } else {
                startAnimation()
            }
        }
    }

    private val frameCallback: Choreographer.FrameCallback = Choreographer.FrameCallback { frameTimeNanos ->
        if (!shouldAnimate()) {
            stopAnimation()
            invalidate()
            return@FrameCallback
        }
        if (startNanos == 0L) startNanos = frameTimeNanos
        invalidate()
        Choreographer.getInstance().postFrameCallback(frameCallback)
    }

    init {
        setWillNotDraw(false)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        runCatching {
            context.registerReceiver(powerReceiver, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
        }
        startAnimation()
    }

    override fun onDetachedFromWindow() {
        runCatching { context.unregisterReceiver(powerReceiver) }
        stopAnimation()
        super.onDetachedFromWindow()
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (visibility == VISIBLE) startAnimation() else {
            stopAnimation()
            invalidate()
        }
    }

    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        super.onVisibilityChanged(changedView, visibility)
        if (visibility == VISIBLE) startAnimation() else {
            stopAnimation()
            invalidate()
        }
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        if (hasWindowFocus) startAnimation() else {
            stopAnimation()
            invalidate()
        }
    }

    override fun onDraw(canvas: Canvas) {
        if (!animating && shouldAnimate()) startAnimation()
        val seconds = if (animating && startNanos != 0L) (System.nanoTime() - startNanos) / 1_000_000_000f else null
        drawAmbient(canvas, seconds)
    }

    private fun shouldAnimate(): Boolean =
        isAttachedToWindow &&
            windowVisibility == VISIBLE &&
            visibility == VISIBLE &&
            !powerSave &&
            GlassPrefs.isEnabled(context) &&
            !GlassPrefs.isSimple(context) &&
            !GlassMotion.autoReduced &&
            GlassMotion.dialogsOpen == 0

    private fun startAnimation() {
        if (animating || !shouldAnimate()) return
        animating = true
        startNanos = 0L
        Choreographer.getInstance().postFrameCallback(frameCallback)
    }

    private fun stopAnimation() {
        if (!animating && startNanos == 0L) return
        animating = false
        startNanos = 0L
        Choreographer.getInstance().removeFrameCallback(frameCallback)
    }

    private fun drawAmbient(canvas: Canvas, seconds: Float?) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) {
            canvas.drawColor(GlassTokens.ambientBase.toArgb())
            return
        }
        paint.shader = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(
                GlassTokens.backdropTop.toArgb(),
                GlassTokens.backdropMid.toArgb(),
                GlassTokens.backdropBottom.toArgb()
            ),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null
        val maxRadius = max(w, h)
        GlassTokens.ambientBlobs.forEachIndexed { index, blob ->
            val t = if (seconds == null) 0f else seconds * TWO_PI * 1000f / blob.motionPeriodMs
            val x = w * (blob.centerX + sin(t + blob.phase) * blob.driftX)
            val y = h * (blob.centerY + cos(t * 0.83f + blob.phase) * blob.driftY)
            val radius = maxRadius * blob.radius * (0.90f + 0.10f * sin(t * 0.70f + blob.phase))
            if (radius <= 0f) return@forEachIndexed
            val hue = 0.5f + 0.5f * sin(t * 0.55f + blob.phase)
            val base = lerp(blob.colorA, blob.colorB, hue)
            val color = if (index == 1) lerp(base, GlassTokens.tintB, 0.35f) else base
            val alpha = GlassTokens.ambientAlpha * (0.85f + 0.15f * cos(t * 0.60f + blob.phase))
            drawBlob(canvas, x, y, radius, color, alpha)
        }
    }

    private fun drawBlob(canvas: Canvas, x: Float, y: Float, radius: Float, color: ComposeColor, alpha: Float) {
        val argb = color.toArgb()
        val bright = Color.argb((255 * alpha).toInt(), Color.red(argb), Color.green(argb), Color.blue(argb))
        val mid = Color.argb((255 * alpha * 0.50f).toInt(), Color.red(argb), Color.green(argb), Color.blue(argb))
        paint.shader = RadialGradient(
            x, y, radius,
            intArrayOf(bright, mid, Color.TRANSPARENT),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(x, y, radius, paint)
    }
}
