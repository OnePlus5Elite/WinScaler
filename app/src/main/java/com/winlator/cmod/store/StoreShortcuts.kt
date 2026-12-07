package com.winlator.cmod.store

import android.content.Context
import android.os.Environment
import com.winlator.cmod.container.Container
import com.winlator.cmod.container.ContainerManager
import com.winlator.cmod.container.Shortcut
import com.winlator.cmod.core.ExeIconExtractor
import com.winlator.cmod.xenvironment.ImageFs
import java.io.File
import java.nio.file.Files

/** Library shortcuts and files of games installed from the stores (Steam, Epic). */
object StoreShortcuts {
    fun name(title: String) = title.replace(Regex("[\\\\/:*?\"<>|]+"), " ")
        .replace(Regex("\\s+"), " ").trim().take(76)
        .trimEnd { it == '.' || it.isWhitespace() || Character.isHighSurrogate(it) }.ifEmpty { "Game" }

    internal fun hasGeneratedName(base: String, title: String): Boolean {
        val safe = name(title)
        if (base == title || base == safe) return true
        return base.startsWith("$safe (") && base.endsWith(')') &&
            base.substring(safe.length + 2, base.length - 1).toIntOrNull() != null
    }

    @JvmStatic
    fun desktopFor(container: Container, title: String, exe: File): File {
        val dir = container.desktopDir.apply { mkdirs() }
        val base = name(title)
        return generateSequence(1) { it + 1 }.map { n ->
            File(dir, if (n == 1) "$base.desktop" else "$base ($n).desktop")
        }.first { file ->
            if (file.isFile) runCatching {
                file.useLines { lines -> lines.any { it.startsWith("Exec=") && it.endsWith("\"${exe.absolutePath}\"") } }
            }.getOrDefault(false)
            else !file.exists() && !File(dir, file.nameWithoutExtension + ".lnk").exists()
        }
    }

    fun containers(context: Context): List<Container> = ContainerManager(context).containers

    /** Shortcuts (any container) that start a game from [dir]. */
    fun of(context: Context, dir: String): List<File> =
        containers(context).flatMap { c ->
            c.desktopDir.listFiles { f -> f.name.endsWith(".desktop") }.orEmpty().filter { f ->
                runCatching { f.readText().contains(dir) }.getOrDefault(false)
            }
        }

    private fun wineHome(context: Context, container: Container): String {
        val imagefs = File(context.filesDir, "imagefs").absolutePath.trimEnd('/')
        val root = container.rootDir.absolutePath.trimEnd('/')
        return if (root.startsWith(imagefs)) root.substring(imagefs.length) else "/home/" + ImageFs.USER
    }

    /** Adds [exe] to [container]'s library as [title]; [extras] go to the shortcut's Extra Data. */
    fun add(context: Context, container: Container, title: String, root: File, exe: File, args: String, extras: Map<String, String>): File {
        val desktop = desktopFor(container, title, exe)
        if (desktop.isFile) {
            val existing = Shortcut(container, desktop)
            if (extras.keys.all { existing.getExtra(it).isEmpty() }) {
                existing.putExtra("gameDir", root.absolutePath)
                extras.forEach(existing::putExtra)
                if (args.isNotBlank() && existing.getExtra("execArgs").isBlank()) existing.putExtra("execArgs", args)
                existing.saveData()
            }
            return exe
        }
        val name = desktop.nameWithoutExtension
        val prefix = wineHome(context, container) + "/.wine"
        desktop.writeText(buildString {
            append("[Desktop Entry]\n")
            append("Name=").append(title.replace(Regex("[\\r\\n]+"), " ")).append('\n')
            append("Exec=env WINEPREFIX=\"").append(prefix).append("\" wine \"").append(exe.absolutePath).append("\"\n")
            append("Type=Application\n")
            append("Icon=").append(name).append('\n')
            append("container_id:").append(container.id).append('\n')
            append("\n[Extra Data]\n")
            append(Shortcut.WINE_VERSION).append('=').append(container.wineVersion).append('\n')
            append("gameDir=").append(root.absolutePath).append('\n')
            extras.forEach { (k, v) -> append(k).append('=').append(v).append('\n') }
            if (args.isNotBlank()) append("execArgs=").append(args).append('\n')
        })
        runCatching { ExeIconExtractor.extractIcon(exe, File(container.getIconsDir(64).apply { mkdirs() }, "$name.png")) }
        return exe
    }

    /** The game's store picture as its library cover (WinScaler/covers/<name>.png). */
    fun saveCover(title: String, bytes: ByteArray) {
        runCatching {
            val dir = File(Environment.getExternalStorageDirectory(), "WinScaler/covers").apply { mkdirs() }
            File(dir, name(title) + ".png").writeBytes(bytes)
        }
    }

    /** Deletes a folder tree without ever following a link out of it. */
    fun deleteTree(f: File) {
        if (Files.isSymbolicLink(f.toPath())) { f.delete(); return }
        if (f.isDirectory) f.listFiles()?.forEach { deleteTree(it) }
        f.delete()
    }
}
