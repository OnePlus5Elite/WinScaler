package com.winlator.cmod

import android.content.Context
import com.winlator.cmod.core.DownloadTracker
import com.winlator.cmod.core.RemoteFetch
import com.winlator.cmod.core.unpack.SevenZip
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream

/**
 * OptiScaler versions, sourced from the GitHub Releases of the repository the app already uses
 * (owner/repo in [RELEASES_API]). Each release's first .7z/.zip asset is one installable version.
 *
 * - The list is cached for an hour in app storage; offline the saved copy and already downloaded
 *   versions are used.
 * - A downloaded version is unpacked under filesDir/optiscaler/<tag>/files and stays there; the
 *   active version is remembered in prefs and is what the game installer uses.
 */
object OptiScalerVersions {
    const val OWNER = "optiscaler"
    const val REPO = "OptiScaler"
    const val RELEASES_API = "https://api.github.com/repos/$OWNER/$REPO/releases?per_page=30"
    const val RELEASES_PAGE = "https://github.com/$OWNER/$REPO/releases"

    private const val PREFS = "optiscaler_versions"
    private const val KEY_ACTIVE = "active_tag"
    private const val KEY_CACHE_TIME = "cache_time"
    private const val PARENT = "optiscaler"
    private const val FILES = "files"
    private const val ARCHIVE = "archive"
    private const val CACHE_FILE = "releases.json"
    private const val CACHE_MS = 60 * 60 * 1000L
    private const val USER_AGENT = "WinScaler-OptiScaler"

    private val LOADERS = listOf(
        "dxgi.dll", "winmm.dll", "version.dll", "dbghelp.dll",
        "d3d12.dll", "wininet.dll", "winhttp.dll"
    )

    data class Version(
        val tag: String,
        val title: String,
        val publishedAt: Long,
        val prerelease: Boolean,
        val body: String,
        val size: Long,
        val assetUrl: String,
        val assetName: String
    )

    private val http: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .callTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    fun downloadKey(tag: String): String = "optiscaler:$tag"

    fun root(context: Context): File = File(context.filesDir, PARENT).apply { mkdirs() }
    fun versionDir(context: Context, tag: String): File = File(root(context), sanitize(tag))
    fun filesDir(context: Context, tag: String): File = File(versionDir(context, tag), FILES)
    private fun archiveFile(context: Context, tag: String): File = File(versionDir(context, tag), ARCHIVE)
    private fun cacheFile(context: Context): File = File(root(context), CACHE_FILE)

    private fun sanitize(tag: String): String =
        tag.trim().replace(Regex("[^A-Za-z0-9._-]"), "_").ifEmpty { "version" }

