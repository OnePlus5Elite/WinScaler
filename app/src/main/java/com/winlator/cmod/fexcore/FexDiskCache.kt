package com.winlator.cmod.fexcore

import com.winlator.cmod.core.VersionGroups

internal object FexDiskCache {
    const val VARIABLE = "FEX_DISKCACHE"
    const val DEFAULT_VALUE = "1"

    @JvmStatic
    fun supports(version: String?): Boolean {
        if (version.isNullOrBlank()) return false
        val release = VersionGroups.parse("fexcore", version).lead.firstOrNull() ?: return false
        val releaseMonth = if (release in 20000101L..20991231L) release / 100 % 10000 else release
        return releaseMonth in 2610L..9999L
    }
}
