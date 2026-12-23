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

/**
 * GameHub 7.0.1 surface: a solid dark graphite plate with a thin #2C2C2E border, no specular
 * sheen, refraction or liquid-glass lens. The ambient gradient/blur lives on the screen backdrop
 * (GlassScene / ui_glass_background), not on every card.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(GlassTokens.cornerRadius),
    enabled: Boolean = GlassPrefs.enabled(),
    strong: Boolean = false,
    tint: Color = Color.White,
    /** Kept for call-site compatibility; the backdrop is painted once behind the screen. */
    @Suppress("UNUSED_PARAMETER") backdrop: Boolean = true,
    /** Overrides the plate fill (0..1); used to give small controls and settings cards one shade. */
    fillAlphaOverride: Float? = null,
    /** In-game matte fill override, for controls that need their own density (idle rail, cards). */
    inGameFillAlpha: Float? = null,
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

    val fillAlpha = fillAlphaOverride ?: when {
        !enabled -> 0.96f
        strong -> GlassTokens.fillAlphaStrong
        else -> GlassTokens.fillAlpha
    }

    if (LocalInGameOverlay.current && enabled) {
        val matteAlpha = inGameFillAlpha ?: when {
            strong -> GlassTokens.inGameMatteStrongFillAlpha
            else -> GlassTokens.inGameMatteControlFillAlpha
        }
        InGameMatteSurface(
            modifier = modifier.then(clickMod),
            shape = shape,
            fillAlpha = matteAlpha,
            content = content
        )
        return
    }

    val fill = if (!enabled) MaterialTheme.colorScheme.surface.copy(alpha = fillAlpha)
    else if (tint == Color.White) GlassTokens.cardTint.copy(alpha = fillAlpha)
    else tint.copy(alpha = fillAlpha)

    val borderColor = if (enabled) GlassTokens.cardBorder
    else MaterialTheme.colorScheme.outlineVariant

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
