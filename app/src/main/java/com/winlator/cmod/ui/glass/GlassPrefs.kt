package com.winlator.cmod.ui.glass

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalContext
import androidx.preference.PreferenceManager

object GlassPrefs {
    private val enabledState = mutableStateOf(true)
    private val simpleState = mutableStateOf(false)
    private val liveBackdropState = mutableStateOf(false)
    private var initialized = false

    private fun ensure(context: Context) {
        if (initialized) return
        val p = PreferenceManager.getDefaultSharedPreferences(context.applicationContext)
        enabledState.value = p.getBoolean(GlassTokens.PREF_LIQUID_GLASS, true)
        simpleState.value = p.getBoolean(GlassTokens.PREF_GLASS_SIMPLE, false)
        liveBackdropState.value = p.getBoolean(GlassTokens.PREF_LIVE_BACKDROP_BLUR, GlassTokens.liveBackdropBlur)
        initialized = true
    }

    @JvmStatic
    fun isEnabled(context: Context): Boolean { ensure(context); return enabledState.value }
    @JvmStatic
    fun isSimple(context: Context): Boolean { ensure(context); return simpleState.value }
    @JvmStatic
    fun isLiveBackdrop(context: Context): Boolean { ensure(context); return liveBackdropState.value }

    @Composable
    fun enabled(): Boolean { ensure(LocalContext.current); return enabledState.value }

    @Composable
    fun simple(): Boolean { ensure(LocalContext.current); return simpleState.value }

    @Composable
    fun liveBackdrop(): Boolean { ensure(LocalContext.current); return liveBackdropState.value }

    fun setEnabled(context: Context, value: Boolean) {
        ensure(context)
        PreferenceManager.getDefaultSharedPreferences(context.applicationContext)
            .edit().putBoolean(GlassTokens.PREF_LIQUID_GLASS, value).apply()
        enabledState.value = value
        GlassMotion.resetAutoReduced()
    }

    fun setSimple(context: Context, value: Boolean) {
        ensure(context)
        PreferenceManager.getDefaultSharedPreferences(context.applicationContext)
            .edit().putBoolean(GlassTokens.PREF_GLASS_SIMPLE, value).apply()
        simpleState.value = value
        GlassMotion.resetAutoReduced()
    }

    fun setLiveBackdrop(context: Context, value: Boolean) {
        ensure(context)
        PreferenceManager.getDefaultSharedPreferences(context.applicationContext)
            .edit().putBoolean(GlassTokens.PREF_LIVE_BACKDROP_BLUR, value).apply()
        liveBackdropState.value = value
    }
}
