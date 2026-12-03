package com.winlator.cmod.components

import com.winlator.cmod.contents.Downloader
import org.json.JSONArray
import org.json.JSONObject

/** One install step from a Bottles-format dependency manifest (action + its raw fields). */
class ComponentStep(val action: String, val obj: JSONObject) {
    fun str(key: String, def: String = ""): String = obj.optString(key, def)
    fun bundle(): JSONArray? = obj.optJSONArray("bundle")
}

data class Component(
    val name: String,
    val description: String,
    val provider: String,
    val status: String,            // ready | needs-upstream | pending-manual
    val dependencies: List<String>,
    val steps: List<ComponentStep>,
    /** A recording of what the component's own installer leaves in a prefix (component-snapshots release), or "". */
    val snapshot: String = "",
) {
    val ready: Boolean get() = status == "ready"
}

/**
 * Reads the system-library component catalog (components.json) hosted on winlator-contents.
 * Same source BannerHub's Component Manager uses.
 */
object ComponentCatalog {
    const val URL = "https://raw.githubusercontent.com/The412Banner/winlator-contents/main/components.json"
    private const val VB6_RUNTIME = "https://raw.githubusercontent.com/KieuManh366377/Microsoft-Visual-Basic-6.0-Service-Pack-6/refs/heads/main/VB6.0-KB290887-X86.exe"

    private fun vb6Steps(): List<ComponentStep> = listOf(
        JSONObject().put("action", "archive_extract").put("url", VB6_RUNTIME)
            .put("file_name", "VB6.0-KB290887-X86.exe")
            .put("sha256", "467b5a10c369865f2021d379fc0933cb382146b702bbca4bcb703fc86f4322bb"),
        JSONObject().put("action", "get_from_cab").put("source", "VB6.0-KB290887-X86.exe")
            .put("file_name", "vbrun60sp6.exe").put("dest", "temp/vb6/"),
        JSONObject().put("action", "get_from_cab").put("source", "vb6/vbrun60sp6.exe")
            .put("file_name", "msvbvm60.dll").put("dest", "win32"),
        JSONObject().put("action", "override_dll").put("dll", "msvbvm60").put("type", "native,builtin")
    ).map { ComponentStep(it.getString("action"), it) }

    /** The last catalog [load] read, by name: what an install looks dependencies up in. */
    @Volatile
    var byName: Map<String, Component> = emptyMap()
        private set

    fun load(): List<Component> {
        val json = Downloader.downloadString(URL) ?: return emptyList()
        val arr = JSONObject(json).optJSONArray("components") ?: return emptyList()
        val out = ArrayList<Component>(arr.length())
        for (i in 0 until arr.length()) {
            val c = arr.getJSONObject(i)
            val stepsArr = c.optJSONArray("steps") ?: JSONArray()
            val steps = ArrayList<ComponentStep>(stepsArr.length())
            for (j in 0 until stepsArr.length()) {
                val s = stepsArr.getJSONObject(j)
                steps.add(ComponentStep(s.optString("action", ""), s))
            }
            val deps = ArrayList<String>()
            c.optJSONArray("dependencies")?.let { d -> for (k in 0 until d.length()) deps.add(d.optString(k)) }
            val name = c.optString("name")
            val useVb6Source = name == "vbrun6" && c.optString("status") == "pending-manual"
            out.add(
                Component(
                    name = name,
                    description = c.optString("description"),
                    provider = c.optString("provider"),
                    status = if (useVb6Source) "ready" else c.optString("status", "ready"),
                    dependencies = deps,
                    steps = if (useVb6Source) vb6Steps() else steps,
                    snapshot = c.optString("snapshot", ""),
                )
            )
        }
        if (out.isNotEmpty()) byName = out.associateBy { it.name }
        return out
    }
}
