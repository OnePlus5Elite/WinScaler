package com.winlator.cmod.ui.glass

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap

/** A whole screen on the fixed GameHub black canvas; the caller keeps its own top bar. */
@Composable
fun GlassScreen(
    modifier: Modifier = Modifier,
    cover: ImageBitmap? = null,
    accent: Color = GlassTokens.tintB,
    content: @Composable BoxScope.() -> Unit
) {
    GlassScene(modifier = modifier, cover = cover, accent = accent, content = content)
}
