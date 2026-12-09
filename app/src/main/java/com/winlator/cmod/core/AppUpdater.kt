package com.winlator.cmod.core

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.preference.PreferenceManager
import com.winlator.cmod.BuildConfig
import org.json.JSONObject
import kotlinx.coroutines.async
import java.io.File

/**
 * App updates from the GitHub releases of WinScaler. Stable: the latest published release
 * (v0.0.1, v0.0.2…); test builds: the newest pre-release of the same repository (dev.58,
 * dev.59…), with the old rolling "dev" tag still accepted. The
 * APK of the same variant as the installed one is downloaded (standard, antutu…: each is its own
 * app), with pause / resume / cancel through [DownloadTracker], and handed to Android's package installer.
 */
object AppUpdater {
    const val REPO = "OnePlus5Elite/WinScaler"
    /** Test builds come from the same repository (CI); the release itself is what is read. */
    const val DEV_REPO = REPO
    const val DOWNLOAD_KEY = "app-update"
    private const val PREF_DEV = "yurn_update_dev_builds"

    data class Update(
        /** What to show: "v0.0.1" or "dev.60". */
        val version: String,
        val url: String,
        val size: Long,
        val notes: String,
        val fileName: String,
        /** "sha256:…" of the APK as GitHub reports it (empty on old releases). */
        val digest: String = ""
    )

    sealed class Check {
        class Available(val update: Update) : Check()
        object UpToDate : Check()
        /** No stable release published yet. */
        object NoRelease : Check()
        class Failed(val reason: String) : Check()
    }

    val flavor: String get() = BuildConfig.FLAVOR

    /** Human-readable variant name: the standard build is the app itself, the rest keep their id. */
    val flavorLabel = if (flavor == "standard") "WinScaler" else flavor

    /** Test builds when chosen in Settings → Update; until a choice is made, whatever is installed
     *  (someone on a test build hears about the next test build, not about the older release). */
    fun devChannel(context: Context): Boolean {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        return if (prefs.contains(PREF_DEV)) prefs.getBoolean(PREF_DEV, false)
               else installedVersion(context).contains("dev", ignoreCase = true)
    }

    fun setDevChannel(context: Context, on: Boolean) =
        PreferenceManager.getDefaultSharedPreferences(context).edit().putBoolean(PREF_DEV, on).apply()

