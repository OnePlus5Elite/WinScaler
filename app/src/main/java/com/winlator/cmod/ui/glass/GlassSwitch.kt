package com.winlator.cmod.ui.glass

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/**
 * A switch whose thumb is a small glass lens: it grows on press, the track is a translucent
 * capsule with a bright rim. When Liquid Glass is off, this is exactly the Material switch again.
 */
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
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val progress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow),
        label = "glassSwitch"
    )
    val grow by animateFloatAsState(
        targetValue = if (pressed) 1.12f else 1f,
        animationSpec = spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMediumLow),
        label = "glassSwitchPress"
    )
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
            val trackColor = if (checked) accent.copy(alpha = 0.58f * alpha)
                else Color.White.copy(alpha = 0.10f * alpha)

            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.10f * alpha),
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.14f * alpha)
                    )
                ),
                cornerRadius = CornerRadius(trackRadius)
            )
            drawRoundRect(color = trackColor, cornerRadius = CornerRadius(trackRadius))
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.16f * alpha),
                        Color.Transparent,
                        accent.copy(alpha = if (checked) 0.22f * alpha else 0f)
                    )
                ),
                cornerRadius = CornerRadius(trackRadius)
            )
            drawRoundRect(
                color = accent.copy(alpha = if (checked) 0.70f * alpha else 0.45f * alpha),
                cornerRadius = CornerRadius(trackRadius),
                style = Stroke(1.dp.toPx())
            )

            val baseRadius = trackHeight * 0.34f
            val thumbRadius = baseRadius * grow
            val travel = size.width - trackHeight
            val cx = trackRadius + travel * progress
            val cy = size.height * 0.5f
            drawCircle(
                color = Color.Black.copy(alpha = 0.26f * alpha),
                radius = thumbRadius + 1.5f,
                center = Offset(cx, cy + 1.2f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.98f * alpha),
                        Color.White.copy(alpha = 0.86f * alpha),
                        accent.copy(alpha = 0.42f * alpha)
                    ),
                    center = Offset(cx - thumbRadius * 0.32f, cy - thumbRadius * 0.38f),
                    radius = thumbRadius * 1.75f
                ),
                radius = thumbRadius,
                center = Offset(cx, cy)
            )
            // A thin chromatic rim reads as a lens edge without a full-screen shader.
            drawCircle(
                color = Color(0xFF7FDFFF).copy(alpha = 0.34f * alpha),
                radius = thumbRadius,
                center = Offset(cx, cy),
                style = Stroke(1.dp.toPx())
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.28f * alpha),
                radius = thumbRadius * 0.56f,
                center = Offset(cx - thumbRadius * 0.18f, cy - thumbRadius * 0.30f)
            )
        }
    }
}
