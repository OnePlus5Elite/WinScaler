package com.winlator.cmod.components

import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.Toast
import androidx.compose.runtime.mutableIntStateOf
import com.winlator.cmod.R
import com.winlator.cmod.XServerDisplayActivity
import com.winlator.cmod.components.offline.PrefixPlacer
import com.winlator.cmod.container.Container
import com.winlator.cmod.core.WineRegistryEditor
import com.winlator.cmod.ui.UiStrings
import com.winlator.cmod.xenvironment.components.GuestProgramLauncherComponent
import java.io.File
import java.io.RandomAccessFile
import java.security.MessageDigest
import java.util.UUID

/** Starts installers that need Wine in the selected container and records their actual exit status. */
object ComponentExecInstaller {
    private const val EXTRA_TOKEN = "component_setup_token"
    private const val SETUP_DIRECTORY = "YurNLator-Setup-"
    private const val ACCESS_RUNTIME = "art2k7min"
    // Archived Microsoft installer, matching the Access 2007 Runtime recipe in Winetricks.
    private const val ACCESS_SOURCE = "https://web.archive.org/web/20171024190041id_/http://download.microsoft.com/download/D/2/A/D2A2FC8B-0447-491C-A5EF-E8AA3A74FB98/AccessRuntime.exe"
    private const val MIRROR = "https://github.com/The412Banner/winlator-contents/releases/download/system-libraries-v1/"

    private val arguments = mapOf(
        "ie8_kb2936068" to "/passive /norestart",
        "oalinst" to "/s",
        "webview2" to "/silent /install",
        ACCESS_RUNTIME to "/q"
    )
    private val checksums = mapOf(
        "ie8_kb2936068" to "8bda23c78cdcd9d01c364a01c6d639dfb2d11550a5521b8a81c808c1a2b1824e",
        "oalinst" to "b8f39714d41e009f75efb183c37100f2cbabb71784bbd243be881ac5b42d86fd",
        "webview2" to "f2cc49863e221402d4664d9fa944a47f22543da2dcb363438c3e598789b9fd5b",
        ACCESS_RUNTIME to "a00a92fdc4ddc0dcf5d1964214a8d7e4c61bb036908a4b43b3700063eda9f4fb"
    )

    internal data class Setup(val container: Container, val name: String, val token: String, val directory: File) {
        val windowsDirectory get() = "C:\\$SETUP_DIRECTORY$token"
        val resultFile get() = File(directory, "result.txt")
    }

    @Volatile private var active: Setup? = null
    internal val revision = mutableIntStateOf(0)

    fun supports(component: Component): Boolean = component.name in arguments
    fun pendingComponentName(context: Context): String? = active?.name

    /** Prepares one setup without starting Wine. The catalog cannot supply shell arguments. */
    internal fun prepare(container: Container, component: Component): Setup {
        val args = arguments.getValue(component.name)
        val source = if (component.name == ACCESS_RUNTIME) ACCESS_SOURCE else "$MIRROR${component.name}.exe"
        val drive = File(container.rootDir, ".wine/drive_c")
        check(drive.isDirectory) { UiStrings.get(R.string.l_wc_no_prefix) }
        val token = UUID.randomUUID().toString()
        val setup = Setup(container, component.name, token, File(drive, "$SETUP_DIRECTORY$token"))
        synchronized(this) {
            check(active == null && GuestProgramLauncherComponent.getPid() <= 0) { UiStrings.get(R.string.l_wc_setup_busy) }
            active = setup
        }
        try {
            check(setup.directory.mkdir())
            val installer = File(setup.directory, "setup.exe")
            check(ComponentDownload.file(source, installer) {}) {
                UiStrings.get(R.string.l_wc_setup_download_failed)
            }
            RandomAccessFile(installer, "r").use {
                check(it.length() > 64 && it.readUnsignedShort() == 0x4d5a) { UiStrings.get(R.string.l_wc_setup_bad_file) }
            }
            val digest = MessageDigest.getInstance("SHA-256")
            installer.inputStream().use { from ->
                val buffer = ByteArray(64 * 1024)
                var count = from.read(buffer)
                while (count >= 0) {
                    digest.update(buffer, 0, count)
                    count = from.read(buffer)
                }
            }
            check(digest.digest().joinToString("") { "%02x".format(it) } == checksums.getValue(component.name)) {
                UiStrings.get(R.string.l_wc_setup_bad_file)
            }
            val path = setup.windowsDirectory
            File(setup.directory, "install.cmd").writeText(listOf(
                "@echo off",
                "cd /d $path",
                "start \"\" /wait $path\\setup.exe $args",
                "echo %errorlevel% > result.tmp",
                "move /y result.tmp result.txt > nul",
                "exit /b"
            ).joinToString("\r\n", postfix = "\r\n"), Charsets.US_ASCII)
            return setup
        } catch (e: Exception) {
            discard(setup)
            throw e
        }
    }

    internal fun launch(context: Context, setup: Setup) {
        try {
            context.startActivity(Intent(context, XServerDisplayActivity::class.java)
                .putExtra("container_id", setup.container.id).putExtra(EXTRA_TOKEN, setup.token))
        } catch (e: Exception) {
            discard(setup)
            throw e
        }
    }

    private fun find(container: Container, intent: Intent): Setup? = active?.takeIf {
        it.token == intent.getStringExtra(EXTRA_TOKEN) && it.container.rootDir == container.rootDir
    }

