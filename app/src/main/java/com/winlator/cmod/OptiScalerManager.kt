package com.winlator.cmod

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.util.Log
import com.winlator.cmod.container.Shortcut
import com.winlator.cmod.core.GameFiles
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.ZipInputStream

object OptiScalerManager {
    private const val TAG = "OptiScaler"
    const val RELEASE_URL = "https://github.com/optiscaler/OptiScaler/releases/tag/v0.9.5"
    private const val PREFS = "optiscaler_prefs"
    private const val KEY_PACKAGE_URI = "package_uri"
    private const val KEY_PACKAGE_NAME = "package_name"

    private val MARKERS = listOf("OptiScaler.ini", "OptiScaler.log")
    private val KNOWN_FILES = listOf(
        "OptiScaler.ini", "OptiScaler.log", "OptiScaler.dll", "OptiScaler.asi",
        "dxgi.dll", "d3d12.dll", "winmm.dll", "dbghelp.dll", "version.dll",
        "wininet.dll", "winhttp.dll", "nvngx.dll", "libxess.dll", "libxess_dx11.dll",
        "amd_fidelityfx_dx12.dll", "amd_fidelityfx_vk.dll", "amd_fidelityfx_upscaler_dx12.dll",
        "nvapi64.dll", "fakenvapi.ini", "dlssg_to_fsr3_amd_is_better.dll",
        "dlssg_to_fsr3.ini", "xess.dll", "XeSS.dll"
    )
    private val KNOWN_DIRS = listOf("D3D12_Optiscaler", "DlssOverrides", "Licenses", "plugins")

    data class GameTarget(val exe: File, val folder: File)

    @JvmStatic
    fun resolveTarget(shortcut: Shortcut): GameTarget? {
        val exe = GameFiles.executable(shortcut)
        if (exe == null) {
            Log.w(TAG, "Executable not found for shortcut '${shortcut.name}' path='${shortcut.path}'")
            return null
        }
        val folder = exe.parentFile
        if (folder == null) {
            Log.w(TAG, "Game folder not found for executable '${exe.absolutePath}'")
            return null
        }
        return GameTarget(exe, folder)
    }

    @JvmStatic
    fun isInstalled(folder: File): Boolean {
        if (!folder.isDirectory) return false
        if (MARKERS.any { File(folder, it).isFile }) return true
        // Heuristic: nvngx.dll together with another OptiScaler-known dll
        val hasNvngx = File(folder, "nvngx.dll").isFile
        val hasDxgi = File(folder, "dxgi.dll").isFile
        val hasOptiDll = File(folder, "OptiScaler.dll").isFile || File(folder, "OptiScaler.asi").isFile
        return hasOptiDll || (hasNvngx && hasDxgi && File(folder, "libxess.dll").isFile)
    }

    @JvmStatic
    fun installedFiles(folder: File): List<File> {
        val out = ArrayList<File>()
        for (name in KNOWN_FILES) {
            val f = File(folder, name)
            if (f.exists()) out.add(f)
        }
        for (name in KNOWN_DIRS) {
            val d = File(folder, name)
            if (d.exists()) out.add(d)
        }
        // also remove loose OptiScaler*.dll
        folder.listFiles()?.forEach { f ->
            val n = f.name.lowercase(Locale.ROOT)
            if (n.startsWith("optiscaler") && f.isFile && !out.contains(f)) out.add(f)
        }
        return out
    }

    @JvmStatic
    fun remove(folder: File): Boolean {
        var ok = true
        for (f in installedFiles(folder)) {
            ok = deleteRecursivelyCompat(f) && ok
        }
        return ok
    }

    private fun deleteRecursivelyCompat(file: File): Boolean {
        if (file.isDirectory) {
            file.listFiles()?.forEach { deleteRecursivelyCompat(it) }
        }
        return !file.exists() || file.delete()
    }

