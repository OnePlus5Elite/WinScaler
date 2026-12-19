package com.winlator.cmod.ui.glass

import android.provider.Settings
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.roundToInt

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
    val context = LocalContext.current
    val animEnabled = remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    }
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
    var dragging by remember { mutableStateOf(false) }
    var pressed by remember { mutableStateOf(false) }
    var dragVelocity by remember { mutableStateOf(0f) }
    val motionSpec = if (animEnabled) spring<Float>(dampingRatio = 0.65f, stiffness = 350f) else snap()
    val pressScale by animateFloatAsState(targetValue = if (pressed || dragging) 1.22f else 1f, animationSpec = motionSpec, label = "sliderPress")
    val stretch by animateFloatAsState(
        targetValue = if (dragging) (abs(dragVelocity) / 5000f).coerceIn(0f, 0.35f) else 0f,
        animationSpec = motionSpec,
        label = "sliderStretch"
    )

    fun valueAt(x: Float, width: Float): Float {
        val usable = (width - padPx * 2f).coerceAtLeast(1f)
        val fraction = ((x - padPx) / usable).coerceIn(0f, 1f)
        var raw = valueRange.start + fraction * range
        if (step > 0f) raw = valueRange.start + (((raw - valueRange.start) / step).roundToInt() * step)
        return raw.coerceIn(valueRange.start, valueRange.endInclusive)
    }

    val gesture = if (enabled) Modifier.pointerInput(valueRange, steps, enabled) {
        detectTapGestures(
            onPress = {
                pressed = true
                tryAwaitRelease()
                pressed = false
                dragVelocity = 0f
            },
            onTap = { offset ->
                onValueChange(valueAt(offset.x, size.width.toFloat()))
                onValueChangeFinished?.invoke()
            }
        )
    }.pointerInput(valueRange, steps, enabled) {
        detectDragGestures(
            onDragStart = { offset -> dragging = true; pressed = true; onValueChange(valueAt(offset.x, size.width.toFloat())) },
            onDrag = { change, dragAmount ->
                change.consume()
                dragVelocity = dragAmount.x / 0.016f
                onValueChange(valueAt(change.position.x, size.width.toFloat()))
            },
            onDragEnd = { dragging = false; pressed = false; dragVelocity = 0f; onValueChangeFinished?.invoke() },
            onDragCancel = { dragging = false; pressed = false; dragVelocity = 0f; onValueChangeFinished?.invoke() }
        )
    } else Modifier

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
            drawRoundRect(color = inactive, topLeft = Offset(padPx, trackTop), size = Size(usable, trackPx), cornerRadius = CornerRadius(trackPx / 2f))
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(active.copy(alpha = 0.75f), active, Color.White.copy(alpha = 0.35f))),
                topLeft = Offset(padPx, trackTop),
                size = Size((thumbX - padPx).coerceAtLeast(0f), trackPx),
                cornerRadius = CornerRadius(trackPx / 2f)
            )
            if (enabled) {
                val rx = thumbPx * pressScale * (1f + stretch)
                val ry = thumbPx * pressScale * (1f - stretch * 0.35f)
                drawRoundRect(Color.Black.copy(alpha = 0.18f), topLeft = Offset(thumbX - rx, centerY - ry + shadowOffset), size = Size(rx * 2, ry * 2), cornerRadius = CornerRadius(ry))
                drawRoundRect(
                    brush = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.98f), Color.White.copy(alpha = 0.86f), accent.copy(alpha = 0.45f)), center = Offset(thumbX - rx * 0.2f, centerY - ry * 0.25f), radius = rx * 1.8f),
                    topLeft = Offset(thumbX - rx, centerY - ry), size = Size(rx * 2, ry * 2), cornerRadius = CornerRadius(ry)
                )
                drawRoundRect(accent.copy(alpha = 0.45f), topLeft = Offset(thumbX - rx, centerY - ry), size = Size(rx * 2, ry * 2), cornerRadius = CornerRadius(ry), style = Stroke(strokePx))
                drawRoundRect(Color.White.copy(alpha = 0.35f), topLeft = Offset(thumbX - rx * 0.45f, centerY - ry * 0.55f), size = Size(rx * 0.55f, ry * 0.45f), cornerRadius = CornerRadius(ry))
            } else {
                drawCircle(Color.White.copy(alpha = 0.42f), thumbPx, Offset(thumbX, centerY))
            }
        }
    }
}
