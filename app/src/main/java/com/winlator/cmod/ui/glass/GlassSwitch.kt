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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/** GameHub 7.0.1 toggle: 52 x 32 dp pill, 24 dp thumb, 2 dp border, #D2FF30 accent when on. */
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
    val motionSpec = if (animEnabled) spring<Float>(dampingRatio = 0.7f, stiffness = 380f) else snap()
    val progress by animateFloatAsState(targetValue = if (checked) 1f else 0f, animationSpec = motionSpec, label = "switchProgress")
    val pressScale by animateFloatAsState(targetValue = if (pressed) 1.08f else 1f, animationSpec = motionSpec, label = "switchPress")
    val accent = if (tint.luminance() < 0.2f) Color(0xFFD2FF30) else tint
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
            val alpha = if (enabled) 1f else 0.45f
            val trackRadius = size.height * 0.5f
            val trackColor = if (checked) accent.copy(alpha = alpha)
            else Color(0xFF1C1C1E).copy(alpha = 0.12f * alpha)
            drawRoundRect(color = trackColor, cornerRadius = CornerRadius(trackRadius))

            val thumbRadius = (if (checked) 10f else 7.5f) * pressScale
            val travel = size.width - size.height
            val cx = size.height * 0.5f + travel * progress
            val cy = size.height * 0.5f
            if (checked) {
                drawCircle(color = Color(0xFF0A0A0C).copy(alpha = alpha), radius = thumbRadius, center = Offset(cx, cy))
            } else {
                drawCircle(
                    color = Color(0xFFA1A1A6).copy(alpha = alpha),
                    radius = thumbRadius - 2.dp.toPx(),
                    center = Offset(cx, cy),
                    style = Stroke(2.dp.toPx())
                )
            }
        }
    }
}
