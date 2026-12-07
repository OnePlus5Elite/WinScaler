package com.winlator.cmod.ui.glass

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalContext
import androidx.preference.PreferenceManager

object GlassPrefs {
    private val enabledState = mutableStateOf(true)
    private val simpleState = mutableStateOf(false)
    private var initialized = false

    private fun ensure(context: Context) {
        if (initialized) return
        val p = PreferenceManager.getDefaultSharedPreferences(context.applicationContext)
        enabledState.value = p.getBoolean(GlassTokens.PREF_LIQUID_GLASS, true)
        simpleState.value = p.getBoolean(GlassTokens.PREF_GLASS_SIMPLE, false)
        initialized = true
    }

    fun isEnabled(context: Context): Boolean { ensure(context); return enabledState.value }
    fun isSimple(context: Context): Boolean { ensure(context); return simpleState.value }

    @Composable
    fun enabled(): Boolean { ensure(LocalContext.current); return enabledState.value }

    @Composable
    fun simple(): Boolean { ensure(LocalContext.current); return simpleState.value }

    fun setEnabled(context: Context, value: Boolean) {
        ensure(context)
        PreferenceManager.getDefaultSharedPreferences(context.applicationContext)
            .edit().putBoolean(GlassTokens.PREF_LIQUID_GLASS, value).apply()
        enabledState.value = value
    }

    fun setSimple(context: Context, value: Boolean) {
        ensure(context)
        PreferenceManager.getDefaultSharedPreferences(context.applicationContext)
            .edit().putBoolean(GlassTokens.PREF_GLASS_SIMPLE, value).apply()
        simpleState.value = value
    }
}
