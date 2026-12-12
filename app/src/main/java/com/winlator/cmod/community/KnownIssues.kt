package com.winlator.cmod.community

import android.content.Context
import com.winlator.cmod.container.Shortcut
import com.winlator.cmod.core.RemoteFetch
import com.winlator.cmod.store.GameMetadata
import org.json.JSONArray
import org.json.JSONObject

/**
 * Known compatibility issues for games, read from assets/known_issues.json.
 *
 * The built-in list works offline. When the phone has a network, [refresh] tries to update it
 * from the copy in the project repository; a failed download keeps the built-in list.
 *
 * The list is informational: it says what is known to go wrong and, when there is a tested
 * workaround, the settings that fix it. A recommendation is applied through [PresetApply], so it
 * gets the same backup / undo as a community preset and the versions it needs are checked first.
 */
data class KnownIssue(
    val id: String,
    val gameId: String,
    val gameTitle: String,
    val steamAppId: Int?,
    val gameVersion: String,
    /** works, partial or broken. */
    val status: String,
    /** Placeholder entry shown until the owner replaces it with real data. */
    val example: Boolean,
    val title: String,
    val description: String,
    val severity: String,
    /** When the issue was last checked, as written in the JSON. */
    val checked: String,
    /** WinScaler already handles it before launch (GameFixes); there is nothing to apply. */
    val automatic: Boolean,
    val recommendation: Recommendation?,
) {
    data class Recommendation(
        val title: String,
        val notes: String,
        val settings: Map<String, String>,
    )

    val hasSettings: Boolean get() = recommendation?.settings?.isNotEmpty() == true
}

object KnownIssues {
    private const val ASSET = "known_issues.json"
    const val FORMAT = "winscaler-known-issues"

    /** Raw copy of the built-in list. A failed request keeps the asset / saved copy. */
    private const val REMOTE_URL =
        "https://raw.githubusercontent.com/OnePlus5Elite/WinScaler/main/app/src/main/assets/known_issues.json"

    private data class Game(
        val id: String,
        val title: String,
        val match: Set<String>,
        val steamAppIds: Set<Int>,
        val version: String,
        val checked: String,
        val example: Boolean,
        val issues: List<KnownIssue>,
    )

    @Volatile private var cached: List<Game>? = null
    @Volatile private var remoteTried = false

    /** Every issue in the list, for the Settings > Compatibility screen. */
    fun all(context: Context): List<KnownIssue> = flatten(load(context))

    /** Known issues for [shortcut]; empty when the game is not in the list. */
    fun forShortcut(context: Context, shortcut: Shortcut): List<KnownIssue> =
        gameFor(context, shortcut)?.issues.orEmpty()

    fun gameTitle(context: Context, shortcut: Shortcut): String =
        gameFor(context, shortcut)?.title.orEmpty()

    /**
     * Tries the repository copy once per process. Returns true when the list changed.
     * Call from IO: [RemoteFetch] does a blocking request with short timeouts.
     */
    fun refresh(context: Context): Boolean {
        if (remoteTried) return false
        remoteTried = true
        val text = RemoteFetch.get(context, REMOTE_URL) ?: return false
        val remote = parse(text) ?: return false
        val merged = merge(loadAsset(context), remote)
        val changed = merged != cached
        cached = merged
        return changed
    }

    private fun gameFor(context: Context, shortcut: Shortcut): Game? {
        val game = load(context)
        if (game.isEmpty()) return null
        val names = LinkedHashSet<String>()
        names += CommunityPreset.gameKey(shortcut.name)
        names += CommunityPreset.gameKey(CommunityPreset.exeOf(shortcut))
        names += CommunityPreset.gameKey(CommunityPreset.exeOf(shortcut).substringBeforeLast('.'))
        runCatching { names += CommunityPreset.gameKey(GameMetadata.displayName(context, shortcut)) }
        val appId = shortcut.getExtra("steamAppId", "").toIntOrNull() ?: 0
        return game.firstOrNull { g ->
            (appId > 0 && appId in g.steamAppIds) ||
                g.match.any { token -> names.any { it == token || (token.length >= 5 && it.contains(token)) } }
        }
    }

