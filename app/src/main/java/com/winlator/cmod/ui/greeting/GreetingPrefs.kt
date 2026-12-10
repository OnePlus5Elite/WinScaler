package com.winlator.cmod.ui.greeting

import android.content.Context
import androidx.preference.PreferenceManager

/** One-shot flag for the first-launch greeting. */
object GreetingPrefs {
    private const val KEY_GREETING_SHOWN = "winz_greeting_shown"

    @JvmStatic
    fun isShown(context: Context): Boolean =
        PreferenceManager.getDefaultSharedPreferences(context).getBoolean(KEY_GREETING_SHOWN, false)

    @JvmStatic
    fun markShown(context: Context) {
        PreferenceManager.getDefaultSharedPreferences(context)
            .edit()
            .putBoolean(KEY_GREETING_SHOWN, true)
            .apply()
    }
}
