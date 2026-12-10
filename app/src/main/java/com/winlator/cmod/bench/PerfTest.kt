package com.winlator.cmod.bench

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.PixelCopy
import android.view.SurfaceView
import androidx.preference.PreferenceManager
import com.winlator.cmod.BuildConfig
import com.winlator.cmod.XServerDisplayActivity
import com.winlator.cmod.core.GPUInformation
import com.winlator.cmod.widget.banner.HudMetrics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.roundToInt

/**
 * In-game performance test: the game runs for [DURATION_SEC] seconds, the runner samples the same
 * metrics the HUD shows (once a second), takes three screenshots (at 3, 6 and 9 minutes) and, at
 * the end, saves a report on the device and publishes it to the WinScaler website when a GitHub
 * token is configured.
 *
 * The frame counter is [com.winlator.cmod.widget.WinlatorHUD], borrowed through
 * [com.winlator.cmod.session.HudController.acquireTestCounter]: it counts the game's frames with
 * the same code the benchmark uses. The HUD itself is never shown by the test.
 *
 * All the resource-heavy work runs off the main thread; only the view/HUD calls and PixelCopy are
 * posted to it.
 */
object PerfTestRunner {
    const val DURATION_SEC = 540
    private val SHOT_AT = intArrayOf(180, 360, 540)

    private const val PREFS = "perf_test"
    private const val KEY_TOKEN = "publish_token"
    private const val KEY_REPO = "publish_repo"
    const val DEFAULT_REPO = "OnePlus5Elite/WinScaler-web"

    enum class Phase { IDLE, RUNNING, FINISHING, PUBLISHING, DONE, ERROR, CANCELLED }