    private fun load(context: Context): List<Game> {
        cached?.let { return it }
        val parsed = loadAsset(context)
        cached = parsed
        return parsed
    }

    private fun loadAsset(context: Context): List<Game> = runCatching {
        val text = context.assets.open(ASSET).bufferedReader().use { it.readText() }
        parse(text).orEmpty()
    }.getOrDefault(emptyList())

    private fun parse(text: String): List<Game>? = runCatching {
        val root = JSONObject(text)
        if (root.optString("format") != FORMAT) return null
        val games = root.optJSONArray("games") ?: JSONArray()
        (0 until games.length()).mapNotNull { i -> parseGame(games.optJSONObject(i)) }
    }.getOrNull()

    private fun parseGame(o: JSONObject?): Game? {
        o ?: return null
        val match = LinkedHashSet<String>()
        o.optJSONArray("match")?.let { arr -> for (i in 0 until arr.length()) match += CommunityPreset.gameKey(arr.optString(i)) }
        val appIds = LinkedHashSet<Int>()
        o.optJSONArray("steam_appid")?.let { arr ->
            for (i in 0 until arr.length()) arr.optInt(i).takeIf { it > 0 }?.let(appIds::add)
        }
        if (appIds.isEmpty()) o.optInt("steam_appid", 0).takeIf { it > 0 }?.let(appIds::add)
        val title = localized(o, "title").trim()
        if (title.isEmpty()) return null
        val version = o.optString("version").ifBlank { o.optString("game_version") }.ifBlank { "any" }
        val checked = o.optString("checked")
        val example = o.optBoolean("example")
        val issues = ArrayList<KnownIssue>()
        o.optJSONArray("issues")?.let { arr ->
            for (i in 0 until arr.length()) parseIssue(o, title, appIds.firstOrNull(), version, checked, example, arr.optJSONObject(i))?.let(issues::add)
        }
        return Game(o.optString("id"), title, match, appIds, version, checked, example, issues)
    }

    /** English by default; the "_ru" field when the phone is in Russian. */
    private fun localized(o: JSONObject, key: String): String {
        if (java.util.Locale.getDefault().language == "ru") {
            return o.optString("${key}_ru").ifBlank { o.optString(key) }
        }
        return o.optString(key)
    }

    private fun parseIssue(
        gameObject: JSONObject,
        gameTitle: String,
        appId: Int?,
        gameVersion: String,
        gameChecked: String,
        gameExample: Boolean,
        o: JSONObject?,
    ): KnownIssue? {
        o ?: return null
        val rec = o.optJSONObject("recommendation")?.let { r ->
            val settings = LinkedHashMap<String, String>()
            r.optJSONObject("settings")?.let { s ->
                s.keys().forEach { k -> if (k in CommunityPreset.ALLOWED_KEYS) settings[k] = s.optString(k).take(4000) }
            }
            KnownIssue.Recommendation(localized(r, "title"), localized(r, "notes"), settings)
        }
        val title = localized(o, "title").trim()
        if (title.isEmpty()) return null
        return KnownIssue(
            id = o.optString("id").ifBlank { title },
            gameId = gameObject.optString("id"),
            gameTitle = gameTitle,
            steamAppId = appId,
            gameVersion = o.optString("game_version").ifBlank { gameVersion },
            status = normalizeStatus(o.optString("status", "partial")),
            example = o.optBoolean("example", gameExample),
            title = title,
            description = localized(o, "description"),
            severity = o.optString("severity", "info"),
            checked = o.optString("checked").ifBlank { gameChecked },
            automatic = o.optBoolean("automatic"),
            recommendation = rec,
        )
    }

