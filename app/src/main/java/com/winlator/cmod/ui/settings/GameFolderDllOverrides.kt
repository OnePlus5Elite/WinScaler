package com.winlator.cmod.ui.settings

// Based on Bannerlator's EnvVarsEditor (GPL-3.0). Graphics DLLs belong to DXVK/VKD3D.
internal object GameFolderDllOverrides {
    const val VARIABLE = "WINEDLLOVERRIDES"
    val names = listOf("version", "winmm", "dinput", "dinput8", "dsound", "xinput1_3", "msacm32", "dbghelp")

    private data class Entry(val names: List<String>, val order: String?) {
        fun contains(dll: String): Boolean = names.any { it.equals(dll, ignoreCase = true) }

        fun render(): String = names.joinToString(",") + (order?.let { "=$it" } ?: "")

        val nativeFirst: Boolean
            get() = order?.substringBefore(',')?.trim()?.lowercase() in listOf("n", "native")
    }

    private fun parse(value: String): List<Entry> = value.split(';').mapNotNull { part ->
        val dlls = part.substringBefore('=').split(',').map(String::trim).filter(String::isNotEmpty)
        if (dlls.isEmpty()) null else Entry(dlls, part.substringAfter('=', "").trim().takeIf { '=' in part })
    }

    fun preferred(value: String, dll: String): Boolean =
        parse(value).lastOrNull { it.contains(dll) }?.nativeFirst == true

    fun update(value: String, baseline: String, dlls: List<String>, preferred: Boolean): String {
        val entries = parse(value)
        val changed = dlls.filter { dll -> (entries.lastOrNull { it.contains(dll) }?.nativeFirst == true) != preferred }
        if (changed.isEmpty()) return value

        // Split a selected name out of a group without touching the other DLLs in it.
        val remaining = entries.mapNotNull { entry ->
            val retained = entry.names.filterNot { name -> changed.any { it.equals(name, ignoreCase = true) } }
            if (retained.isEmpty()) null else entry.copy(names = retained)
        }
        val original = if (preferred) emptyList() else parse(baseline)
        val replacements = changed.mapNotNull { dll ->
            if (preferred) Entry(listOf(dll), "n,b")
            else original.lastOrNull { it.contains(dll) }?.takeUnless { it.nativeFirst }?.copy(names = listOf(dll))
        }
        return (remaining + replacements).joinToString(";") { it.render() }
    }

    fun applyToEnvironment(environment: String, inherited: String, value: String): String {
        val updated = envPut(environment, VARIABLE, value)
        // An empty override at shortcut level masks a non-empty inherited value.
        return if (value.isEmpty() && !envValue(inherited, VARIABLE).isNullOrEmpty())
            "$updated $VARIABLE=".trimStart()
        else updated
    }
}