    fun installedVersion(context: Context): String = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName
    }.getOrNull().orEmpty()

    fun installedDisplayVersion(context: Context): String = displayVersion(installedVersion(context))

    /** Test builds keep the next release base internally ("0.0.1-dev.60"): show only "dev.60". */
    fun displayVersion(version: String): String {
        val dev = Version.parse(version).dev ?: return version
        return "dev.$dev"
    }

    @Suppress("DEPRECATION")
    fun installedBuild(context: Context): Long = runCatching {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()
    }.getOrDefault(0L)

    /** Blocking (network): call off the main thread. */
    fun check(context: Context): Check = runCatching {
        if (devChannel(context)) checkDev(context) else checkStable(context)
    }.getOrElse { Check.Failed(it.message ?: it.javaClass.simpleName) }

    private fun get(url: String): Pair<Int, String> {
        val conn = java.net.URL(url).openConnection() as java.net.HttpURLConnection
        conn.setRequestProperty("Accept", "application/vnd.github+json")
        conn.connectTimeout = 15000; conn.readTimeout = 20000
        return try {
            val code = conn.responseCode
            code to (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
        } finally { conn.disconnect() }
    }

    private fun checkStable(context: Context): Check {
        val (code, body) = get("https://api.github.com/repos/$REPO/releases/latest")
        if (code == 404) return Check.NoRelease
        if (code !in 200..299) return Check.Failed("HTTP $code")
        val release = JSONObject(body)
        val tag = release.optString("tag_name")
        val asset = pickApk(release) ?: return Check.NoRelease
        if (!Version.parse(tag).newerThan(Version.parse(installedVersion(context)))) return Check.UpToDate
        return Check.Available(update(asset, tag, release.optString("body")))
    }

    private fun checkDev(context: Context): Check {
        // Test builds live in the same repository now. CI can publish each dev build as a
        // pre-release; the old rolling "dev" tag is still accepted when it exists.
        val release = devRelease() ?: return Check.NoRelease
        val tag = release.optString("tag_name")
        val asset = pickApk(release) ?: return Check.NoRelease
        // A test build is numbered after the release it follows (0.0.1-dev.60): same comparison
        // as stable, so the installed 0.0.1-dev.59 hears about dev.60.
        if (!Version.parse(tag).newerThan(Version.parse(installedVersion(context)))) return Check.UpToDate
        val label = Version.parse(tag).dev?.let { "dev.$it" } ?: tag.ifBlank { "dev" }
        return Check.Available(update(asset, label, release.optString("body")))
    }

    /** The newest pre-release of [DEV_REPO] with this variant's APK; the old rolling "dev" tag is last. */
    private fun devRelease(): JSONObject? {
        val (code, body) = get("https://api.github.com/repos/$DEV_REPO/releases?per_page=20")
        val releases = if (code in 200..299) {
            runCatching { org.json.JSONArray(body) }.getOrNull()
                ?.let { arr -> (0 until arr.length()).mapNotNull { runCatching { arr.getJSONObject(it) }.getOrNull() } }
                .orEmpty()
        } else emptyList()
        releases.firstOrNull { it.optBoolean("prerelease") && pickApk(it) != null }?.let { return it }
        return releases.firstOrNull { it.optString("tag_name") == "dev" && pickApk(it) != null }
            ?: run {
                val (devCode, devBody) = get("https://api.github.com/repos/$DEV_REPO/releases/tags/dev")
                if (devCode !in 200..299) return null
                runCatching { JSONObject(devBody) }.getOrNull()?.takeIf { pickApk(it) != null }
            }
    }

    private fun assets(release: JSONObject): List<JSONObject> {
        val arr = release.optJSONArray("assets") ?: return emptyList()
        return (0 until arr.length()).map { arr.getJSONObject(it) }
    }

    /** The APK for this variant, or the single unlabelled APK for the standard build. */
    private fun pickApk(release: JSONObject): JSONObject? {
        val apks = assets(release).filter { it.optString("name").endsWith(".apk", ignoreCase = true) }
        val variant = apks.firstOrNull {
            val name = it.optString("name").lowercase()
            name == "$flavor.apk" || name.endsWith("-$flavor.apk") || name.contains("-$flavor-")
        }
        if (variant != null || flavor != "standard") return variant
        return apks.singleOrNull()?.takeIf {
            val name = it.optString("name").lowercase()
            variantNames.none { v -> name.contains("-$v") || name.startsWith("$v.") }
        }
    }

    private val variantNames = listOf("standard", "antutu", "antutu-alt", "ludashi", "ludashi2",
        "genshin", "pubg", "geekbench6", "vivo")

    private fun update(asset: JSONObject, version: String, notes: String) = Update(
        version = version,
        url = asset.optString("browser_download_url"),
        size = asset.optLong("size"),
        notes = notes.trim(),
        fileName = asset.optString("name"),
        digest = asset.optString("digest")
    )

    private fun dir(context: Context) = File(context.cacheDir, "updates").apply { mkdirs() }

    private val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO)
    @Volatile private var running: kotlinx.coroutines.Deferred<File?>? = null

    /**
     * Starts the download, or joins the one already running: there is only ever one, so
     * reopening the sheet or pressing the button again never writes the same file twice.
     * It runs outside the screen, so closing the sheet or switching the screen off doesn't stop it.
     */
    @Synchronized
    fun startDownload(context: Context, update: Update): kotlinx.coroutines.Deferred<File?> {
        running?.takeIf { it.isActive }?.let { return it }
        val app = context.applicationContext
        return scope.async { download(app, update) }.also { running = it }
    }

    /** The download still in progress (the sheet was closed and opened again), or null. */
    fun runningDownload(): kotlinx.coroutines.Deferred<File?>? = running?.takeIf { it.isActive }

    /** The downloaded, checked APK, or null on failure / cancel. Blocking. */
    private fun download(context: Context, update: Update): File? {
        val file = File(dir(context), update.fileName)
        DownloadTracker.begin(DOWNLOAD_KEY)
        return try {
            dir(context).listFiles()?.filter { it.name != file.name }?.forEach { it.delete() }
            // A partial file longer than the APK is broken: start that one over.
            if (update.size > 0 && file.length() > update.size) file.delete()
            val ok = DownloadTracker.download(DOWNLOAD_KEY, update.url, file, true, expectedSize = update.size)
            if (ok && (update.size <= 0 || file.length() == update.size) && digestMatches(file, update.digest)) file
            else { file.delete(); null }
        } catch (e: DownloadTracker.CancelledException) {
            file.delete(); null
        } finally {
            DownloadTracker.finish(DOWNLOAD_KEY)
        }
    }

    private fun digestMatches(file: File, digest: String): Boolean {
        if (!digest.startsWith("sha256:", ignoreCase = true)) return true
        DownloadTracker.installing(DOWNLOAD_KEY)
        val md = java.security.MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(256 * 1024)
            while (true) { val n = input.read(buf); if (n < 0) break; md.update(buf, 0, n) }
        }
        val hex = md.digest().joinToString("") { "%02x".format(it) }
        return hex.equals(digest.substringAfter(':'), ignoreCase = true)
    }

    /** Android 8+: the user allows this app to install apps once. */
    fun canInstall(context: Context): Boolean =
        Build.VERSION.SDK_INT < 26 || context.packageManager.canRequestPackageInstalls()

    fun openInstallPermission(context: Context) {
        if (Build.VERSION.SDK_INT >= 26) context.startActivity(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + context.packageName))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    /** Opens Android's installer for [apk] (it updates the app in place: same package and signature). */
    fun install(context: Context, apk: File) {
        val uri = FileProvider.getUriForFile(context, context.packageName + ".tileprovider", apk)
        context.startActivity(
            Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    /** "v0.0.1", "0.0.2-dev.217": numbers, then a dev build number (a dev build follows its base). */
    data class Version(val nums: List<Int>, val dev: Int?) {
        fun newerThan(o: Version): Boolean {
            for (i in 0 until maxOf(nums.size, o.nums.size)) {
                val a = nums.getOrElse(i) { 0 }; val b = o.nums.getOrElse(i) { 0 }
                if (a != b) return a > b
            }
            // Test builds are numbered after the release they follow (1.1.3 is out, then
            // 1.1.3-dev.N), so a test build is newer than the release with the same number:
            // someone on 1.1.3-dev.344 is not offered 1.1.3.
            return when {
                dev != null && o.dev == null -> true
                dev != null && o.dev != null -> dev > o.dev
                else -> false
            }
        }

        companion object {
            fun parse(v: String): Version {
                val s = v.trim().removePrefix("v").removePrefix("V")
                val main = s.substringBefore('-')
                val nums = main.split('.').mapNotNull { it.toIntOrNull() }
                val dev = Regex("""dev\.?(\d+)""").find(s)?.groupValues?.get(1)?.toIntOrNull()
                return Version(nums, dev)
            }
        }
    }
}