    private fun normalizeStatus(value: String): String = when (value.lowercase()) {
        "works", "working", "ok", "работает" -> "works"
        "broken", "not_working", "not working", "no", "не работает" -> "broken"
        else -> "partial"
    }

    private fun flatten(games: List<Game>): List<KnownIssue> = games.flatMap { it.issues }

    private fun merge(local: List<Game>, remote: List<Game>): List<Game> {
        val out = LinkedHashMap<String, Game>()
        local.forEach { out[it.id] = it }
        remote.forEach { game ->
            val previous = out[game.id]
            out[game.id] = if (previous == null) game else {
                val issues = LinkedHashMap<String, KnownIssue>()
                previous.issues.forEach { issues[it.id] = it }
                game.issues.forEach { issues[it.id] = it }
                game.copy(issues = issues.values.toList())
            }
        }
        return out.values.toList()
    }

    /**
     * The recommendation as a preset, with its settings merged into what the game already has:
     * DXVK / driver config tokens replace only the same key, and env vars replace only the same
     * variable. Null when the issue has nothing to apply.
     */
    fun buildPreset(shortcut: Shortcut, issue: KnownIssue): CommunityPreset? {
        val rec = issue.recommendation ?: return null
        if (rec.settings.isEmpty()) return null
        val settings = LinkedHashMap<String, String>()
        for ((key, value) in rec.settings) {
            if (key !in CommunityPreset.ALLOWED_KEYS) continue
            settings[key] = when (key) {
                "dxwrapperConfig" -> mergeConfig(CommunityPreset.effective(shortcut, key), value, ',')
                "graphicsDriverConfig" -> mergeConfig(CommunityPreset.effective(shortcut, key), value, ';')
                "envVars" -> mergeEnv(CommunityPreset.effective(shortcut, key), value)
                else -> value
            }
        }
        if (settings.isEmpty()) return null
        return CommunityPreset(
            id = "known-${issue.id}".take(32),
            game = shortcut.name,
            exe = CommunityPreset.exeOf(shortcut),
            title = rec.title.ifBlank { issue.title }.take(80),
            notes = rec.notes.take(1500),
            author = "WinScaler",
            created = System.currentTimeMillis() / 1000,
            deviceModel = "",
            soc = "",
            gpu = "",
            android = 0,
            appVersion = "",
            requires = CommunityPreset.Requires(),
            settings = settings,
            ownerHash = "",
            controls = null,
        )
    }

    data class Change(val label: String, val old: String, val new: String)

    /** Old -> new for every setting the recommendation changes, for the preview. */
    fun preview(shortcut: Shortcut, issue: KnownIssue): List<Change> {
        val rec = issue.recommendation ?: return emptyList()
        val preset = buildPreset(shortcut, issue) ?: return emptyList()
        return rec.settings.keys.filter { it in preset.settings }.map { key ->
            Change(key, CommunityPreset.effective(shortcut, key).orEmpty(), preset.settings[key].orEmpty())
        }
    }

    private fun mergeConfig(current: String?, recommended: String, separator: Char): String {
        var out = current.orEmpty()
        recommended.split(separator).map { it.trim() }.filter { it.isNotBlank() }.forEach { token ->
            val i = token.indexOf('=')
            if (i > 0) out = CommunityPreset.writeConfig(out, token.substring(0, i).trim(), token.substring(i + 1).trim(), separator)
        }
        return out
    }

    private fun mergeEnv(current: String?, recommended: String): String {
        val values = LinkedHashMap<String, String>()
        val order = ArrayList<String>()
        fun put(token: String) {
            val i = token.indexOf('=')
            val name = if (i > 0) token.substring(0, i) else token
            if (name.isBlank()) return
            if (name !in values) order += name
            values[name] = token
        }
        current.orEmpty().trim().split(Regex("\\s+")).filter { it.isNotBlank() }.forEach(::put)
        recommended.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.forEach(::put)
        return order.joinToString(" ") { values[it].orEmpty() }
    }
}