    @JvmStatic
    fun savePackage(context: Context, uri: Uri, name: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_PACKAGE_URI, uri.toString())
            .putString(KEY_PACKAGE_NAME, name)
            .apply()
        try {
            context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: Exception) {
        }
    }

    @JvmStatic
    fun getPackageUri(context: Context): Uri? {
        val s = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_PACKAGE_URI, null) ?: return null
        return runCatching { Uri.parse(s) }.getOrNull()
    }

    @JvmStatic
    fun getPackageName(context: Context): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_PACKAGE_NAME, null)

    @JvmStatic
    fun installAuto(context: Context, gameFolder: File): File {
        val uri = getPackageUri(context) ?: throw IllegalStateException("NO_PACKAGE")
        val name = (getPackageName(context) ?: uri.lastPathSegment ?: "").lowercase(Locale.ROOT)
        when {
            name.endsWith(".zip") -> installZip(context, uri, gameFolder)
            name.endsWith(".7z") -> install7z(context, uri, gameFolder)
            else -> throw IllegalArgumentException("BAD_ARCHIVE")
        }
        return gameFolder
    }

    private fun installZip(context: Context, uri: Uri, gameFolder: File) {
        val resolver = context.contentResolver
        val input = resolver.openInputStream(uri) ?: throw IllegalArgumentException("BAD_ARCHIVE")
        ZipInputStream(BufferedInputStream(input)).use { zip ->
            var entry = zip.nextEntry
            var wroteAny = false
            val root = gameFolder.canonicalFile
            while (entry != null) {
                val rawName = entry.name.replace('\\', '/')
                val safeName = normalizeZipEntryName(rawName)
                if (safeName != null) {
                    val outFile = File(root, safeName)
                    val canon = outFile.canonicalFile
                    if (!canon.path.startsWith(root.path + File.separator) && canon != root) {
                        throw SecurityException("BAD_ENTRY")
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
            if (!wroteAny) throw IllegalArgumentException("BAD_ARCHIVE")
        }
    }

    private fun install7z(context: Context, uri: Uri, gameFolder: File) {
        val resolver = context.contentResolver
        val tmp = File(context.cacheDir, "optiscaler_pkg.7z")
        try {
            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tmp).use { out -> input.copyTo(out) }
            } ?: throw IllegalArgumentException("BAD_ARCHIVE")

            val unpackDir = File(context.cacheDir, "optiscaler_unpack")
            if (unpackDir.exists()) unpackDir.deleteRecursively()
            unpackDir.mkdirs()

            val sevenZip = com.winlator.cmod.core.unpack.SevenZip
            if (!sevenZip.isAvailable(context)) throw IllegalStateException("NO_7Z")
            val proc = sevenZip.newProcess(context, "x", "-y", "-o${unpackDir.absolutePath}", tmp.absolutePath).start()
            val code = proc.waitFor()
            if (code != 0) throw IllegalArgumentException("BAD_ARCHIVE")

            // flatten single wrapper dir if present
            val sourceRoot = unwrapSingleDir(unpackDir)
            val root = gameFolder.canonicalFile
            var wroteAny = false
            sourceRoot.walkTopDown().forEach { f ->
                val rel = f.relativeTo(sourceRoot).path
                if (rel.isEmpty()) return@forEach
                val target = File(root, rel)
                val canon = target.canonicalFile
                if (!canon.path.startsWith(root.path + File.separator) && canon != root) return@forEach
                if (f.isDirectory) {
                    canon.mkdirs()
                } else {
                    canon.parentFile?.mkdirs()
                    f.inputStream().use { inp -> FileOutputStream(canon).use { out -> inp.copyTo(out) } }
                    wroteAny = true
                }
            }
            if (!wroteAny) throw IllegalArgumentException("BAD_ARCHIVE")
        } finally {
            tmp.delete()
            val unpackDir = File(context.cacheDir, "optiscaler_unpack")
            if (unpackDir.exists()) unpackDir.deleteRecursively()
        }
    }

    private fun unwrapSingleDir(dir: File): File {
        val kids = dir.listFiles()?.filter { it.name != "." && it.name != ".." } ?: return dir
        if (kids.size == 1 && kids[0].isDirectory) {
            val name = kids[0].name.lowercase(Locale.ROOT)
            if (name.contains("optiscaler") || name.contains("release") || name.matches(Regex("v?[0-9].*"))) {
                return kids[0]
            }
        }
        return dir
    }

    /**
     * Drops a single top-level wrapper folder (common in release zips) so files land in the game folder.
     */
    private fun normalizeZipEntryName(name: String): String? {
        var n = name.trimStart('/')
        if (n.isEmpty()) return null
        val parts = n.split('/').filter { it.isNotEmpty() }
        if (parts.isEmpty()) return null
        val cleaned = if (parts.size == 1) parts else {
            // if first part looks like a wrapper (contains version or "optiscaler"), drop it
            val first = parts[0].lowercase(Locale.ROOT)
            if (first.contains("optiscaler") || first.contains("release") || first.matches(Regex("v?[0-9].*"))) {
                parts.drop(1)
            } else parts
        }
        if (cleaned.isEmpty()) return null
        // avoid absolute/parent escapes
        if (cleaned.any { it == "." || it == ".." }) return null
        return cleaned.joinToString(File.separator)
    }

    @JvmStatic
    fun displayFolder(context: Context, folder: File): String {
        val path = folder.absolutePath
        val root = Environment.getExternalStorageDirectory().absolutePath
        return when {
            path.startsWith(root) -> "D:" + path.removePrefix(root).replace('/', '\\')
            else -> path
        }
    }
}
