package com.winlator.cmod.session

import android.util.Log
import com.winlator.cmod.container.Container
import com.winlator.cmod.container.Shortcut
import com.winlator.cmod.core.GameFiles
import java.io.File
import java.util.Locale

/**
 * Whether a shortcut is a Steam game and whether the Steam client is installed in its container.
 * The launch screen asks before starting the game; the game card uses the same answer for its note.
 * It only reads files under the container's drive C: and the game's own folder.
 */
object SteamClientCheck {
    private const val TAG = "SteamClientCheck"
    private const val CLIENT_DLL = "steamclient64.dll"
    private const val FH5_APP_ID = 1551360
    private val CLIENT_DIRS = listOf(
        "Program Files (x86)/Steam",
        "Program Files/Steam",
        "Steam",
    )

    data class Status(
        /** The shortcut uses Steam (app id, a steam_api dll, or the game's own Steam files). */
        val steamGame: Boolean,
        /** C:\Program Files (x86)\Steam\steamclient64.dll exists in the container. */
        val clientInstalled: Boolean,
        /** The app's Goldberg emulator already replaced the game's steam_api dll. */
        val emulated: Boolean,
        /** Forza Horizon 5: the game the Steam note in the card is written for. */
        val forza: Boolean,
        val appId: Int,
        /** The check itself failed; the caller must launch anyway and only log it. */
        val error: String? = null,
    )

    @JvmStatic
    fun check(container: Container?, shortcut: Shortcut?): Status {
        if (container == null || shortcut == null) {
            return Status(false, true, false, false, 0)
        }
        return try {
            val shortcutAppId = shortcut.getExtra("steamAppId", "").trim().toIntOrNull() ?: 0
            val exe = GameFiles.executable(shortcut)
            val dirs = gameDirs(exe)
            val appIdFile = dirs.firstOrNull { File(it, "steam_appid.txt").isFile }
            val fileAppId = appIdFile?.let {
                runCatching { File(it, "steam_appid.txt").readText().trim().toInt() }.getOrNull() ?: 0
            } ?: 0
            val path = shortcut.path.lowercase(Locale.ROOT).replace('\\', '/')
            val steamApi = dirs.any(::hasSteamApi)
            val steamAppId = appIdFile != null
            val emulated = dirs.any(::isGoldbergApplied)
            val forza = isForza(shortcut, exe)
            val appId = shortcutAppId.takeIf { it > 0 }
                ?: fileAppId.takeIf { it > 0 }
                ?: if (forza) FH5_APP_ID else 0
            val steamGame = appId > 0 ||
                path.contains("steamapps/common/") ||
                steamApi ||
                steamAppId ||
                forza
            Status(steamGame, hasClient(container), emulated, forza, appId)
        } catch (t: Throwable) {
            Log.w(TAG, "cannot check the Steam client; launching anyway", t)
            Status(false, true, false, false, 0,
                t.javaClass.simpleName + (t.message?.let { ": $it" } ?: ""))
        }
    }

    /** The Steam client the game expects: C:\Program Files (x86)\Steam\steamclient64.dll. */
    private fun hasClient(container: Container): Boolean {
        val driveC = File(container.rootDir, ".wine/drive_c")
        if (!driveC.isDirectory) {
            // A fresh container gets its prefix in prepareWineRuntime, after this check.
            Log.i(TAG, "container prefix has no drive_c yet; skipping the Steam client check")
            return true
        }
        return CLIENT_DIRS.any { File(File(driveC, it), CLIENT_DLL).isFile }
    }

    /** The game's own folders for the automatic Steam DLL preparation. */
    @JvmStatic
    fun gameDirs(shortcut: Shortcut?): List<File> =
        if (shortcut == null) emptyList() else gameDirs(GameFiles.executable(shortcut))

    /** The exe's folder and up to two above it (Unreal games keep the dll above Binaries/Win64). */
    private fun gameDirs(exe: File?): List<File> {
        val out = ArrayList<File>(3)
        var dir = exe?.parentFile
        repeat(3) {
            if (dir != null) {
                out += dir
                dir = dir.parentFile
            }
        }
        return out
    }

    private fun hasSteamApi(dir: File): Boolean =
        File(dir, "steam_api64.dll").isFile || File(dir, "steam_api.dll").isFile

    /** Goldberg keeps the game's original dll as <dll>.bak and adds steam_settings. */
    private fun isGoldbergApplied(dir: File): Boolean =
        (File(dir, "steam_api64.dll.bak").isFile || File(dir, "steam_api.dll.bak").isFile) &&
            File(dir, "steam_settings").isDirectory

    private fun isForza(shortcut: Shortcut, exe: File?): Boolean = sequenceOf(
        shortcut.name,
        shortcut.desktopName,
        exe?.name,
    ).filterNotNull().any { value ->
        value.lowercase(Locale.ROOT).filter(Char::isLetterOrDigit).contains("forzahorizon5")
    }
}
