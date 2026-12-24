package com.winlator.cmod.ui.glass

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/** Fixed GameHub 7.0.1 surface: a solid graphite plate with a thin border, no glass effects. */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(GlassTokens.cornerRadius),
    @Suppress("UNUSED_PARAMETER") enabled: Boolean = GlassPrefs.enabled(),
    @Suppress("UNUSED_PARAMETER") strong: Boolean = false,
    tint: Color = Color.White,
    /** Kept for call-site compatibility; all plates are opaque. */
    @Suppress("UNUSED_PARAMETER") backdrop: Boolean = true,
    /** Kept for call-site compatibility; all plates are opaque. */
    @Suppress("UNUSED_PARAMETER") fillAlphaOverride: Float? = null,
    /** Kept for call-site compatibility; in-game plates are opaque too. */
    @Suppress("UNUSED_PARAMETER") inGameFillAlpha: Float? = null,
    /** Kept for call-site compatibility. */
    @Suppress("UNUSED_PARAMETER") innerShadow: Boolean = true,
    /** Kept for call-site compatibility: all GameHub plates are flat. */
    @Suppress("UNUSED_PARAMETER") flat: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) GlassTokens.pressScale else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "platePress"
    )
    val clickMod = if (onClick != null) {
        Modifier.clickable(interactionSource = interaction, indication = null, onClick = onClick)
    } else Modifier

    if (LocalInGameOverlay.current) {
        InGameMatteSurface(
            modifier = modifier.then(clickMod),
            shape = shape,
            content = content
        )
        return
    }

    val fill = if (tint == Color.White) GlassTokens.cardTint else tint
    val borderColor = GlassTokens.cardBorder

    Box(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(fill)
            .border(BorderStroke(GlassTokens.borderWidth, borderColor), shape)
            .then(clickMod)
    ) {
        content()
    }
}
