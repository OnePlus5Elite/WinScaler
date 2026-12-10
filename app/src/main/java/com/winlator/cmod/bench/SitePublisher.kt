package com.winlator.cmod.bench

import android.util.Base64
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

object SitePublisher {
    data class PublishResult(
        val ok: Boolean,
        val url: String?,
        val images: List<String>,
        val error: String? = null,
    )

    private val jsonType = "application/json; charset=utf-8".toMediaType()

    private val http: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .callTimeout(180, TimeUnit.SECONDS)
            .build()
    }

    fun publish(report: PerfReport, shots: List<File>, endpoint: String): PublishResult {
        val url = endpoint.trim().trimEnd('/')
        if (url.isBlank()) return PublishResult(false, null, emptyList(), "no publish endpoint")
        if (!url.startsWith("https://")) return PublishResult(false, null, emptyList(), "publish endpoint must use https")

        val images = JSONArray()
        shots.forEach { file ->
            images.put(Base64.encodeToString(file.readBytes(), Base64.NO_WRAP))
        }

        val payload = JSONObject().apply {
            put("id", report.id)
            put("report", report.toJson())
            put("screenshots", images)
        }

        val request = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody(jsonType))
            .header("User-Agent", "WinScaler")
            .build()

        return try {
            http.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                val obj = runCatching { JSONObject(body) }.getOrNull()
                if (!response.isSuccessful) {
                    val error = obj?.optString("error").orEmpty().ifBlank { "HTTP ${response.code}" }
                    return PublishResult(false, null, emptyList(), error)
                }
                val imageUrls = ArrayList<String>()
                obj?.optJSONArray("images")?.let { array ->
                    for (i in 0 until array.length()) imageUrls += array.optString(i)
                }
                PublishResult(true, obj?.optString("url")?.takeIf { it.isNotBlank() }, imageUrls)
            }
        } catch (t: Throwable) {
            PublishResult(false, null, emptyList(), t.message ?: t.javaClass.simpleName)
        }
    }
}
