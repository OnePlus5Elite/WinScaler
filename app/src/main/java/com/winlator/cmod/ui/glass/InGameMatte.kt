package com.winlator.cmod.ui.glass

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

val LocalInGameOverlay = staticCompositionLocalOf { false }

/** Fixed solid GameHub plate for the in-game menu: no blur, grain, shader or highlight. */
@Composable
fun InGameMatteSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(GlassTokens.cornerRadius),
    tint: Color = GlassTokens.inGameMatteTint,
    @Suppress("UNUSED_PARAMETER") fillAlpha: Float = GlassTokens.inGameMatteFillAlpha,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier
            .background(tint, shape)
            .border(BorderStroke(GlassTokens.borderWidth, GlassTokens.cardBorder), shape),
        content = content
    )
}
