package com.winlator.cmod.ui.glass

import android.content.Context
import androidx.compose.runtime.Composable

/**
 * Fixed GameHub look: solid graphite surfaces, no appearance preferences.
 * Kept as a tiny API so existing call sites compile.
 */
object GlassPrefs {
    @JvmStatic
    fun isEnabled(context: Context): Boolean = true

    @Composable
    fun enabled(): Boolean = true
}
