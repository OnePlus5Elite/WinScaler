package com.winlator.cmod

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.util.Log
import com.winlator.cmod.container.Shortcut
import com.winlator.cmod.core.EnvVars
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
    private const val KEY_ENABLED = "optiscalerEnabled"
    private const val MANIFEST = ".optiscaler_loader"
    private const val BACKUP_SUFFIX = "_Orig"
    private const val SESSION = ".optiscaler_session"
    private const val STAGING = "optiscaler/staging"
    private const val SUPPORTED_ASSET = "optiscaler_supported.txt"

    private val MARKERS = listOf("OptiScaler.ini", "OptiScaler.log")
    private val LOADER_CANDIDATES = listOf(
        "dxgi.dll", "winmm.dll", "version.dll", "dbghelp.dll",
        "d3d12.dll", "wininet.dll", "winhttp.dll"
    )
    private val KNOWN_FILES = listOf(
        "OptiScaler.ini", "OptiScaler.log", "OptiScaler.dll", "OptiScaler.asi",
        "fakenvapi.dll", "fakenvapi.ini", "fakenvapi.log",
        "nvngx.dll", "libxess.dll", "libxess_dx11.dll", "libxess_fg.dll", "libxell.dll",
        "amd_fidelityfx_dx12.dll", "amd_fidelityfx_vk.dll",
        "amd_fidelityfx_framegeneration_dx12.dll", "amd_fidelityfx_framegeneration_vk.dll",
        "amd_fidelityfx_upscaler_dx12.dll", "amd_fidelityfx_upscaler_vk.dll",
        "nvapi64.dll", "dlssg_to_fsr3_amd_is_better.dll",
        "dlssg_to_fsr3.ini", "xess.dll", "XeSS.dll"
    ) + LOADER_CANDIDATES
    private val KNOWN_DIRS = listOf("D3D12_Optiscaler", "DlssOverrides", "Licenses", "plugins")
    private val EXE_SUFFIXES = listOf(
        "win64shipping", "win32shipping", "shipping", "launcher", "client", "game", "win64", "win32", "x64", "x86", "dx12", "dx11"
    )

    @Volatile
    private var supportedCache: Set<String>? = null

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
        if (File(folder, MANIFEST).isFile) return true
        val hasNvngx = File(folder, "nvngx.dll").isFile
        val hasDxgi = File(folder, "dxgi.dll").isFile
        val hasOptiDll = File(folder, "OptiScaler.dll").isFile || File(folder, "OptiScaler.asi").isFile
        return hasOptiDll || (hasNvngx && hasDxgi && File(folder, "libxess.dll").isFile)
    }

    @JvmStatic
    fun installedFiles(folder: File): List<File> {
        val out = ArrayList<File>()
        val loader = readLoader(folder)
        for (name in KNOWN_FILES) {
            if (loader != null && name in LOADER_CANDIDATES && name != loader) continue
            val f = File(folder, name)
            if (f.exists()) out.add(f)
        }
        for (name in KNOWN_DIRS) {
            val d = File(folder, name)
            if (d.exists()) out.add(d)
        }
        folder.listFiles()?.forEach { f ->
            val n = f.name.lowercase(Locale.ROOT)
            if (n.startsWith("optiscaler") && f.isFile && !out.contains(f)) out.add(f)
        }
        val manifest = File(folder, MANIFEST)
        if (manifest.isFile) out.add(manifest)
        return out
    }

    @JvmStatic
    fun remove(folder: File): Boolean {
        val backup = backupFolder(folder)
        if (backup.isDirectory) return restore(folder)
        return removeInstalledOnly(folder)
    }

    private fun removeInstalledOnly(folder: File): Boolean {
        var ok = true
        for (f in installedFiles(folder)) {
            if (f.name == MANIFEST) continue
            ok = deleteRecursivelyCompat(f) && ok
        }
        if (ok) ok = deleteRecursivelyCompat(File(folder, MANIFEST))
        return ok
    }

    private fun deleteRecursivelyCompat(file: File): Boolean {
        if (file.isDirectory) {
            file.listFiles()?.forEach { deleteRecursivelyCompat(it) }
        }
        return !file.exists() || file.delete()
    }

    @JvmStatic
    fun isEnabled(shortcut: Shortcut?): Boolean = shortcut?.getExtra(KEY_ENABLED) == "1"

    @JvmStatic
    fun setEnabled(shortcut: Shortcut, enabled: Boolean) {
        shortcut.putExtra(KEY_ENABLED, if (enabled) "1" else null)
        shortcut.saveData()
    }

    @JvmStatic
    fun backupFolder(folder: File): File = File(folder.parentFile, folder.name + BACKUP_SUFFIX)

    @JvmStatic
    fun savePackage(context: Context, uri: Uri, name: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_PACKAGE_URI, uri.toString())
            .putString(KEY_PACKAGE_NAME, name)
            .apply()
        runCatching { stagingDir(context).deleteRecursively() }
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
    fun hasSource(context: Context): Boolean =
        OptiScalerVersions.hasActive(context) || getPackageUri(context) != null

    @JvmStatic
    fun installAuto(context: Context, gameFolder: File): File {
        val stage = OptiScalerVersions.activeStage(context)
        if (stage != null) {
            if (backupFolder(gameFolder).isDirectory) restore(gameFolder)
            installFromStage(gameFolder, stage)
            return gameFolder
        }
        val uri = getPackageUri(context) ?: throw IllegalStateException("NO_PACKAGE")
        val name = (getPackageName(context) ?: uri.lastPathSegment ?: "").lowercase(Locale.ROOT)
        if (backupFolder(gameFolder).isDirectory) restore(gameFolder)
        val loadersBefore = LOADER_CANDIDATES.associateWith { File(gameFolder, it).isFile }
        when {
            name.endsWith(".zip") -> installZip(context, uri, gameFolder)
            name.endsWith(".7z") -> install7z(context, uri, gameFolder)
            else -> throw IllegalArgumentException("BAD_ARCHIVE")
        }
        configureLoader(gameFolder, loadersBefore)
        return gameFolder
    }

    private fun configureLoader(folder: File, loadersBefore: Map<String, Boolean>) {
        val source = File(folder, "OptiScaler.dll")
        val previousLoader = readLoader(folder)

        if (!source.isFile) {
            val ready = LOADER_CANDIDATES.firstOrNull {
                File(folder, it).isFile && loadersBefore[it] != true
            } ?: previousLoader?.takeIf { File(folder, it).isFile }
            if (ready != null) {
                writeLoader(folder, ready)
                return
            }
            throw IllegalStateException("MISSING_DLL")
        }

        val target = LOADER_CANDIDATES.firstOrNull { name ->
            val occupiedBefore = loadersBefore[name] == true
            !occupiedBefore || name == previousLoader
        } ?: throw IllegalStateException("NO_FREE_DLL")

        val dest = File(folder, target)
        if (dest.exists() && !dest.delete()) throw IllegalStateException("RENAME_FAILED")
        if (!source.renameTo(dest)) {
            source.inputStream().use { input ->
                FileOutputStream(dest).use { output -> input.copyTo(output) }
            }
            source.delete()
        }
        if (!dest.isFile) throw IllegalStateException("RENAME_FAILED")
        writeLoader(folder, target)
        Log.i(TAG, "OptiScaler configured as $target in ${folder.absolutePath}")
    }

    @JvmStatic
    fun getInstalledLoader(folder: File): String? = readLoader(folder)

    private fun readLoader(folder: File): String? {
        val file = File(folder, MANIFEST)
        if (!file.isFile) return null
        return runCatching { file.readText(Charsets.UTF_8).trim() }.getOrNull()
            ?.takeIf { it in LOADER_CANDIDATES }
    }

    private fun writeLoader(folder: File, loader: String) {
        File(folder, MANIFEST).writeText(loader + "\n", Charsets.UTF_8)
    }

    @JvmStatic
    fun prepareForLaunch(context: Context, shortcut: Shortcut?): String? {
        if (!isEnabled(shortcut)) return null
        val target = resolveTarget(shortcut ?: return null) ?: return null
        val folder = target.folder
        val backup = backupFolder(folder)
        if (backup.isDirectory) restore(folder)
        if (isInstalled(folder)) {
            return readLoader(folder) ?: LOADER_CANDIDATES.firstOrNull { File(folder, it).isFile }
        }
        val stage = ensureStaging(context)
        return installFromStage(folder, stage)
    }

    @JvmStatic
    fun restoreForShortcut(shortcut: Shortcut?): Boolean {
        val target = resolveTarget(shortcut ?: return false) ?: return false
        return if (backupFolder(target.folder).isDirectory) restore(target.folder) else false
    }

    @JvmStatic
    fun recoverAll(shortcuts: List<Shortcut>): Int {
        var restored = 0
        for (shortcut in shortcuts) {
            val target = resolveTarget(shortcut) ?: continue
            if (!backupFolder(target.folder).isDirectory) continue
            if (restore(target.folder)) restored++
        }
        return restored
    }

    @JvmStatic
    fun applyEnv(envVars: EnvVars, shortcut: Shortcut?) {
        if (!isEnabled(shortcut)) return
        val target = resolveTarget(shortcut ?: return) ?: return
        val loader = readLoader(target.folder) ?: return
        val name = loader.removeSuffix(".dll")
        val kept = envVars.get("WINEDLLOVERRIDES").split(';')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .filterNot { entry ->
                entry.substringBefore('=').split(',')
                    .map { it.trim().removeSuffix(".dll") }
                    .any { it.equals(name, true) }
            }
        envVars.put("WINEDLLOVERRIDES", (kept + "$name=n,b").joinToString(";"))
    }

    @JvmStatic
    fun isOfficiallySupported(context: Context, shortcut: Shortcut?): Boolean {
        if (shortcut == null) return false
        val names = supportedNames(context)
        if (names.isEmpty()) return false
        val exe = GameFiles.executable(shortcut)?.name ?: shortcut.path.substringAfterLast('\\').substringAfterLast('/')
        return matchesSupported(names, normalize(exe.substringBeforeLast('.'))) ||
            matchesSupported(names, normalize(shortcut.name))
    }

    private fun supportedNames(context: Context): Set<String> {
        supportedCache?.let { return it }
        synchronized(this) {
            supportedCache?.let { return it }
            val loaded = runCatching {
                context.assets.open(SUPPORTED_ASSET).bufferedReader(Charsets.UTF_8).useLines { lines ->
                    lines.map { it.trim() }.filter { it.isNotEmpty() }.toSet()
                }
            }.getOrDefault(emptySet())
            supportedCache = loaded
            return loaded
        }
    }

    private fun normalize(value: String): String =
        value.lowercase(Locale.ROOT).filter { it in 'a'..'z' || it in '0'..'9' }

    private fun matchesSupported(names: Set<String>, value: String): Boolean {
        if (value.isEmpty()) return false
        if (names.contains(value)) return true
        var stripped = value
        for (suffix in EXE_SUFFIXES) {
            if (stripped.endsWith(suffix) && stripped.length > suffix.length + 3) {
                stripped = stripped.removeSuffix(suffix)
                if (names.contains(stripped)) return true
            }
        }
        return names.any { name ->
            name.length >= 6 && value.length >= 6 &&
                (value.startsWith(name) || name.startsWith(value)) &&
                kotlin.math.abs(value.length - name.length) <= 12
        }
    }

    private fun stagingDir(context: Context): File = File(context.filesDir, STAGING)

    private fun ensureStaging(context: Context): File {
        OptiScalerVersions.activeStage(context)?.let { return it }
        val dir = stagingDir(context)
        if (isStageReady(dir)) return dir
        val uri = getPackageUri(context) ?: throw IllegalStateException("NO_PACKAGE")
        val name = (getPackageName(context) ?: uri.lastPathSegment ?: "").lowercase(Locale.ROOT)
        if (dir.exists()) dir.deleteRecursively()
        dir.mkdirs()
        when {
            name.endsWith(".zip") -> installZip(context, uri, dir)
            name.endsWith(".7z") -> install7z(context, uri, dir)
            else -> throw IllegalArgumentException("BAD_ARCHIVE")
        }
        if (!isStageReady(dir)) throw IllegalArgumentException("BAD_ARCHIVE")
        return dir
    }

    private fun isStageReady(dir: File): Boolean =
        dir.isDirectory && (File(dir, "OptiScaler.dll").isFile || LOADER_CANDIDATES.any { File(dir, it).isFile })

    private fun installFromStage(folder: File, stage: File): String {
        val source = File(stage, "OptiScaler.dll")
        val ready = LOADER_CANDIDATES.firstOrNull { File(stage, it).isFile }
        val loader = when {
            source.isFile -> LOADER_CANDIDATES.firstOrNull { !File(folder, it).exists() }
                ?: throw IllegalStateException("NO_FREE_DLL")
            ready != null && !File(folder, ready).exists() -> ready
            else -> throw IllegalStateException(if (ready != null) "NO_FREE_DLL" else "MISSING_DLL")
        }

        val entries = stageEntries(stage, source, ready, loader)
        val backup = backupFolder(folder)
        val installed = ArrayList<String>()

        for ((_, rel) in entries) {
            val target = File(folder, rel)
            if (target.exists()) copyToBackup(target, File(backup, rel))
            if (rel !in installed) installed.add(rel)
        }
        writeSession(backup, loader, installed)

        try {
            for ((file, rel) in entries) {
                if (!copyFile(file, File(folder, rel))) throw IllegalStateException("RENAME_FAILED")
            }
        } catch (e: Throwable) {
            restore(folder)
            throw e
        }
        writeLoader(folder, loader)
        Log.i(TAG, "OptiScaler injected as $loader in ${folder.absolutePath}")
        return loader
    }

    private fun stageEntries(stage: File, source: File, ready: String?, loader: String): List<Pair<File, String>> {
        val out = ArrayList<Pair<File, String>>()
        stage.walkTopDown().forEach { file ->
            if (!file.isFile) return@forEach
            val rel = file.relativeTo(stage).path
            if (file == source) {
                out.add(file to loader)
            } else if (rel in LOADER_CANDIDATES) {
                if (!source.isFile && rel == ready) out.add(file to loader)
            } else {
                out.add(file to rel)
            }
        }
        return out
    }

    private fun copyToBackup(source: File, dest: File) {
        if (source.isDirectory) {
            dest.mkdirs()
            source.listFiles()?.forEach { copyToBackup(it, File(dest, it.name)) }
            return
        }
        dest.parentFile?.mkdirs()
        source.inputStream().use { input -> dest.outputStream().use { output -> input.copyTo(output) } }
    }

    private fun copyFile(source: File, dest: File): Boolean = runCatching {
        dest.parentFile?.mkdirs()
        if (dest.isDirectory) deleteRecursivelyCompat(dest)
        if (dest.exists()) dest.delete()
        source.inputStream().use { input -> dest.outputStream().use { output -> input.copyTo(output) } }
        dest.isFile
    }.getOrDefault(false)

    private fun writeSession(backup: File, loader: String, files: List<String>) {
        backup.mkdirs()
        File(backup, SESSION).writeText(buildString {
            append("loader=").append(loader).append('\n')
            for (rel in files) append("file=").append(rel).append('\n')
        }, Charsets.UTF_8)
    }

    private fun readSession(backup: File): Pair<String?, List<String>> {
        val file = File(backup, SESSION)
        if (!file.isFile) return null to emptyList()
        var loader: String? = null
        val files = ArrayList<String>()
        runCatching {
            file.readLines(Charsets.UTF_8).forEach { line ->
                when {
                    line.startsWith("loader=") -> loader = line.removePrefix("loader=").trim().takeIf { it in LOADER_CANDIDATES }
                    line.startsWith("file=") -> line.removePrefix("file=").trim().takeIf { it.isNotEmpty() }?.let { files.add(it) }
                }
            }
        }
        return loader to files
    }

    @JvmStatic
    fun restore(folder: File): Boolean {
        val backup = backupFolder(folder)
        if (!backup.isDirectory) return removeInstalledOnly(folder)
        val (_, files) = readSession(backup)
        var ok = true
        for (rel in files) {
            val target = File(folder, rel)
            if (target.exists()) ok = deleteRecursivelyCompat(target) && ok
        }
        val sessionFile = File(backup, SESSION)
        backup.walkTopDown().forEach { file ->
            if (file == backup || file == sessionFile) return@forEach
            val rel = file.relativeTo(backup).path
            if (rel.isEmpty()) return@forEach
            val target = File(folder, rel)
            if (file.isDirectory) {
                target.mkdirs()
            } else {
                if (target.isDirectory) deleteRecursivelyCompat(target)
                ok = copyFile(file, target) && ok
            }
        }
        if (ok) {
            deleteRecursivelyCompat(File(folder, MANIFEST))
            for (name in KNOWN_DIRS) {
                val dir = File(folder, name)
                if (dir.isDirectory && dir.list()?.isEmpty() == true) dir.delete()
            }
            ok = backup.deleteRecursively() && ok
        }
        return ok
    }

    private fun installZip(context: Context, uri: Uri, targetDir: File) {
        val resolver = context.contentResolver
        val input = resolver.openInputStream(uri) ?: throw IllegalArgumentException("BAD_ARCHIVE")
        ZipInputStream(BufferedInputStream(input)).use { zip ->
            var entry = zip.nextEntry
            var wroteAny = false
            val root = targetDir.canonicalFile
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

    private fun install7z(context: Context, uri: Uri, targetDir: File) {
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

            val sourceRoot = unwrapSingleDir(unpackDir)
            val root = targetDir.canonicalFile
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
            if (name.startsWith("optiscaler") || name.contains("release") || name.matches(Regex("v?[0-9].*"))) {
                return kids[0]
            }
        }
        return dir
    }

    private fun normalizeZipEntryName(name: String): String? {
        var n = name.trimStart('/')
        if (n.isEmpty()) return null
        val parts = n.split('/').filter { it.isNotEmpty() }
        if (parts.isEmpty()) return null
        val cleaned = if (parts.size == 1) parts else {
            val first = parts[0].lowercase(Locale.ROOT)
            if (first == "optiscaler" || first.startsWith("optiscaler-") ||
                first.contains("release") || first.matches(Regex("v?[0-9].*"))
            ) {
                parts.drop(1)
            } else parts
        }
        if (cleaned.isEmpty()) return null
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