    @JvmStatic fun command(container: Container, intent: Intent): String? = find(container, intent)?.let {
        ComponentUndo.beginSession(container.rootDir, it.name)
        "cmd.exe /d /c ${it.windowsDirectory}\\install.cmd"
    }

    @JvmStatic fun hasResult(container: Container, intent: Intent): Boolean = find(container, intent)?.resultFile?.isFile == true

    @JvmStatic fun finish(context: Context, container: Container, intent: Intent) {
        val setup = find(container, intent) ?: return
        val status = runCatching { setup.resultFile.readText().trim().toIntOrNull() }.getOrNull()
        val completed = status == 0 || status == 3010 || status == 1641
        val missingAccess = completed && setup.name == ACCESS_RUNTIME && !hasAccessRuntime(container)
        val success = completed && !missingAccess
        try {
            setup.resultFile.delete()
            if (success) {
                ComponentUndo.finishSession(container.rootDir, setup.name)
                ComponentInstallRecords.add(context, container.id, setup.name)
            }
        } catch (e: Exception) {
            Log.e("ComponentExecInstaller", "Recording ${setup.name}", e)
        } finally {
            discard(setup)
        }
        val label = DependencyDetector.labelOf(setup.name)
        val message = when {
            success -> UiStrings.get(R.string.l_wc_1_s_installed, label)
            missingAccess -> UiStrings.get(R.string.l_wc_setup_access_missing)
            else -> UiStrings.get(R.string.l_wc_setup_failed, label, status?.toString() ?: "—")
        }
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            revision.intValue++
            Toast.makeText(context.applicationContext, message, Toast.LENGTH_LONG).show()
        }
    }

    private fun hasAccessRuntime(container: Container): Boolean {
        val drive = File(container.rootDir, ".wine/drive_c")
        return listOf("Program Files (x86)", "Program Files").any { base ->
            runCatching { PrefixPlacer.resolve(drive, "$base/Microsoft Office/Office12/MSACCESS.EXE").isFile }
                .getOrDefault(false)
        }
    }

    private fun discard(setup: Setup) {
        ComponentUndo.dropSession(setup.container.rootDir, setup.name)
        setup.directory.deleteRecursively()
        synchronized(this) { if (active == setup) active = null }
    }

    fun launchUninstaller(context: Context, container: Container, name: String, products: List<String>) {
        throw UnsupportedOperationException("$name was installed by its own setup: remove it from Windows' Programs (Control Panel) in the container")
    }

    private data class WinVer(
        val version: String, val build: String, val csd: String,
        val product: String, val spLevel: Int, val major: Int, val minor: Int,
    )

    // winetricks/winecfg-aligned values for the versions used by the system-library set.
    private val WIN_VERSIONS = mapOf(
        "win20" to WinVer("4.0", "1381", "Service Pack 6a", "Microsoft Windows NT", 6, 4, 0),
        "winxp" to WinVer("5.1", "2600", "Service Pack 3", "Microsoft Windows XP", 3, 5, 1),
        "win2k" to WinVer("5.0", "2195", "Service Pack 4", "Microsoft Windows 2000", 4, 5, 0),
        "win2k3" to WinVer("5.2", "3790", "Service Pack 2", "Microsoft Windows 2003", 2, 5, 2),
        "vista" to WinVer("6.0", "6002", "Service Pack 2", "Microsoft Windows Vista", 2, 6, 0),
        "win7" to WinVer("6.1", "7601", "Service Pack 1", "Microsoft Windows 7", 1, 6, 1),
        "win8" to WinVer("6.2", "9200", "", "Microsoft Windows 8", 0, 6, 2),
        "win81" to WinVer("6.3", "9600", "", "Microsoft Windows 8.1", 0, 6, 3),
        "win10" to WinVer("10.0", "19043", "", "Microsoft Windows 10", 0, 10, 0),
        "win11" to WinVer("10.0", "22000", "", "Microsoft Windows 11", 0, 10, 0),
    )

    /** Set the prefix's reported Windows version (system.reg), mirroring winecfg's version dropdown. */
    internal fun setWindowsVersion(systemReg: File, version: String) {
        val v = WIN_VERSIONS[version] ?: return
        if (!systemReg.exists()) return
        WineRegistryEditor(systemReg).use { reg ->
            reg.setCreateKeyIfNotExist(true)
            for (base in listOf(
                "Software\\Microsoft\\Windows NT\\CurrentVersion",
                "Software\\Wow6432Node\\Microsoft\\Windows NT\\CurrentVersion",
            )) {
                reg.setStringValue(base, "CurrentVersion", v.version)
                reg.setStringValue(base, "CurrentBuildNumber", v.build)
                reg.setStringValue(base, "CSDVersion", v.csd)
                reg.setStringValue(base, "ProductName", v.product)
                if (v.major >= 10) {
                    reg.setDwordValue(base, "CurrentMajorVersionNumber", v.major)
                    reg.setDwordValue(base, "CurrentMinorVersionNumber", v.minor)
                } else {
                    reg.removeValue(base, "CurrentMajorVersionNumber")
                    reg.removeValue(base, "CurrentMinorVersionNumber")
                }
            }
            reg.setStringValue("System\\CurrentControlSet\\Control\\ProductOptions", "ProductType", "WinNT")
            reg.setDwordValue("System\\CurrentControlSet\\Control\\Windows", "CSDVersion", v.spLevel shl 8)
            // Drop any per-app version override so the global version takes effect.
            reg.removeValue("Software\\Wine\\AppDefaults", "Version")
        }
    }
}
