package com.winlator.cmod.components

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.winlator.cmod.MainActivity
import com.winlator.cmod.R
import com.winlator.cmod.core.DownloadTracker
import java.util.concurrent.ConcurrentHashMap

/** Keeps user-started component downloads and installs running while the UI is hidden. */
class ComponentDownloadService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var wakeLock: PowerManager.WakeLock? = null
    private var startId = 0
    private val update = object : Runnable {
        override fun run() {
            if (active.isEmpty()) {
                stopSelfResult(startId)
                return
            }
            updateWakeLock()
            getSystemService(NotificationManager::class.java).notify(NOTIFICATION, notification())
            handler.postDelayed(this, 1000)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, getString(R.string.component_downloads), NotificationManager.IMPORTANCE_LOW)
        )
        wakeLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "YurNLator::ComponentDownload")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        this.startId = startId
        startForeground(NOTIFICATION, notification())
        handler.removeCallbacks(update)
        update.run()
        return START_NOT_STICKY
    }

    @SuppressLint("WakelockTimeout")
    private fun updateWakeLock() {
        val lock = wakeLock ?: return
        val working = active.keys.any { DownloadTracker.state(it)?.paused != true }
        if (working && !lock.isHeld) lock.acquire()
        if (!working && lock.isHeld) lock.release()
    }

    override fun onDestroy() {
        handler.removeCallbacks(update)
        wakeLock?.takeIf { it.isHeld }?.release()
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    private fun notification(): android.app.Notification {
        val entry = active.entries.firstOrNull()
        val state = entry?.let { DownloadTracker.state(it.key) }
        val pct = state?.percent ?: -1
        val open = PendingIntent.getActivity(this, 0,
            Intent.makeMainActivity(ComponentName(this, MainActivity::class.java))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED),
            PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.winlator_mark)
            .setContentTitle(entry?.value ?: getString(R.string.component_downloads))
            .setContentText(getString(when {
                state?.paused == true -> R.string.l_sts_paused
                state?.installing == true -> R.string.l_dl_installing
                else -> R.string.l_ob_downloading
            }))
            .setProgress(100, pct.coerceAtLeast(0), pct < 0 || state?.installing == true)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setContentIntent(open)
            .build()
    }

    companion object {
        private const val CHANNEL = "yurn_component_downloads"
        private const val NOTIFICATION = 4712
        private val active = ConcurrentHashMap<String, String>()

        internal fun track(context: Context, key: String, title: String) {
            active[key] = title
            val app = context.applicationContext
            try {
                app.startForegroundService(Intent(app, ComponentDownloadService::class.java))
            } catch (e: RuntimeException) {
                Log.w("ComponentDownload", "Could not start the download service", e)
            }
        }

        internal fun untrack(key: String) {
            active.remove(key)
        }
    }
}
