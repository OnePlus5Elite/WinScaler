package com.winlator.cmod.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.preference.PreferenceManager
import com.google.gson.GsonBuilder
import com.winlator.cmod.bigpicture.steamgrid.SteamGridDBApi
import com.winlator.cmod.bigpicture.steamgrid.SteamGridGridsResponse
import com.winlator.cmod.bigpicture.steamgrid.SteamGridGridsResponseDeserializer
import com.winlator.cmod.container.Shortcut
import com.winlator.cmod.store.GameMetadata
import okhttp3.OkHttpClient
import okhttp3.Request
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Finds and caches library artwork without blocking a screen.
 *
 * Order: the user's own cover, SteamGridDB (AppID first, then a careful title match) and the
 * public Steam CDN. Every step falls through to the next one, and a failed lookup is remembered
 * for a while so the library does not retry it on every refresh.
 */
object CoverPipeline {
    const val KIND_COVER = "cover"
    const val KIND_BANNER = "banner"

    private const val PREF_SOURCE = "cover_source"
    private const val MAX_CACHE_BYTES = 200L * 1024 * 1024
    private const val MISS_TTL_MS = 7L * 24 * 60 * 60 * 1000
    private const val STEAMGRID_BASE = "https://www.steamgriddb.com/api/v2/"
    private const val BUILT_IN_KEY = "0324c52513634547a7b32d6d323635d0"

