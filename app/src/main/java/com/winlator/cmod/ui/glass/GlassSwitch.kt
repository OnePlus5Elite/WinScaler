package com.winlator.cmod.ui.glass

import android.provider.Settings
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

@Composable
fun GlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = MaterialTheme.colorScheme.primary,
    fallbackColors: SwitchColors = SwitchDefaults.colors()
) {
    if (!GlassPrefs.enabled()) {
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = modifier,
            enabled = enabled,
            colors = fallbackColors
        )
        return
    }
    val context = LocalContext.current
    val animEnabled = remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val motionSpec = if (animEnabled) spring<Float>(dampingRatio = 0.65f, stiffness = 350f) else snap()
    val progress by animateFloatAsState(targetValue = if (checked) 1f else 0f, animationSpec = motionSpec, label = "glassSwitch")
    val pressScale by animateFloatAsState(targetValue = if (pressed) 1.22f else 1f, animationSpec = motionSpec, label = "glassSwitchPress")
    val stretch by animateFloatAsState(targetValue = if (pressed) 0.18f else 0f, animationSpec = motionSpec, label = "glassSwitchStretch")
    val accent = if (tint.luminance() < 0.35f) Color.White else tint
    Box(
        modifier
            .size(52.dp, 32.dp)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                interactionSource = interaction,
                onValueChange = onCheckedChange
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.matchParentSize()) {
            val trackHeight = size.height
            val trackRadius = trackHeight * 0.5f
            val alpha = if (enabled) 1f else 0.45f
            val trackColor = if (checked) accent.copy(alpha = 0.58f * alpha) else Color.White.copy(alpha = 0.10f * alpha)
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.10f * alpha), Color.Transparent, Color.Black.copy(alpha = 0.14f * alpha))),
                cornerRadius = CornerRadius(trackRadius)
            )
            drawRoundRect(color = trackColor, cornerRadius = CornerRadius(trackRadius))
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    listOf(Color.White.copy(alpha = 0.16f * alpha), Color.Transparent, accent.copy(alpha = if (checked) 0.22f * alpha else 0f))
                ),
                cornerRadius = CornerRadius(trackRadius)
            )
            drawRoundRect(color = accent.copy(alpha = if (checked) 0.70f * alpha else 0.45f * alpha), cornerRadius = CornerRadius(trackRadius), style = Stroke(1.dp.toPx()))

            val baseRadius = trackHeight * 0.34f
            val thumbRadiusX = baseRadius * pressScale * (1f + stretch)
            val thumbRadiusY = baseRadius * pressScale * (1f - stretch * 0.35f)
            val travel = size.width - trackHeight
            val cx = trackRadius + travel * progress
            val cy = size.height * 0.5f
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.26f * alpha),
                topLeft = Offset(cx - thumbRadiusX, cy - thumbRadiusY + 1.2f),
                size = androidx.compose.ui.geometry.Size(thumbRadiusX * 2f, thumbRadiusY * 2f),
                cornerRadius = CornerRadius(thumbRadiusY)
            )
            drawRoundRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.98f * alpha), Color.White.copy(alpha = 0.86f * alpha), accent.copy(alpha = 0.42f * alpha)),
                    center = Offset(cx - thumbRadiusX * 0.22f, cy - thumbRadiusY * 0.30f),
                    radius = thumbRadiusX * 1.75f
                ),
                topLeft = Offset(cx - thumbRadiusX, cy - thumbRadiusY),
                size = androidx.compose.ui.geometry.Size(thumbRadiusX * 2f, thumbRadiusY * 2f),
                cornerRadius = CornerRadius(thumbRadiusY)
            )
            drawRoundRect(
                color = Color(0xFF7FDFFF).copy(alpha = 0.34f * alpha),
                topLeft = Offset(cx - thumbRadiusX, cy - thumbRadiusY),
                size = androidx.compose.ui.geometry.Size(thumbRadiusX * 2f, thumbRadiusY * 2f),
                cornerRadius = CornerRadius(thumbRadiusY),
                style = Stroke(1.dp.toPx())
            )
            drawCircle(color = Color.White.copy(alpha = 0.28f * alpha), radius = baseRadius * 0.56f, center = Offset(cx - thumbRadiusX * 0.18f, cy - thumbRadiusY * 0.30f))
        }
    }
}
