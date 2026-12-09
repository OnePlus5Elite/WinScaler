package com.winlator.cmod.ui.glass

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver

/**
 * Shared running state for the ambient backdrop. The background only moves while the app screen
 * is actually in front, no full-screen glass dialog is open, the user has not asked for the
 * simplified glass and the system is not saving power. [autoReduced] turns the motion off when the
 * UI itself cannot keep up; the glass then keeps its static backdrop and drops the live shaders.
 */
object GlassMotion {
    var dialogsOpen by mutableIntStateOf(0)
        private set

    var autoReduced by mutableStateOf(false)
        private set

    private var slowWindows = 0

    fun pushDialog() {
        dialogsOpen++
    }

    fun popDialog() {
        if (dialogsOpen > 0) dialogsOpen--
    }

    fun resetAutoReduced() {
        slowWindows = 0
        autoReduced = false
    }

    internal fun recordFps(fps: Float) {
        if (fps < GlassTokens.ambientMinFps) {
            slowWindows++
            if (slowWindows >= GlassTokens.ambientSlowWindows) autoReduced = true
        } else {
            slowWindows = 0
        }
    }
}

@Composable
internal fun rememberAmbientMotionAllowed(): Boolean {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var resumed by remember(owner) {
        mutableStateOf(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) resumed = true
            else if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) resumed = false
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }

    var powerSave by remember(context) { mutableStateOf(isPowerSave(context)) }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(receiverContext: Context?, intent: Intent?) {
                powerSave = isPowerSave(context)
            }
        }
        val registered = runCatching {
            context.registerReceiver(receiver, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
        }.isSuccess
        onDispose { if (registered) runCatching { context.unregisterReceiver(receiver) } }
    }

    return resumed &&
        !powerSave &&
        GlassPrefs.enabled() &&
        !GlassPrefs.simple() &&
        !GlassMotion.autoReduced &&
        GlassMotion.dialogsOpen == 0
}

/** Watches the frames the ambient animation is already producing and degrades if they get slow. */
@Composable
internal fun AmbientFrameMonitor() {
    LaunchedEffect(Unit) {
        var last = 0L
        var elapsed = 0L
        var frames = 0
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) {
                    elapsed += now - last
                    frames++
                }
                last = now
            }
            if (elapsed >= GlassTokens.ambientFpsWindowNanos) {
                GlassMotion.recordFps(frames * 1_000_000_000f / elapsed)
                elapsed = 0L
                frames = 0
            }
        }
    }
}

private fun isPowerSave(context: Context): Boolean {
    val manager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
    return manager.isPowerSaveMode
}