    private val pool = Executors.newFixedThreadPool(3)
    private val inFlight = ConcurrentHashMap<String, MutableList<Callback<File>>>()
    private val http by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .callTimeout(25, TimeUnit.SECONDS)
            .build()
    }
    private val api by lazy {
        Retrofit.Builder()
            .baseUrl(STEAMGRID_BASE)
            .client(http)
            .addConverterFactory(GsonConverterFactory.create(
                GsonBuilder()
                    .registerTypeAdapter(SteamGridGridsResponse::class.java, SteamGridGridsResponseDeserializer())
                    .create()
            ))
            .build()
            .create(SteamGridDBApi::class.java)
    }

    /** auto, steamgrid, steamcdn or manual. */
    @JvmStatic
    fun source(context: Context): String =
        PreferenceManager.getDefaultSharedPreferences(context)
            .getString(PREF_SOURCE, "auto")?.takeIf { it in setOf("auto", "steamgrid", "steamcdn", "manual") }
            ?: "auto"

    /** The user's own cover, when one is chosen; it always wins over downloaded artwork. */
    @JvmStatic
    fun userCover(shortcut: Shortcut): File? {
        val path = shortcut.customCoverArtPath
        if (path.isNullOrBlank()) return null
        return File(path).takeIf { it.isFile }
    }

    /** The cached file to draw now, if it exists and belongs to the selected source. */
    @JvmStatic
    fun cached(context: Context, shortcut: Shortcut, kind: String): File? {
        if (kind == KIND_COVER) userCover(shortcut)?.let { return it }
        val source = source(context)
        if (source == "manual") return null
        val file = cacheFile(context, shortcut, kind)
        if (!file.isFile || file.length() == 0L) return null
        return file.takeIf { allowed(it, source) }
    }

    /** Requests artwork in the background; [callback] may receive null when every source missed. */
    @JvmStatic
    fun request(context: Context, shortcut: Shortcut, kind: String, force: Boolean, callback: Callback<File>) {
        val app = context.applicationContext
        if (kind == KIND_COVER) userCover(shortcut)?.let { callback.call(it); return }
        val source = source(app)
        if (source == "manual") { callback.call(null); return }

        val file = cacheFile(app, shortcut, kind)
        if (!force && file.isFile && file.length() > 0L && allowed(file, source)) {
            callback.call(file)
            return
        }
        if (!force && missFresh(file)) { callback.call(null); return }

        val key = file.absolutePath
        val callbacks: MutableList<Callback<File>>
        synchronized(inFlight) {
            val list = inFlight[key] ?: ArrayList()
            list.add(callback)
            inFlight[key] = list
            if (list.size > 1) return
            callbacks = list
        }
        pool.execute {
            val result = runCatching { fetch(app, shortcut, kind, file, source) }.getOrNull()
            if (result == null) markMiss(file)
            synchronized(inFlight) { inFlight.remove(key) }
            for (cb in callbacks) runCatching { cb.call(result) }
        }
    }

    /** Synchronous lookup for bulk updates on a worker thread. */
    @JvmStatic
    fun updateNow(context: Context, shortcut: Shortcut, kind: String, force: Boolean): File? {
        val app = context.applicationContext
        if (kind == KIND_COVER) userCover(shortcut)?.let { return it }
        val source = source(app)
        if (source == "manual") return null
        val file = cacheFile(app, shortcut, kind)
        if (!force && file.isFile && file.length() > 0L && allowed(file, source)) return file
        val result = runCatching { fetch(app, shortcut, kind, file, source) }.getOrNull()
        if (result == null) markMiss(file)
        return result
    }

    /** Drops downloaded artwork for [shortcut]; a user cover is never touched. */
    @JvmStatic
    fun invalidate(context: Context, shortcut: Shortcut) {
        for (kind in listOf(KIND_COVER, KIND_BANNER)) {
            val file = cacheFile(context, shortcut, kind)
            file.delete()
            File(file.path + ".src").delete()
            File(file.path + ".miss").delete()
        }
    }

    private fun fetch(context: Context, shortcut: Shortcut, kind: String, file: File, source: String): File? {
        val appId = shortcut.getExtra("steamAppId", "").trim().takeIf { it.toIntOrNull() != null }
        val key = apiKey(context)

        if (source == "auto" || source == "steamgrid") {
            if (key.isNotEmpty()) {
                val url = steamGridUrl(context, shortcut, kind, appId, key)
                if (url != null && download(url, file, "steamgrid")) return file
            }
        }
        if (source == "auto" || source == "steamcdn") {
            if (appId != null) {
                val name = if (kind == KIND_BANNER) "header.jpg" else "library_600x900.jpg"
                val url = "https://cdn.cloudflare.steamstatic.com/steam/apps/$appId/$name"
                if (download(url, file, "steamcdn")) return file
            }
        }
        return null
    }

    private fun steamGridUrl(context: Context, shortcut: Shortcut, kind: String, appId: String?, key: String): String? {
        val dimensions = if (kind == KIND_BANNER) "460x215" else "600x900"
        val auth = "Bearer $key"

        if (appId != null) {
            runCatching {
                api.getGridsBySteamAppId(auth, appId, dimensions, "static").execute()
            }.getOrNull()?.takeIf { it.isSuccessful }?.body()?.data?.firstOrNull()?.url?.let { return it }
        }

        val title = GameMetadata.displayName(context, shortcut)
        val exe = GameFiles.executable(shortcut)
        for (query in GameTitleGuess.candidates(title, exe)) {
            val search = runCatching { api.searchGame(auth, query).execute() }.getOrNull()
                ?.takeIf { it.isSuccessful }?.body()?.data ?: continue
            if (search.isEmpty()) continue
            val names = search.map { it.name.orEmpty() }
            val best = GameTitleGuess.best(query, names)
            if (best < 0) continue
            val grids = runCatching {
                api.getGridsByGameId(auth, search[best].id, "alternate", dimensions, "static").execute()
            }.getOrNull()?.takeIf { it.isSuccessful }?.body()?.data ?: continue
            grids.firstOrNull()?.url?.let { return it }
        }
        return null
    }

    private fun download(url: String, file: File, source: String): Boolean = runCatching {
        http.newCall(Request.Builder().url(url).build()).execute().use { response ->
            if (!response.isSuccessful) return false
            val length = response.body?.contentLength() ?: -1L
            if (length > 25L * 1024 * 1024) return false
            val bitmap = response.body?.byteStream()?.use { BitmapFactory.decodeStream(it) } ?: return false
            return save(bitmap, file, source)
        }
        false
    }.getOrDefault(false)

    private fun save(bitmap: Bitmap, file: File, source: String): Boolean {
        return try {
            file.parentFile?.mkdirs()
            FileOutputStream(file).use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
            File(file.path + ".src").writeText(source)
            File(file.path + ".miss").delete()
            trim(file.parentFile)
            true
        } catch (_: Exception) {
            file.delete()
            false
        } finally {
            bitmap.recycle()
        }
    }

    private fun trim(dir: File?) {
        val files = dir?.listFiles()?.filter { it.isFile && it.name.endsWith(".png") } ?: return
        var total = files.sumOf { it.length() }
        if (total <= MAX_CACHE_BYTES) return
        files.sortedBy { it.lastModified() }.forEach { old ->
            if (total <= MAX_CACHE_BYTES) return
            val size = old.length()
            if (old.delete()) {
                total -= size
                File(old.path + ".src").delete()
                File(old.path + ".miss").delete()
            }
        }
    }

    private fun cacheFile(context: Context, shortcut: Shortcut, kind: String): File {
        val dir = File(context.filesDir, "covers").apply { mkdirs() }
        val appId = shortcut.getExtra("steamAppId", "").trim().takeIf { it.toIntOrNull() != null }
        val key = if (appId != null) "app-$appId" else "name-${sha1(GameMetadata.displayName(context, shortcut).lowercase(Locale.ROOT))}"
        return File(dir, "$key-$kind.png")
    }

    private fun allowed(file: File, source: String): Boolean {
        if (source == "auto") return true
        val marker = File(file.path + ".src")
        if (!marker.isFile) return false
        return runCatching { marker.readText().trim() == source }.getOrDefault(false)
    }

    private fun missFresh(file: File): Boolean {
        val marker = File(file.path + ".miss")
        return marker.isFile && System.currentTimeMillis() - marker.lastModified() < MISS_TTL_MS
    }

    private fun markMiss(file: File) {
        runCatching {
            file.parentFile?.mkdirs()
            File(file.path + ".miss").writeText("1")
        }
    }

    private fun apiKey(context: Context): String {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        val custom = if (prefs.getBoolean("enable_custom_api_key", false)) {
            prefs.getString("custom_api_key", "").orEmpty().trim()
        } else ""
        return custom.ifEmpty { BUILT_IN_KEY }
    }

    private fun sha1(value: String): String = MessageDigest.getInstance("SHA-1")
        .digest(value.toByteArray())
        .joinToString("") { "%02x".format(it) }
}
