package com.winlator.cmod.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap

/**
 * A whole screen on the glass backdrop. The caller keeps its own top bar; the scene supplies the
 * AMOLED backdrop and the dark glass colour scheme. With Liquid Glass off it stays on the normal
 * themed background.
 */
@Composable
fun GlassScreen(
    modifier: Modifier = Modifier,
    cover: ImageBitmap? = null,
    accent: Color = GlassTokens.tintA,
    content: @Composable BoxScope.() -> Unit
) {
    if (GlassPrefs.enabled()) {
        GlassScene(modifier = modifier, cover = cover, accent = accent, content = content)
    } else {
        Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), content = content)
    }
}