    fun activeTag(context: Context): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_ACTIVE, null)

    fun setActive(context: Context, tag: String?) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .apply { if (tag == null) remove(KEY_ACTIVE) else putString(KEY_ACTIVE, tag) }
            .apply()
    }

    fun isInstalled(context: Context, tag: String): Boolean = isReady(filesDir(context, tag))

    private fun isReady(dir: File): Boolean =
        dir.isDirectory && (File(dir, "OptiScaler.dll").isFile || LOADERS.any { File(dir, it).isFile })

    fun installedTags(context: Context): Set<String> {
        val dirs = root(context).listFiles() ?: return emptySet()
        return dirs.filter { it.isDirectory && isReady(File(it, FILES)) }.map { it.name }.toSet()
    }

    /** Extracted files of the active version, or null when nothing usable is selected. */
    fun activeStage(context: Context): File? {
        val tag = activeTag(context) ?: return null
        val dir = filesDir(context, tag)
        return if (isReady(dir)) dir else null
    }

    fun hasActive(context: Context): Boolean = activeStage(context) != null

    // ---- release list ----

    fun cached(context: Context): List<Version> {
        val file = cacheFile(context)
        if (!file.isFile) return emptyList()
        return runCatching { parse(file.readText(Charsets.UTF_8)) }.getOrDefault(emptyList())
    }

    /**
     * Fresh list when online and the cache is older than an hour; otherwise the saved copy.
     * Throws [IOException] only when there is nothing saved and the network is unavailable.
     */
    @Throws(IOException::class)
    fun versions(context: Context, force: Boolean = false): List<Version> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val cachedAt = prefs.getLong(KEY_CACHE_TIME, 0L)
        val saved = cached(context)
        if (!force && saved.isNotEmpty() && now - cachedAt < CACHE_MS) return saved
        if (!RemoteFetch.isOnline(context)) {
            if (saved.isNotEmpty()) return saved
            throw IOException("OFFLINE")
        }
        val body = runCatching {
            val request = Request.Builder()
                .url(RELEASES_API)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/vnd.github+json")
                .build()
            http.newCall(request).execute().use { response ->
                if (response.isSuccessful) response.body?.string() else null
            }
        }.getOrNull()
        if (body != null) {
            val parsed = runCatching { parse(body) }.getOrDefault(emptyList())
            if (parsed.isNotEmpty()) {
                runCatching { cacheFile(context).writeText(body, Charsets.UTF_8) }
                prefs.edit().putLong(KEY_CACHE_TIME, now).apply()
                return parsed
            }
        }
        if (saved.isNotEmpty()) return saved
        throw IOException("NETWORK")
    }

    private fun parse(body: String): List<Version> {
        val arr = JSONArray(body)
        val out = ArrayList<Version>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val tag = o.optString("tag_name").trim()
            if (tag.isEmpty()) continue
            val assets = o.optJSONArray("assets") ?: JSONArray()
            var assetUrl = ""
            var assetName = ""
            var size = 0L
            // Prefer .7z, then .zip; never a source archive.
            for (pass in 0..1) {
                for (j in 0 until assets.length()) {
                    val a = assets.optJSONObject(j) ?: continue
                    val name = a.optString("name")
                    val lower = name.lowercase(Locale.ROOT)
                    if (lower.contains("source")) continue
                    val wanted = if (pass == 0) lower.endsWith(".7z") else lower.endsWith(".zip")
                    if (!wanted) continue
                    assetUrl = a.optString("browser_download_url")
                    assetName = name
                    size = a.optLong("size", 0L)
                    break
                }
                if (assetUrl.isNotEmpty()) break
            }
            if (assetUrl.isEmpty()) continue
            out.add(
                Version(
                    tag = tag,
                    title = o.optString("name").ifBlank { tag },
                    publishedAt = parseDate(o.optString("published_at")),
                    prerelease = o.optBoolean("prerelease", false),
                    body = o.optString("body").trim(),
                    size = size,
                    assetUrl = assetUrl,
                    assetName = assetName
                )
            )
        }
        return out.sortedByDescending { it.publishedAt }
    }

    private fun parseDate(value: String): Long {
        if (value.isBlank()) return 0L
        return runCatching {
            val fmt = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
            fmt.timeZone = java.util.TimeZone.getTimeZone("UTC")
            fmt.parse(value)?.time ?: 0L
        }.getOrDefault(0L)
    }

    // ---- install / remove ----

    /** Downloads [version], unpacks it and makes it the active version. Blocking, call off the UI thread. */
    @Throws(IOException::class)
    fun install(context: Context, version: Version) {
        val key = downloadKey(version.tag)
        val dir = versionDir(context, version.tag).apply { mkdirs() }
        val archive = archiveFile(context, version.tag)
        DownloadTracker.begin(key)
        try {
            val ok = DownloadTracker.download(
                key, version.assetUrl, archive,
                resumeExisting = true, expectedSize = version.size
            )
            if (!ok) throw IOException("DOWNLOAD_FAILED")
            DownloadTracker.installing(key)
            val target = filesDir(context, version.tag)
            if (target.exists()) target.deleteRecursively()
            target.mkdirs()
            extract(context, archive, target, version.assetName)
            archive.delete()
            if (!isReady(target)) {
                target.deleteRecursively()
                throw IOException("BAD_ARCHIVE")
            }
            setActive(context, version.tag)
        } finally {
            DownloadTracker.finish(key)
        }
    }

    /** Unpacks a user-picked archive (.7z/.zip) as a local version and makes it active. */
    @Throws(IOException::class)
    fun importArchive(context: Context, displayName: String, input: InputStream) {
        val base = displayName.substringBeforeLast('.').ifBlank { "local" }
        var tag = sanitize(base)
        var n = 1
        while (versionDir(context, tag).exists()) {
            tag = sanitize(base) + "-" + (++n)
        }
        val dir = versionDir(context, tag).apply { mkdirs() }
        val archive = File(dir, ARCHIVE)
        input.use { source -> FileOutputStream(archive).use { out -> source.copyTo(out) } }
        try {
            val target = filesDir(context, tag)
            if (target.exists()) target.deleteRecursively()
            target.mkdirs()
            extract(context, archive, target, displayName)
            if (!isReady(target)) {
                target.deleteRecursively()
                throw IOException("BAD_ARCHIVE")
            }
            setActive(context, tag)
        } finally {
            archive.delete()
            if (!isReady(filesDir(context, tag))) versionDir(context, tag).deleteRecursively()
        }
    }

    fun remove(context: Context, tag: String) {
        if (activeTag(context) == tag) setActive(context, null)
        versionDir(context, tag).deleteRecursively()
    }

    private fun extract(context: Context, source: File, targetDir: File, name: String) {
        when {
            name.endsWith(".7z", true) -> extract7z(context, source, targetDir)
            name.endsWith(".zip", true) -> extractZip(source, targetDir)
            else -> {
                // No reliable extension: try zip magic, then 7-Zip.
                val head = ByteArray(4)
                val read = runCatching { source.inputStream().use { it.read(head) } }.getOrDefault(0)
                if (read >= 4 && head[0] == 0x50.toByte() && head[1] == 0x4B.toByte()) {
                    extractZip(source, targetDir)
                } else {
                    extract7z(context, source, targetDir)
                }
            }
        }
    }

    private fun extractZip(source: File, targetDir: File) {
        source.inputStream().let { raw ->
            ZipInputStream(BufferedInputStream(raw)).use { zip ->
                var entry = zip.nextEntry
                var wroteAny = false
                val root = targetDir.canonicalFile
                while (entry != null) {
                    val rawName = entry.name.replace('\\', '/')
                    val safe = normalizeZipName(rawName)
                    if (safe != null) {
                        val outFile = File(root, safe)
                        val canon = outFile.canonicalFile
                        if (!canon.path.startsWith(root.path + File.separator) && canon != root) {
                            throw IOException("BAD_ENTRY")
                        }
                        if (entry.isDirectory) {
                            canon.mkdirs()
                        } else {
                            canon.parentFile?.mkdirs()
                            FileOutputStream(canon).use { out -> zip.copyTo(out) }
                            wroteAny = true
                        }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
                if (!wroteAny) throw IOException("BAD_ARCHIVE")
            }
        }
    }

    private fun extract7z(context: Context, source: File, targetDir: File) {
        if (!SevenZip.isAvailable(context)) throw IOException("NO_7Z")
        val unpack = File(context.cacheDir, "optiscaler_unpack").apply {
            if (exists()) deleteRecursively()
            mkdirs()
        }
        try {
            val process = SevenZip.newProcess(context, "x", "-y", "-o${unpack.absolutePath}", source.absolutePath).start()
            if (process.waitFor() != 0) throw IOException("BAD_ARCHIVE")
            val sourceRoot = unwrapSingleDir(unpack)
            val root = targetDir.canonicalFile
            var wroteAny = false
            sourceRoot.walkTopDown().forEach { f ->
                val rel = f.relativeTo(sourceRoot).path
                if (rel.isEmpty()) return@forEach
                val dest = File(root, rel)
                val canon = dest.canonicalFile
                if (!canon.path.startsWith(root.path + File.separator) && canon != root) return@forEach
                if (f.isDirectory) {
                    canon.mkdirs()
                } else {
                    canon.parentFile?.mkdirs()
                    f.inputStream().use { input -> FileOutputStream(canon).use { out -> input.copyTo(out) } }
                    wroteAny = true
                }
            }
            if (!wroteAny) throw IOException("BAD_ARCHIVE")
        } finally {
            unpack.deleteRecursively()
        }
    }

    private fun unwrapSingleDir(dir: File): File {
        val kids = dir.listFiles()?.filter { it.name != "." && it.name != ".." } ?: return dir
        if (kids.size == 1 && kids[0].isDirectory) {
            val n = kids[0].name.lowercase(Locale.ROOT)
            if (n.startsWith("optiscaler") || n.contains("release") || n.matches(Regex("v?[0-9].*"))) {
                return kids[0]
            }
        }
        return dir
    }

    private fun normalizeZipName(name: String): String? {
        val trimmed = name.trimStart('/')
        if (trimmed.isEmpty()) return null
        val parts = trimmed.split('/').filter { it.isNotEmpty() }
        if (parts.isEmpty()) return null
        val cleaned = if (parts.size == 1) parts else {
            val first = parts[0].lowercase(Locale.ROOT)
            if (first == "optiscaler" || first.startsWith("optiscaler-") ||
                first.contains("release") || first.matches(Regex("v?[0-9].*"))
            ) {
                parts.drop(1)
            } else parts
        }
        if (cleaned.isEmpty()) return null
        if (cleaned.any { it == "." || it == ".." }) return null
        return cleaned.joinToString(File.separator)
    }
}
