package com.winlator.cmod.ui.glass

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

@Composable
fun GlassSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null
) {
    if (!GlassPrefs.enabled()) {
        Slider(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier,
            enabled = enabled,
            valueRange = valueRange,
            steps = steps,
            onValueChangeFinished = onValueChangeFinished
        )
        return
    }

    val accent = MaterialTheme.colorScheme.primary
    val density = LocalDensity.current
    val thumbRadius = 12.dp
    val trackHeight = 6.dp
    val padPx = with(density) { thumbRadius.toPx() }
    val thumbPx = with(density) { thumbRadius.toPx() }
    val trackPx = with(density) { trackHeight.toPx() }
    val strokePx = with(density) { 1.dp.toPx() }
    val shadowOffset = with(density) { 1.5.dp.toPx() }
    val range = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val stepCount = if (steps > 0) steps + 1 else 0
    val step = if (stepCount > 0) range / stepCount else 0f

    fun valueAt(x: Float, width: Float): Float {
        val usable = (width - padPx * 2f).coerceAtLeast(1f)
        val fraction = ((x - padPx) / usable).coerceIn(0f, 1f)
        var raw = valueRange.start + fraction * range
        if (step > 0f) {
            raw = valueRange.start + (Math.round((raw - valueRange.start) / step) * step)
        }
        return raw.coerceIn(valueRange.start, valueRange.endInclusive)
    }

    val gesture = if (enabled) Modifier
        .pointerInput(valueRange, steps, enabled) {
            detectTapGestures { offset ->
                onValueChange(valueAt(offset.x, size.width.toFloat()))
                onValueChangeFinished?.invoke()
            }
        }
        .pointerInput(valueRange, steps, enabled) {
            detectDragGestures(
                onDragStart = { offset -> onValueChange(valueAt(offset.x, size.width.toFloat())) },
                onDrag = { change, _ ->
                    change.consume()
                    onValueChange(valueAt(change.position.x, size.width.toFloat()))
                },
                onDragEnd = { onValueChangeFinished?.invoke() },
                onDragCancel = { onValueChangeFinished?.invoke() }
            )
        }
    else Modifier

    BoxWithConstraints(modifier.fillMaxWidth().height(40.dp).then(gesture)) {
        val width = constraints.maxWidth.toFloat()
        val usable = (width - padPx * 2f).coerceAtLeast(1f)
        val fraction = ((value - valueRange.start) / range).coerceIn(0f, 1f)
        val thumbX = padPx + usable * fraction
        Canvas(Modifier.fillMaxSize()) {
            val centerY = size.height / 2f
            val trackTop = centerY - trackPx / 2f
            val inactive = if (enabled) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.08f)
            val active = if (enabled) accent else accent.copy(alpha = 0.38f)
            drawRoundRect(
                color = inactive,
                topLeft = Offset(padPx, trackTop),
                size = Size(usable, trackPx),
                cornerRadius = CornerRadius(trackPx / 2f)
            )
            drawRoundRect(
                color = active,
                topLeft = Offset(padPx, trackTop),
                size = Size((thumbX - padPx).coerceAtLeast(0f), trackPx),
                cornerRadius = CornerRadius(trackPx / 2f)
            )
            if (enabled) {
                drawCircle(Color.Black.copy(alpha = 0.18f), thumbPx, Offset(thumbX, centerY + shadowOffset))
                drawCircle(Color.White.copy(alpha = 0.96f), thumbPx, Offset(thumbX, centerY))
                drawCircle(accent.copy(alpha = 0.45f), thumbPx, Offset(thumbX, centerY), style = Stroke(strokePx))
            } else {
                drawCircle(Color.White.copy(alpha = 0.42f), thumbPx, Offset(thumbX, centerY))
            }
        }
    }
}
