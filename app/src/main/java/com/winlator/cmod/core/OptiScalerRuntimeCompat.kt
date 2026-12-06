package com.winlator.cmod.core

import android.content.Context
import java.util.Locale

enum class OptiScalerRuntimeStatus {
    VERIFIED,
    PLAYABLE,
    UNSUPPORTED,
    UNKNOWN
}

object OptiScalerRuntimeCompat {
    private const val ASSET = "optiscaler_runtime_compat.txt"

    private data class Rule(
        val family: String,
        val verifiedFrom: Int,
        val playableFrom: Int
    )

    @Volatile
    private var rules: List<Rule>? = null

    @JvmStatic
    fun status(context: Context, label: String): OptiScalerRuntimeStatus {
        val normalized = normalize(label)
        if (normalized.isEmpty()) return OptiScalerRuntimeStatus.UNKNOWN
        val rule = loadRules(context)
            .filter { normalized.contains(it.family) }
            .maxByOrNull { it.family.length }
            ?: return OptiScalerRuntimeStatus.UNKNOWN
        val major = majorVersion(normalized, rule.family) ?: return OptiScalerRuntimeStatus.UNKNOWN
        return when {
            major >= rule.verifiedFrom -> OptiScalerRuntimeStatus.VERIFIED
            major >= rule.playableFrom -> OptiScalerRuntimeStatus.PLAYABLE
            else -> OptiScalerRuntimeStatus.UNSUPPORTED
        }
    }

    private fun loadRules(context: Context): List<Rule> {
        rules?.let { return it }
        synchronized(this) {
            rules?.let { return it }
            val loaded = runCatching {
                context.assets.open(ASSET).bufferedReader(Charsets.UTF_8).useLines { lines ->
                    lines.mapNotNull { line ->
                        val parts = line.trim().split('|')
                        if (parts.size != 3) return@mapNotNull null
                        val family = normalize(parts[0])
                        val verified = parts[1].trim().toIntOrNull()
                        val playable = parts[2].trim().toIntOrNull()
                        if (family.isEmpty() || verified == null || playable == null) null
                        else Rule(family, verified, playable)
                    }.toList()
                }
            }.getOrDefault(emptyList())
            rules = loaded
            return loaded
        }
    }

    private fun majorVersion(label: String, family: String): Int? {
        val index = label.indexOf(family)
        if (index < 0) return null
        return Regex("""\d+""").find(label.substring(index + family.length))
            ?.value?.toIntOrNull()
    }

    private fun normalize(value: String): String =
        value.lowercase(Locale.ROOT).filter { it.isLetterOrDigit() || it == '.' }
}