    data class State(
        val phase: Phase = Phase.IDLE,
        val elapsedSec: Int = 0,
        val totalSec: Int = DURATION_SEC,
        val shots: Int = 0,
        val message: String = "",
        val report: PerfReport? = null,
        val localDir: String? = null,
        val siteUrl: String? = null,
        val publishError: String? = null,
    ) {
        val running: Boolean
            get() = phase == Phase.RUNNING || phase == Phase.FINISHING || phase == Phase.PUBLISHING
    }

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())
    @Volatile private var job: Job? = null

    // ---- Publishing settings (stored on the device, never uploaded anywhere else) ----

    private fun prefs(context: Context): SharedPreferences =
        PreferenceManager.getDefaultSharedPreferences(context)

    fun token(context: Context): String =
        prefs(context).getString(KEY_TOKEN, "").orEmpty().ifBlank { BuildConfig.PERF_PUBLISH_TOKEN }

    fun repo(context: Context): String =
        prefs(context).getString(KEY_REPO, DEFAULT_REPO).orEmpty().ifBlank { DEFAULT_REPO }

    /** [token] null keeps the saved one; a blank string clears it (the build default may still apply). */
    fun savePublishConfig(context: Context, token: String?, repo: String) {
        val editor = prefs(context).edit()
            .putString(KEY_REPO, repo.trim().ifBlank { DEFAULT_REPO })
        if (token != null) editor.putString(KEY_TOKEN, token.trim())
        editor.apply()
    }

    @JvmStatic
    fun start(activity: XServerDisplayActivity) {
        if (job?.isActive == true) return
        _state.value = State(phase = Phase.RUNNING, message = "")
        job = scope.launch { run(activity) }
    }

    @JvmStatic
    fun cancel() {
        val j = job ?: return
        job = null
        j.cancel()
        _state.value = _state.value.copy(phase = Phase.CANCELLED, message = "")
    }

    private suspend fun <T> onMain(block: () -> T): T = suspendCancellableCoroutine { cont ->
        mainHandler.post {
            try {
                if (cont.isActive) cont.resume(block())
            } catch (t: Throwable) {
                if (cont.isActive) cont.resumeWithException(t)
            }
        }
    }

    private suspend fun run(activity: XServerDisplayActivity) {
        val app = activity.applicationContext
        val surface = activity.getXServerView() as? SurfaceView
        if (surface == null) {
            fail("the game has not started yet")
            return
        }

        val hud = activity.getHud()
        val counter = runCatching { onMain { hud.acquireTestCounter() } }.getOrNull()
        if (counter == null) {
            fail("the renderer is not ready")
            return
        }

        val startedAt = System.currentTimeMillis()
        val id = buildId(startedAt)
        val dir = File(app.filesDir, "perf_tests/$id").apply { mkdirs() }
        val metrics = HudMetrics(app)
        runCatching { metrics.snapshot() } // primes the delta-based CPU / GPU / network readers

        val samples = ArrayList<HudMetrics.Snapshot>(DURATION_SEC)
        val fpsSeries = ArrayList<Int>(DURATION_SEC)
        val shots = ArrayList<File>(3)
        val fpsAcc = Acc()
        var bench = DoubleArray(5)
        var nextShot = 0

        try {
            counter.benchStart()
            val t0 = SystemClock.elapsedRealtime()
            while (true) {
                val elapsed = ((SystemClock.elapsedRealtime() - t0) / 1000L).toInt()
                if (activity.isDestroyed || activity.isFinishing) throw IllegalStateException("the game was closed")

                val snap = runCatching { metrics.snapshot() }.getOrNull()
                if (snap != null) {
                    samples += snap
                    fpsAcc.add(snap)
                }
                fpsSeries += counter.gameFps().roundToInt().coerceAtLeast(0)

                if (nextShot < SHOT_AT.size && elapsed >= SHOT_AT[nextShot]) {
                    val bmp = capture(surface)
                    if (bmp != null) {
                        val file = File(dir, "shot${nextShot + 1}.jpg")
                        saveShot(bmp, file)
                        shots += file
                        nextShot++
                    }
                }

                _state.value = _state.value.copy(
                    phase = Phase.RUNNING,
                    elapsedSec = elapsed.coerceAtMost(DURATION_SEC),
                    shots = shots.size,
                    totalSec = DURATION_SEC,
                )
                if (elapsed >= DURATION_SEC) break
                delay(1000L)
            }

            // Retry the next pending screenshot once if it could not be taken at its scheduled second.
            if (nextShot < SHOT_AT.size) {
                val bmp = capture(surface)
                if (bmp != null) {
                    val file = File(dir, "shot${nextShot + 1}.jpg")
                    saveShot(bmp, file)
                    shots += file
                    nextShot++
                }
            }
            bench = counter.benchResult(true)
        } catch (c: kotlinx.coroutines.CancellationException) {
            _state.value = _state.value.copy(phase = Phase.CANCELLED, message = "")
            throw c
        } catch (t: Throwable) {
            fail(t.message ?: t.javaClass.simpleName)
            return
        } finally {
            withContext(NonCancellable) { runCatching { onMain { hud.releaseTestCounter() } } }
        }

        _state.value = _state.value.copy(phase = Phase.FINISHING, elapsedSec = DURATION_SEC, shots = shots.size)

        val fpsFallback = fpsSeries.filter { it > 0 }.let { if (it.isEmpty()) 0.0 else it.average() }
        val avg = if (bench[0] > 0) bench[0] else fpsFallback
        val report = PerfReport(
            id = id,
            createdAt = startedAt,
            game = activity.getShortcut()?.name ?: activity.getContainer()?.getName() ?: "Game",
            exe = activity.getShortcut()?.path?.let { it.substringAfterLast('\\').substringAfterLast('/') } ?: "",
            container = activity.getContainer()?.getName() ?: "",
            device = deviceString(),
            soc = socString(),
            gpu = gpuString(app),
            android = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            driver = activity.getContainer()?.getGraphicsDriver() ?: "",
            renderer = activity.getShortcut()?.getRendererDriverId()
                ?.ifBlank { activity.getContainer()?.getGraphicsDriver() ?: "" }
                ?: (activity.getContainer()?.getGraphicsDriver() ?: ""),
            resolution = activity.getContainer()?.getScreenSize() ?: "",
            wine = activity.getShortcut()?.getWineVersion() ?: activity.getContainer()?.getWineVersion() ?: "",
            appVersion = BuildConfig.VERSION_NAME,
            durationSec = DURATION_SEC,
            fpsAvg = avg,
            fpsLow1 = bench[1],
            fpsLow01 = bench[2],
            frames = if (bench[3] > 0) bench[3] else fpsSeries.sumOf { it }.toDouble(),
            cpuPercent = fpsAcc.avg(fpsAcc.cpuSum, fpsAcc.cpuN),
            gpuPercent = fpsAcc.avg(fpsAcc.gpuSum, fpsAcc.gpuN),
            cpuClockMhz = fpsAcc.avg(fpsAcc.cpuClkSum, fpsAcc.cpuClkN),
            gpuClockMhz = fpsAcc.avg(fpsAcc.gpuClkSum, fpsAcc.gpuClkN),
            cpuTempMaxC = fpsAcc.cpuTempMax,
            gpuTempMaxC = fpsAcc.gpuTempMax,
            ramUsedMb = fpsAcc.avg(fpsAcc.ramSum, fpsAcc.ramN) / MB,
            ramTotalMb = fpsAcc.ramTotal / MB,
            ramPercent = fpsAcc.avg(fpsAcc.ramPctSum, fpsAcc.ramPctN),
            samples = fpsAcc.samples,
            fpsSeries = fpsSeries,
            screenshots = shots.map { it.name },
        )

        runCatching { File(dir, "report.json").writeText(report.toJson(shots.map { it.name }).toString(2)) }
        _state.value = _state.value.copy(
            phase = Phase.DONE,
            report = report,
            localDir = dir.absolutePath,
        )

        val token = token(app)
        if (token.isBlank()) {
            _state.value = _state.value.copy(message = "no-token")
            return
        }

        _state.value = _state.value.copy(phase = Phase.PUBLISHING)
        val result = runCatching { SitePublisher.publish(report, shots, token, repo(app)) }
        val published = result.getOrNull()
        if (published != null && published.ok) {
            _state.value = _state.value.copy(
                phase = Phase.DONE,
                report = report.copy(screenshots = published.images),
                siteUrl = published.url,
                publishError = null,
                message = "",
            )
        } else {
            val error = published?.error ?: result.exceptionOrNull()?.message ?: "unknown error"
            _state.value = _state.value.copy(
                phase = Phase.DONE,
                publishError = error,
                message = "",
            )
        }
    }

    private fun fail(message: String) {
        _state.value = _state.value.copy(phase = Phase.ERROR, message = message)
    }

    private fun buildId(now: Long): String {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date(now))
        val rand = (now % 0xFFFF).toString(16).padStart(4, '0')
        return "$stamp-$rand"
    }

    private fun deviceString(): String {
        val maker = Build.MANUFACTURER.orEmpty().replaceFirstChar { it.uppercaseChar() }
        return listOf(maker, Build.MODEL.orEmpty()).filter { it.isNotBlank() }.joinToString(" ")
    }

    private fun socString(): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
            listOf(Build.SOC_MANUFACTURER, Build.SOC_MODEL).filter { !it.isNullOrBlank() }.joinToString(" ")
        else Build.HARDWARE.orEmpty()

    private fun gpuString(app: Context): String =
        runCatching { GPUInformation.getRenderer(null, app) }.getOrNull()?.takeIf { it.isNotBlank() }
            ?: Build.HARDWARE.orEmpty()

    private suspend fun capture(view: SurfaceView): Bitmap? = suspendCancellableCoroutine { cont ->
        mainHandler.post {
            val w = view.width
            val h = view.height
            if (w <= 0 || h <= 0) {
                if (cont.isActive) cont.resume(null)
                return@post
            }
            val bitmap = try {
                Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            } catch (t: Throwable) {
                if (cont.isActive) cont.resume(null)
                return@post
            }
            try {
                PixelCopy.request(view, bitmap, { result ->
                    if (result == PixelCopy.SUCCESS && cont.isActive) {
                        cont.resume(bitmap)
                    } else {
                        bitmap.recycle()
                        if (cont.isActive) cont.resume(null)
                    }
                }, mainHandler)
            } catch (t: Throwable) {
                bitmap.recycle()
                if (cont.isActive) cont.resume(null)
            }
        }
    }

    private fun saveShot(bitmap: Bitmap, file: File) {
        file.parentFile?.mkdirs()
        val maxWidth = 1280
        val scaled = if (bitmap.width > maxWidth) {
            val height = (bitmap.height.toFloat() * maxWidth / bitmap.width).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(bitmap, maxWidth, height, true)
        } else bitmap
        FileOutputStream(file).use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)
        }
        if (scaled !== bitmap) scaled.recycle()
        bitmap.recycle()
    }

    private const val MB = 1024.0 * 1024.0

    /** Running totals for the 1 s samples; only the values a reader actually returned are averaged. */
    private class Acc {
        var samples = 0
        var cpuSum = 0.0; var cpuN = 0
        var gpuSum = 0.0; var gpuN = 0
        var cpuClkSum = 0.0; var cpuClkN = 0
        var gpuClkSum = 0.0; var gpuClkN = 0
        var ramSum = 0.0; var ramN = 0
        var ramPctSum = 0.0; var ramPctN = 0
        var ramTotal = 0.0
        var cpuTempMax = 0.0
        var gpuTempMax = 0.0

        fun add(s: HudMetrics.Snapshot) {
            samples++
            s.cpuPercent?.let { cpuSum += it; cpuN++ }
            s.gpuPercent?.let { gpuSum += it; gpuN++ }
            s.cpuClockMhz?.let { cpuClkSum += it; cpuClkN++ }
            s.gpuClockMhz?.let { gpuClkSum += it; gpuClkN++ }
            if (s.ramUsedBytes > 0) { ramSum += s.ramUsedBytes.toDouble(); ramN++ }
            if (s.ramTotalBytes > 0) ramTotal = s.ramTotalBytes.toDouble()
            if (s.ramPercent > 0f) { ramPctSum += s.ramPercent; ramPctN++ }
            s.cpuTempC?.let { if (it.toDouble() > cpuTempMax) cpuTempMax = it.toDouble() }
            s.gpuTempC?.let { if (it.toDouble() > gpuTempMax) gpuTempMax = it.toDouble() }
        }

        fun avg(sum: Double, n: Int): Double = if (n > 0) sum / n else 0.0
    }
}
