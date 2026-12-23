package com.winlator.cmod.ui.glass

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

private const val TWO_PI = (2.0 * PI).toFloat()

@Composable
fun GlassBackground(
    modifier: Modifier = Modifier,
    cover: ImageBitmap? = null,
    accent: Color = GlassTokens.tintA,
    palette: List<AmbientBlob> = GlassTokens.ambientBlobs,
    blobAlpha: Float = GlassTokens.ambientAlpha
) {
    Box(
        modifier.fillMaxSize().background(
            Brush.verticalGradient(
                0.0f to GlassTokens.backdropTop,
                0.55f to GlassTokens.backdropMid,
                1.0f to GlassTokens.backdropBottom
            )
        )
    ) {
        if (cover != null) {
            Image(
                bitmap = cover,
                contentDescription = null,
                modifier = Modifier.fillMaxSize().blur(28.dp),
                contentScale = ContentScale.Crop,
                alpha = 0.55f
            )
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)))
        } else if (rememberAmbientMotionAllowed()) {
            AnimatedAmbientBlobs(accent, palette, blobAlpha)
        } else {
            Canvas(Modifier.fillMaxSize()) {
                drawAmbientBlobs(null, accent, palette, blobAlpha)
            }
        }
    }
}

@Composable
private fun AnimatedAmbientBlobs(accent: Color, blobs: List<AmbientBlob>, alpha: Float) {
    AmbientFrameMonitor()
    val transition = rememberInfiniteTransition(label = "glassAmbient")
    val p0 by transition.animateFloat(
        0f, TWO_PI,
        infiniteRepeatable(tween(blobs.getOrNull(0)?.motionPeriodMs ?: 20_000, easing = LinearEasing), RepeatMode.Restart),
        label = "ambient0"
    )
    val p1 by transition.animateFloat(
        0f, TWO_PI,
        infiniteRepeatable(tween(blobs.getOrNull(1)?.motionPeriodMs ?: 20_000, easing = LinearEasing), RepeatMode.Restart),
        label = "ambient1"
    )
    val p2 by transition.animateFloat(
        0f, TWO_PI,
        infiniteRepeatable(tween(blobs.getOrNull(2)?.motionPeriodMs ?: 20_000, easing = LinearEasing), RepeatMode.Restart),
        label = "ambient2"
    )
    val p3 by transition.animateFloat(
        0f, TWO_PI,
        infiniteRepeatable(tween(blobs.getOrNull(3)?.motionPeriodMs ?: 20_000, easing = LinearEasing), RepeatMode.Restart),
        label = "ambient3"
    )
    val p4 by transition.animateFloat(
        0f, TWO_PI,
        infiniteRepeatable(tween(blobs.getOrNull(4)?.motionPeriodMs ?: 20_000, easing = LinearEasing), RepeatMode.Restart),
        label = "ambient4"
    )
    Canvas(Modifier.fillMaxSize()) {
        drawAmbientBlobs(floatArrayOf(p0, p1, p2, p3, p4), accent, blobs, alpha)
    }
}

/**
 * Cheap full-screen backdrop: flat base plus a handful of radial gradients. No blur and no
 * shader. When [phases] is null the blobs are drawn at fixed, non-moving positions.
 */
private fun DrawScope.drawAmbientBlobs(
    phases: FloatArray?,
    accent: Color,
    blobs: List<AmbientBlob>,
    blobAlpha: Float
) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return
    // GameHub 7.0.1 backdrop: dark graphite gradient plus low-key ambient glows only.
    drawRect(
        brush = Brush.verticalGradient(
            0.0f to GlassTokens.backdropTop,
            0.55f to GlassTokens.backdropMid,
            1.0f to GlassTokens.backdropBottom,
            startY = 0f,
            endY = h
        )
    )
    val maxRadius = max(w, h)

    blobs.forEachIndexed { index, blob ->
        val t = phases?.getOrNull(index) ?: 0f
        val center = Offset(
            x = w * (blob.centerX + sin(t + blob.phase) * blob.driftX),
            y = h * (blob.centerY + cos(t * 0.83f + blob.phase) * blob.driftY)
        )
        val radius = maxRadius * blob.radius * (0.90f + 0.10f * sin(t * 0.70f + blob.phase))
        if (radius <= 0f) return@forEachIndexed
        val hue = 0.5f + 0.5f * sin(t * 0.55f + blob.phase)
        val base = lerp(blob.colorA, blob.colorB, hue)
        val color = if (index == 1) lerp(base, accent, 0.35f) else base
        val alpha = blobAlpha * (0.85f + 0.15f * cos(t * 0.60f + blob.phase))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    color.copy(alpha = alpha),
                    color.copy(alpha = alpha * 0.50f),
                    Color.Transparent
                ),
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )
    }
}
