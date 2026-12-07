package com.winlator.cmod.components

import com.winlator.cmod.components.offline.RegValue
import com.winlator.cmod.components.offline.WineRegistryFile
import com.winlator.cmod.container.Container
import com.winlator.cmod.xenvironment.components.GuestProgramLauncherComponent
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** Registers an offline install for Wine's Programs list, using its own entry when possible. */
internal object ComponentPrograms {
    private const val UNINSTALL = "Software\\Microsoft\\Windows\\CurrentVersion\\Uninstall\\"
    private const val UNINSTALL_32 = "Software\\Wow6432Node\\Microsoft\\Windows\\CurrentVersion\\Uninstall\\"

    private fun isProgramKey(key: String) = key.startsWith(UNINSTALL, true) || key.startsWith(UNINSTALL_32, true)

    private fun List<RegValue>.value(name: String) = lastOrNull { it.name.equals(name, true) }?.data?.toString().orEmpty()

    private fun List<RegValue>.visibleProgram() = value("DisplayName").isNotBlank() && value("SystemComponent") != "1" &&
        (value("UninstallString").isNotBlank() || value("WindowsInstaller") == "1")

    fun stage(component: Component, drive: File, registry: MutableList<RegValue>, beforeWrite: (File) -> Unit = {}) {
        val named = registry.filter { isProgramKey(it.key) }.groupBy { it.hive to it.key }
            .filterValues { it.value("DisplayName").isNotBlank() }
        if (named.values.any { it.visibleProgram() }) return

        val id = component.name.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val note = File(drive, "WinScaler/Components/$id.txt")
        beforeWrite(note)
        note.parentFile?.mkdirs()
        val temp = File.createTempFile("component-", ".txt", note.parentFile)
        try {
            temp.writeText("\uFEFF${component.description.ifBlank { component.name }}\r\n\r\n" +
                "Installed offline by WinScaler. To remove it, open Windows Components in this container's settings.\r\n" +
                "Компонент установлен через WinScaler. Для удаления откройте «Компоненты Windows» в настройках контейнера.\r\n",
                Charsets.UTF_16LE)
            Files.move(temp.toPath(), note.toPath(), StandardCopyOption.REPLACE_EXISTING)
        } finally {
            temp.delete()
        }
        val existing = named.entries.firstOrNull { it.value.value("SystemComponent") != "1" }?.key
        val (hive, key) = existing ?: ("HKLM" to "${UNINSTALL}WinScaler.$id")
        if (existing == null) {
            registry += RegValue(hive, key, "DisplayName", "sz", component.description.ifBlank { component.name })
            if (component.provider.isNotBlank()) registry += RegValue(hive, key, "Publisher", "sz", component.provider)
        }
        // Wine lists only entries with a command. Offline files are reverted by ComponentUndo.
        registry += RegValue(hive, key, "UninstallString", "sz", "notepad.exe C:\\WinScaler\\Components\\$id.txt")
        registry += RegValue(hive, key, "NoRemove", "dword", 1L)
        registry += RegValue(hive, key, "NoModify", "dword", 1L)
    }

    /** Backfill registrations only for installs that still have their journaled payload. */
    fun registerRecorded(container: Container, installed: Set<String>, catalog: List<Component>) {
        if (GuestProgramLauncherComponent.getPid() > 0) return
        val wine = File(container.rootDir, ".wine")
        val system = File(wine, "system.reg")
        val user = File(wine, "user.reg")
        if (!system.isFile || !user.isFile) return
        val byName = catalog.associateBy { it.name }
        for (name in installed) {
            val component = byName[name] ?: continue
            if (ComponentExecInstaller.supports(component) && !ComponentInstaller.isInstallable(component)) continue
            val keys = ComponentUndo.installedProgramKeys(container.rootDir, name) ?: continue
            val hives = mapOf("HKLM" to WineRegistryFile(system), "HKCU" to WineRegistryFile(user))
            val values = ArrayList<RegValue>()
            for ((hive, key) in keys) {
                if (!isProgramKey(key)) continue
                val reg = hives[hive] ?: continue
                for (field in listOf("DisplayName", "UninstallString", "SystemComponent", "WindowsInstaller")) {
                    val line = reg.get(key, field) ?: continue
                    val data = WineRegistryFile.stringOf(line) ?: line.substringAfter("dword:", "").toIntOrNull(16)?.toString() ?: continue
                    values += RegValue(hive, key, field, "sz", data)
                }
            }
            if (values.groupBy { it.hive to it.key }.values.any { it.visibleProgram() }) continue
            val journal = ComponentUndo.open(container.rootDir, name)
            try {
                val count = values.size
                stage(component, File(wine, "drive_c"), values) { journal.beforeWrite(it) }
                values.drop(count).forEach { hives.getValue(it.hive).apply(it) }
                hives.values.forEach { it.save() }
            } finally {
                journal.close()
            }
        }
    }
}
