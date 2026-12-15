package com.winlator.cmod.bench

import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * One performance test: nine minutes of a running game, with its frames and the device's load.
 *
 * The JSON carries both the fields this app reads back and the field names the WinScaler website
 * uses for its catalog (`juego`, `fps`, `hardware`, …), so the same file can be shown there without
 * a translation step.
 */
data class PerfReport(
    val id: String,
    val createdAt: Long,
    val game: String,
    val exe: String,
    val container: String,
    val device: String,
    val soc: String,
    val gpu: String,
    val android: String,
    val driver: String,
    val renderer: String,
    val resolution: String,
    val wine: String,
    val appVersion: String,
    val durationSec: Int,
    val fpsAvg: Double,
    val fpsLow1: Double,
    val fpsLow01: Double,
    val frames: Double,
    val cpuPercent: Double,
    val gpuPercent: Double,
    val cpuClockMhz: Double,
    val gpuClockMhz: Double,
    val cpuTempMaxC: Double,
    val gpuTempMaxC: Double,
    val ramUsedMb: Double,
    val ramTotalMb: Double,
    val ramPercent: Double,
    val samples: Int,
    val fpsSeries: List<Int>,
    /** Image URLs once the report is published; the local file names before that. */
    val screenshots: List<String> = emptyList(),
    /** Stable WinScaler account ID used to link published reports on the website. */
    val accountId: String = "",
) {
    private fun n(v: Double): Double = if (v.isFinite()) v else 0.0

    val fpsAvgInt: Int get() = n(fpsAvg).roundToInt()
    val fpsLow1Int: Int get() = n(fpsLow1).roundToInt()

    private fun date(iso: Boolean): String {
        val pattern = if (iso) "yyyy-MM-dd'T'HH:mm:ss" else "yyyy-MM-dd HH:mm"
        return SimpleDateFormat(pattern, Locale.US).format(Date(createdAt))
    }

    private fun description(): String =
        "$durationSec s on $device: $fpsAvgInt FPS average, $fpsLow1Int FPS 1% low, " +
            "GPU ${n(gpuPercent).roundToInt()}%, CPU ${n(cpuPercent).roundToInt()}%, " +
            "RAM ${n(ramUsedMb).roundToInt()} MB. $gpu · $soc · $resolution."

    /** The report as committed to the site: native fields plus the catalog names the site reads. */
    fun toJson(imageUrls: List<String> = screenshots): JSONObject = JSONObject().apply {
        put("kind", "winscaler_perf_test")
        put("id", id)
        put("created", createdAt)

        // ---- native ----
        put("game", game)
        put("exe", exe)
        put("container", container)
        put("device", device)
        put("soc", soc)
        put("gpu", gpu)
        put("android", android)
        put("driver", driver)
        put("renderer", renderer)
        put("resolution", resolution)
        put("wine", wine)
        put("app_version", appVersion)
        put("account_id", accountId)
        put("duration_sec", durationSec)
        put("fps_avg", n(fpsAvg))
        put("fps_low1", n(fpsLow1))
        put("fps_low01", n(fpsLow01))
        put("frames", n(frames))
        put("cpu_percent", n(cpuPercent))
        put("gpu_percent", n(gpuPercent))
        put("cpu_clock_mhz", n(cpuClockMhz))
        put("gpu_clock_mhz", n(gpuClockMhz))
        put("cpu_temp_max_c", n(cpuTempMaxC))
        put("gpu_temp_max_c", n(gpuTempMaxC))
        put("ram_used_mb", n(ramUsedMb))
        put("ram_total_mb", n(ramTotalMb))
        put("ram_percent", n(ramPercent))
        put("samples", samples)
        put("fps_series", JSONArray(fpsSeries))
        put("screenshots", JSONArray(imageUrls))

        // ---- the website catalog's own field names ----
        put("juego", game)
        put("titulo", if (device.isBlank()) game else "$game · $device")
        put("tipo", "test")
        put("genero", "")
        put("imagen", imageUrls.firstOrNull() ?: "")
        put("descripcion", description())
        put("fps", fpsAvgInt)
        put("fps_min", fpsLow1Int)
        put("hardware", listOf(soc, gpu).filter { it.isNotBlank() }.joinToString(" · "))
        put("resolucion", resolution)
        put("preset", listOf(driver, renderer, wine).filter { it.isNotBlank() }.joinToString(" · "))
        put("etiquetas", JSONArray(listOf("test", "fps", soc, gpu).filter { it.isNotBlank() }))
        put("ajustes", JSONObject().apply {
            put("emulador", "WinScaler")
            put("wine", wine)
            put("driver", driver)
            put("renderer", renderer)
            put("resolucion", resolution)
        })
        put("notas", description())
        put("autor", "WinScaler")
        put("fecha", date(true))
        put("emulador", "WinScaler")
        put("emuladorVersion", appVersion)
        put("metricas", JSONObject().apply {
            put("fps_avg", n(fpsAvg))
            put("fps_low1", n(fpsLow1))
            put("fps_low01", n(fpsLow01))
            put("cpu_percent", n(cpuPercent))
            put("gpu_percent", n(gpuPercent))
            put("cpu_clock_mhz", n(cpuClockMhz))
            put("gpu_clock_mhz", n(gpuClockMhz))
            put("cpu_temp_max_c", n(cpuTempMaxC))
            put("gpu_temp_max_c", n(gpuTempMaxC))
            put("ram_used_mb", n(ramUsedMb))
            put("ram_total_mb", n(ramTotalMb))
            put("ram_percent", n(ramPercent))
        })
    }

    /** A short line for the quick menu's result card. */
    fun summaryLine(): String =
        "$fpsAvgInt FPS · 1% low $fpsLow1Int · GPU ${n(gpuPercent).roundToInt()}% · " +
            "CPU ${n(cpuPercent).roundToInt()}% · RAM ${n(ramUsedMb).roundToInt()} MB"

    companion object {
        fun fromJson(o: JSONObject): PerfReport {
            val shots = o.optJSONArray("screenshots")
            val urls = ArrayList<String>()
            if (shots != null) for (i in 0 until shots.length()) urls += shots.optString(i)
            val series = o.optJSONArray("fps_series")
            val fps = ArrayList<Int>()
            if (series != null) for (i in 0 until series.length()) fps += series.optInt(i)
            return PerfReport(
                id = o.optString("id"),
                createdAt = o.optLong("created"),
                game = o.optString("game"),
                exe = o.optString("exe"),
                container = o.optString("container"),
                device = o.optString("device"),
                soc = o.optString("soc"),
                gpu = o.optString("gpu"),
                android = o.optString("android"),
                driver = o.optString("driver"),
                renderer = o.optString("renderer"),
                resolution = o.optString("resolution"),
                wine = o.optString("wine"),
                appVersion = o.optString("app_version"),
                durationSec = o.optInt("duration_sec"),
                fpsAvg = o.optDouble("fps_avg", 0.0),
                fpsLow1 = o.optDouble("fps_low1", 0.0),
                fpsLow01 = o.optDouble("fps_low01", 0.0),
                frames = o.optDouble("frames", 0.0),
                cpuPercent = o.optDouble("cpu_percent", 0.0),
                gpuPercent = o.optDouble("gpu_percent", 0.0),
                cpuClockMhz = o.optDouble("cpu_clock_mhz", 0.0),
                gpuClockMhz = o.optDouble("gpu_clock_mhz", 0.0),
                cpuTempMaxC = o.optDouble("cpu_temp_max_c", 0.0),
                gpuTempMaxC = o.optDouble("gpu_temp_max_c", 0.0),
                ramUsedMb = o.optDouble("ram_used_mb", 0.0),
                ramTotalMb = o.optDouble("ram_total_mb", 0.0),
                ramPercent = o.optDouble("ram_percent", 0.0),
                samples = o.optInt("samples"),
                fpsSeries = fps,
                screenshots = urls,
                accountId = o.optString("account_id"),
            )
        }
    }
}
