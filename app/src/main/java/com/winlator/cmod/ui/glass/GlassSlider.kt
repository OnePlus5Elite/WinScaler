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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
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
    val thumbRadius = 8.dp
    val trackHeight = 4.dp
    val padPx = with(density) { thumbRadius.toPx() }
    val thumbPx = with(density) { thumbRadius.toPx() }
    val trackPx = with(density) { trackHeight.toPx() }
    val range = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val stepCount = if (steps > 0) steps + 1 else 0
    val step = if (stepCount > 0) range / stepCount else 0f
    var dragging by remember { mutableStateOf(false) }
    var pressed by remember { mutableStateOf(false) }
    val motionSpec = if (animEnabled) spring<Float>(dampingRatio = 0.65f, stiffness = 350f) else snap()
    val pressScale by animateFloatAsState(targetValue = if (pressed || dragging) 1.15f else 1f, animationSpec = motionSpec, label = "sliderPress")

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
                onValueChange(valueAt(change.position.x, size.width.toFloat()))
            },
            onDragEnd = { dragging = false; pressed = false; onValueChangeFinished?.invoke() },
            onDragCancel = { dragging = false; pressed = false; onValueChangeFinished?.invoke() }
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
            // GameHub 7.0.1 flat slider: dark graphite rail, accent fill, solid light thumb.
            val inactive = Color(0xFF2C2C2E)
            val active = if (enabled) accent else accent.copy(alpha = 0.38f)
            drawRoundRect(color = inactive, topLeft = Offset(padPx, trackTop), size = Size(usable, trackPx), cornerRadius = CornerRadius(trackPx / 2f))
            drawRoundRect(
                color = active,
                topLeft = Offset(padPx, trackTop),
                size = Size((thumbX - padPx).coerceAtLeast(0f), trackPx),
                cornerRadius = CornerRadius(trackPx / 2f)
            )
            drawCircle(
                color = if (enabled) Color(0xFFF0F0F0) else Color(0xFFA1A1A6),
                radius = thumbPx * pressScale,
                center = Offset(thumbX, centerY)
            )
        }
    }
}
