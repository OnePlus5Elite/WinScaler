package com.winlator.cmod

import android.app.Activity
import android.app.Application
import android.os.Bundle
import com.winlator.cmod.core.CrashReports
import com.winlator.cmod.ui.glass.GlassSupport

/** Installs the crash reporter in every process of the app (main screens and the game screen). */
class YurnApp : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashReports.install(this)
        com.winlator.cmod.ui.UiStrings.install(this)
        registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
                GlassSupport.applyDialogChrome(activity)
            }
            override fun onActivityStarted(activity: Activity) {}
            override fun onActivityResumed(activity: Activity) {}
            override fun onActivityPaused(activity: Activity) {}
            override fun onActivityStopped(activity: Activity) {}
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
            override fun onActivityDestroyed(activity: Activity) {}
        })
        // Singletons that hold Compose state are created here, outside any composition. Created
        // lazily by their first reader inside a composition, their state belonged to that
        // composition's snapshot, and a later frame crashed with "Reading a state that was
        // created after the snapshot was taken" (seen with the update download's progress).
        for (init in listOf<() -> Any>(
            { com.winlator.cmod.core.DownloadTracker.states },
            { com.winlator.cmod.core.LocalInstalls.revision },
            { com.winlator.cmod.contents.WrapperManager.revision },
            { com.winlator.cmod.contents.ContentFileImport.revision },
            { com.winlator.cmod.ui.LandscapeNavRail },
            { com.winlator.cmod.ui.theme.WinlatorThemeManager },
            { com.winlator.cmod.ui.quickmenu.QuickMenuHost },
        )) runCatching { init() }
        // A driver that crashed the app while being probed is not loaded here again.
        runCatching { com.winlator.cmod.core.GPUInformation.recoverFromProbeCrash(this) }
        // Performance controls (from Bannerlator): restore anything a killed session left changed,
        // probe root, load the global defaults.
        runCatching {
            com.winlator.cmod.perf.RootManager.onAppStartup(this)
            com.winlator.cmod.perf.TempWatchdog.init(this)
            com.winlator.cmod.perf.PerformanceSettings.init(this)
            com.winlator.cmod.perf.galaxy.GalaxyPerfManager.initialize(this)
        }
    }
}
