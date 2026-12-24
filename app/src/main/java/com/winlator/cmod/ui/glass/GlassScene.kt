package com.winlator.cmod.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap

/** Fixed GameHub scene: a solid black canvas with the app's fixed colour scheme. */
@Composable
fun GlassScene(
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") cover: ImageBitmap? = null,
    @Suppress("UNUSED_PARAMETER") accent: Color = GlassTokens.tintA,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier.fillMaxSize().background(Color(0xFF000000))
    ) {
        CompositionLocalProvider(LocalContentColor provides colors.onBackground) {
            content()
        }
    }
}
