package com.winlator.cmod.bench

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import java.security.SecureRandom

object WinScalerAccount {
    private const val PREFS = "winscaler_account"
    private const val KEY_ID = "account_id"
    private val ID_RE = Regex("^[A-Za-z0-9._-]{3,64}$")
    private val HEX = "0123456789abcdef"

    fun getOrCreate(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val current = normalize(prefs.getString(KEY_ID, null))
        if (current != null) {
            if (prefs.getString(KEY_ID, null) != current) prefs.edit().putString(KEY_ID, current).apply()
            return current
        }
        val generated = generate()
        prefs.edit().putString(KEY_ID, generated).apply()
        return generated
    }

    fun get(context: Context): String = getOrCreate(context)

    fun set(context: Context, value: String): String? {
        val normalized = normalize(value) ?: return null
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_ID, normalized).apply()
        return normalized
    }

    fun normalize(value: String?): String? {
        val v = value?.trim()?.lowercase() ?: return null
        if (!ID_RE.matches(v)) return null
        return v
    }

    fun isValid(value: String?): Boolean = normalize(value) != null

    fun copy(context: Context, value: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        cm.setPrimaryClip(ClipData.newPlainText("WinScaler ID", value))
    }

    private fun generate(): String {
        val rnd = SecureRandom()
        val len = 10
        val sb = StringBuilder("ws-")
        repeat(len) { sb.append(HEX[rnd.nextInt(HEX.length)]) }
        return sb.toString()
    }
}
