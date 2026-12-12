package com.winlator.cmod.container;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.winlator.cmod.R;
import com.winlator.cmod.contents.ContentsManager;
import com.winlator.cmod.core.Callback;
import com.winlator.cmod.core.FileUtils;
import com.winlator.cmod.core.MSLink;
import com.winlator.cmod.core.OnExtractFileListener;
import com.winlator.cmod.core.TarCompressorUtils;
import com.winlator.cmod.core.WineInfo;
import com.winlator.cmod.core.WineThemeManager;
import com.winlator.cmod.xenvironment.ImageFs;


import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Executors;

public class ContainerManager {
    private final ArrayList<Container> containers = new ArrayList<>();
    private int maxContainerId = 0;
    private final File homeDir;
    private final Context context;

    private boolean isInitialized = false; // New flag to track initialization

    public ContainerManager(Context context) {
        this.context = context;
        File rootDir = ImageFs.find(context).getRootDir();
        homeDir = new File(rootDir, "home");
        loadContainers();
        isInitialized = true;
    }

    // Check if the ContainerManager is fully initialized
    public boolean isInitialized() {
        return isInitialized;
    }

    public ArrayList<Container> getContainers() {
        return containers;
    }

    // Load containers from the home directory
    private void loadContainers() {
        containers.clear();
        maxContainerId = 0;

        try {
            File[] files = homeDir.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isDirectory()) {
                        if (file.getName().startsWith(ImageFs.USER + "-")) {
                            Container container = new Container(
                                    Integer.parseInt(file.getName().replace(ImageFs.USER + "-", "")), this
                            );

                            container.setRootDir(new File(homeDir, ImageFs.USER + "-" + container.id));
                            File configFile = container.getConfigFile();
                            if (!configFile.isFile() || configFile.length() == 0) continue;
                            JSONObject data = new JSONObject(FileUtils.readString(configFile));
                            container.loadData(data);
                            containers.add(container);
                            maxContainerId = Math.max(maxContainerId, container.id);
                        }
                    }
                }
            }
        } catch (JSONException | NullPointerException e) {
            Log.e("ContainerManager", "Error loading containers", e);
        }
    }


    public Context getContext() {
        return context;
    }


    public void activateContainer(Container container) {
        container.setRootDir(new File(homeDir, ImageFs.USER+"-"+container.id));

        WineThemeManager.getUserWallpaperFile(context);

        File file = new File(homeDir, ImageFs.USER);
        if (file.exists() && !FileUtils.isSymlink(file) && file.isDirectory()) {
            Log.w("ContainerManager", "Repairing stale real xuser directory before activation");
            if (!FileUtils.delete(file)) {
                Log.e("ContainerManager", "Unable to remove stale xuser directory: " + file.getAbsolutePath());
            }
        }
        else if (file.exists() && !file.delete()) {
            Log.e("ContainerManager", "Unable to remove stale xuser alias: " + file.getAbsolutePath());
        }

        FileUtils.symlink("./"+ImageFs.USER+"-"+container.id, file.getPath());
        if (!FileUtils.isSymlink(file)) {
            Log.e("ContainerManager", "Unable to activate container: xuser alias was not created for container " + container.id);
        }
    }

    public void createContainerAsync(final JSONObject data, ContentsManager contentsManager, Callback<Container> callback) {
        final Handler handler = new Handler();
        Executors.newSingleThreadExecutor().execute(() -> {
            final Container container = createContainer(data, contentsManager);
            handler.post(() -> callback.call(container));
        });
    }

    public void duplicateContainerAsync(Container container, Runnable callback) {
        final Handler handler = new Handler();
        Executors.newSingleThreadExecutor().execute(() -> {
            duplicateContainer(container);
            handler.post(callback);
        });
    }

    public void removeContainerAsync(Container container, Runnable callback) {
        final Handler handler = new Handler();
        Executors.newSingleThreadExecutor().execute(() -> {
            removeContainer(container);
            handler.post(callback);
        });
    }

    private int findNextContainerId() {
        int id = Math.max(1, maxContainerId + 1);
        while (new File(homeDir, ImageFs.USER + "-" + id).exists()) id++;
        return id;
    }

    private synchronized Container createContainer(JSONObject data, ContentsManager contentsManager) {
        File containerDir = null;
        boolean saved = false;
        try {
            int id = findNextContainerId();
            data.put("id", id);
            // Container ids are reused: the components record of an old container must not carry over.
            com.winlator.cmod.components.ComponentInstallRecords.reset(context, id);

            File target = new File(homeDir, ImageFs.USER+"-"+id);
            if (!target.mkdirs()) {
                Log.e("ContainerManager", "Unable to create container directory: " + target);
                return null;
            }
            containerDir = target;

            Container container = new Container(id, this);
            container.setRootDir(containerDir);
            container.loadData(data);

            container.setWineVersion(data.getString("wineVersion"));

            if (!extractContainerPatternFile(container, container.getWineVersion(), contentsManager, containerDir, null)) {
                Log.e("ContainerManager", "Unable to prepare prefix for " + container.getWineVersion());
                return null;
            }

            container.saveData();
            if (new JSONObject(FileUtils.readString(container.getConfigFile())).getInt("id") != id) {
                Log.e("ContainerManager", "Unable to save container " + id);
                return null;
            }
            maxContainerId = Math.max(maxContainerId, id);
            containers.add(container);
            saved = true;
            return container;
        } catch (JSONException | RuntimeException e) {
            Log.e("ContainerManager", "Unable to create container for " + data.optString("wineVersion"), e);
        } finally {
            if (!saved && containerDir != null) FileUtils.delete(containerDir);
        }
        return null;
    }


    private void duplicateContainer(Container srcContainer) {
        int id = findNextContainerId();

        File dstDir = new File(homeDir, ImageFs.USER + "-" + id);
        if (!dstDir.mkdirs()) return;

        // Use the refactored copy method that doesn't require a Context for File operations
        if (!FileUtils.copy(srcContainer.getRootDir(), dstDir, file -> FileUtils.chmod(file, 0771))) {
            FileUtils.delete(dstDir);
            return;
        }

        Container dstContainer = new Container(id, this);
        dstContainer.setRootDir(dstDir);
        dstContainer.setName(srcContainer.getName() + " (" + context.getString(R.string._copy) + ")");
        dstContainer.setScreenSize(srcContainer.getScreenSize());
        dstContainer.setEnvVars(srcContainer.getEnvVars());
        dstContainer.setCPUList(srcContainer.getCPUList());
        dstContainer.setCPUListWoW64(srcContainer.getCPUListWoW64());
        dstContainer.setGraphicsDriver(srcContainer.getGraphicsDriver());
        dstContainer.setDXWrapper(srcContainer.getDXWrapper());
        dstContainer.setDXWrapperConfig(srcContainer.getDXWrapperConfig());
        dstContainer.setAudioDriver(srcContainer.getAudioDriver());
        dstContainer.setWinComponents(srcContainer.getWinComponents());
        dstContainer.setDrives(srcContainer.getDrives());
        dstContainer.setShowFPS(srcContainer.isShowFPS());
        dstContainer.setStartupSelection(srcContainer.getStartupSelection());
        dstContainer.setBox64Preset(srcContainer.getBox64Preset());
        dstContainer.setDesktopTheme(srcContainer.getDesktopTheme());
        dstContainer.setWindowsStyle(srcContainer.getWindowsStyle());
        dstContainer.setWineVersion(srcContainer.getWineVersion());
        dstContainer.saveData();
        com.winlator.cmod.components.ComponentInstallRecords.copy(context, srcContainer.id, id);

        maxContainerId = Math.max(maxContainerId, id);
        containers.add(dstContainer);
    }


    private void removeContainer(Container container) {
        // Its saves stay in Download/WinScaler/Saves.
        com.winlator.cmod.core.SaveBackup.backup(container, com.winlator.cmod.core.SaveBackup.Reason.REMOVE);
        if (FileUtils.delete(container.getRootDir())) {
            containers.remove(container);
            com.winlator.cmod.components.ComponentInstallRecords.reset(context, container.id);
        }
    }

    public ArrayList<Shortcut> loadShortcuts() {
        ArrayList<Shortcut> shortcuts = new ArrayList<>();
        ArrayList<Container> orderedContainers = new ArrayList<>(containers);
        orderedContainers.sort(Comparator.comparingInt(container -> container.id));
        for (Container container : orderedContainers) {
            loadContainerShortcuts(container, shortcuts);
        }

        shortcuts.sort(Comparator.comparing((Shortcut shortcut) -> shortcut.file.getAbsolutePath()));
        migrateShortcutRecordIds(shortcuts);
        for (Shortcut shortcut : shortcuts) shortcut.pinWineVersion();
        shortcuts.sort(Comparator.comparing((Shortcut shortcut) -> shortcut.name)
                .thenComparing(shortcut -> shortcut.file.getAbsolutePath()));
        return shortcuts;
    }

    private void loadContainerShortcuts(Container container, ArrayList<Shortcut> shortcuts) {
        File[] links = container.getDesktopDir().listFiles((dir, name) -> name.endsWith(".lnk"));
        if (links != null) for (File link : links) {
            File desktop = new File(link.getParentFile(), FileUtils.getBasename(link.getName()) + ".desktop");
            if (!desktop.isFile()) MSLink.createDesktopFile(link, context);
        }
        File[] files = container.getDesktopDir().listFiles((dir, name) -> name.endsWith(".desktop"));
        if (files != null) {
            java.util.Arrays.sort(files, Comparator.comparing(File::getAbsolutePath));
        }
        if (files != null) for (File file : files) {
            Shortcut shortcut = new Shortcut(container, file);
            shortcuts.add(shortcut);
        }
    }

    private void migrateShortcutRecordIds(ArrayList<Shortcut> shortcuts) {
        Set<String> usedIds = new HashSet<>();
        for (Shortcut shortcut : shortcuts) {
            String recordId = shortcut.getRecordId();
            if (isCanonicalUuid(recordId) && usedIds.add(recordId.toLowerCase(java.util.Locale.ROOT))) continue;

            String newId;
            do {
                newId = UUID.randomUUID().toString();
            } while (!usedIds.add(newId));
            if (!shortcut.setRecordId(newId)) {
                Log.e("ContainerManager", "Unable to persist recordId for " + shortcut.file.getAbsolutePath());
            }
        }
    }

    private boolean isCanonicalUuid(String value) {
        if (value == null) return false;
        try {
            return UUID.fromString(value).toString().equalsIgnoreCase(value);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    public int getNextContainerId() {
        return findNextContainerId();
    }

    public Container getContainerById(int id) {
        for (Container container : containers) if (container.id == id) return container;
        return null;
    }

    private void extractCommonDlls(WineInfo wineInfo, String srcName, String dstName, File containerDir, OnExtractFileListener onExtractFileListener) throws JSONException {
        extractCommonDlls(wineInfo, srcName, dstName, containerDir, onExtractFileListener, false);
    }

    private void extractCommonDlls(WineInfo wineInfo, String srcName, String dstName, File containerDir, OnExtractFileListener onExtractFileListener, boolean overwrite) throws JSONException {
        File srcDir = new File(wineInfo.path + "/lib/wine/" + srcName);

        File staleIcuDll = new File(containerDir, ".wine/drive_c/windows/" + dstName + "/icu.dll");
        if (staleIcuDll.exists() && !FileUtils.delete(staleIcuDll))
            throw new JSONException("Could not remove incompatible " + dstName + "/icu.dll");

        File[] srcfiles = srcDir.listFiles(file -> file.isFile());
        if (srcfiles == null) throw new JSONException("Missing Wine files");

        for (File file : srcfiles) {
            String dllName = file.getName();
            if (dllName.equals("iexplore.exe") && wineInfo.isArm64EC() && srcName.equals("aarch64-windows"))
                file = new File(wineInfo.path + "/lib/wine/" + "i386-windows/iexplore.exe");
            if (dllName.equals("tabtip.exe") || dllName.equals("icu.dll"))
                continue;
            File dstFile = new File(containerDir, ".wine/drive_c/windows/" + dstName + "/" + dllName);
            if (dstFile.exists() && !overwrite) continue;
            if (onExtractFileListener != null ) {
                dstFile = onExtractFileListener.onExtractFile(dstFile, 0);
                if (dstFile == null) continue;
            }
            FileUtils.copy(file, dstFile);
        }
    }

    public boolean extractContainerPatternFile(Container container, String wineVersion, ContentsManager contentsManager, File containerDir, OnExtractFileListener onExtractFileListener) {
        WineInfo wineInfo = WineInfo.fromIdentifier(context, contentsManager, wineVersion);
        if (wineInfo.path == null || wineInfo.path.isEmpty()) return false;
        String containerPattern = wineVersion + "_container_pattern.tzst";
        boolean result = TarCompressorUtils.extract(TarCompressorUtils.Type.ZSTD, context, containerPattern, containerDir, onExtractFileListener);

        if (!result) {
            File containerPatternFile = new File(wineInfo.path + "/prefixPack.txz");
            result = TarCompressorUtils.extract(TarCompressorUtils.Type.XZ, containerPatternFile, containerDir);
        }

        if (result) {
            try {
                if (wineInfo.isArm64EC())
                    extractCommonDlls(wineInfo, "aarch64-windows", "system32", containerDir, onExtractFileListener); // arm64ec only
                else
                    extractCommonDlls(wineInfo, "x86_64-windows", "system32", containerDir, onExtractFileListener);

                extractCommonDlls(wineInfo, "i386-windows", "syswow64", containerDir, onExtractFileListener);
            }
            catch (JSONException e) {
                Log.e("ContainerManager", "Unable to prepare Wine files for " + wineVersion, e);
                return false;
            }
        }
   
        return result;
    }

    /**
     * WinScaler: switch an existing container to another Wine / Proton build.
     * Games, saves, settings and the registry stay; Wine's own DLLs in system32 / syswow64
     * are replaced with the new build's (like Bannerlator's "Update layer"). The registry
     * files are copied to *.reg.before-switch first, so the old state can be restored.
     */
    public boolean switchWineVersion(Container container, String newWineVersion, ContentsManager contentsManager) {
        WineInfo wineInfo = WineInfo.fromIdentifier(context, contentsManager, newWineVersion);
        if (wineInfo.path == null || wineInfo.path.isEmpty()) return false;
        // Legacy shortcuts keep the previous default even if the library has not been opened yet.
        loadContainerShortcuts(container, new ArrayList<>());
        // The saves first, outside the container (Download/WinScaler/Saves).
        com.winlator.cmod.core.SaveBackup.backup(container, com.winlator.cmod.core.SaveBackup.Reason.PROTON);
        File containerDir = container.getRootDir();
        File wineDir = new File(containerDir, ".wine");
        for (String reg : new String[]{"system.reg", "user.reg", "userdef.reg"}) {
            File src = new File(wineDir, reg);
            if (src.isFile()) FileUtils.copy(src, new File(wineDir, reg + ".before-switch"));
        }
        try {
            extractCommonDlls(wineInfo, wineInfo.isArm64EC() ? "aarch64-windows" : "x86_64-windows", "system32", containerDir, null, true);
            extractCommonDlls(wineInfo, "i386-windows", "syswow64", containerDir, null, true);
        } catch (JSONException e) {
            Log.e("ContainerManager", "Switching Wine failed: " + e.getMessage());
            return false;
        }
        // Wine's own upgrade path: without the stamp, the next start runs the prefix update
        // (wineboot --update) for the new version: registry defaults, fonts, system files.
        File stamp = new File(wineDir, ".update-timestamp");
        if (stamp.exists() && !stamp.delete()) Log.w("ContainerManager", "Could not remove .update-timestamp");
        container.setWineVersion(newWineVersion);
        container.putExtra("prefixWineVersion", newWineVersion);
        container.saveData();
        return true;
    }

    public boolean prepareWineRuntime(Container container, String identifier, WineInfo wine, ContentsManager contents) {
        String previousId = container.getExtra("prefixWineVersion", container.getWineVersion());
        if (identifier.equals(previousId)) return true;
        WineInfo previous = WineInfo.installedRuntime(context, contents, previousId);
        File prefix = new File(container.getRootDir(), ".wine");
        try {
            updateWineDlls(prefix, wine, previous, "system32", wine.isArm64EC() ? "aarch64-windows" : "x86_64-windows",
                    previous != null && previous.isArm64EC() ? "aarch64-windows" : "x86_64-windows");
            updateWineDlls(prefix, wine, previous, "syswow64", "i386-windows", "i386-windows");
            java.nio.file.Files.deleteIfExists(new File(prefix, ".update-timestamp").toPath());
        } catch (java.io.IOException e) {
            Log.e("ContainerManager", "Could not prepare Wine prefix for " + identifier, e);
            return false;
        }
        container.putExtra("prefixWineVersion", identifier);
        container.saveData();
        return true;
    }

    private void updateWineDlls(File prefix, WineInfo wine, WineInfo previous, String dest, String arch, String oldArch)
            throws java.io.IOException {
        File[] files = new File(wine.path, "lib/wine/" + arch).listFiles(File::isFile);
        if (files == null) throw new java.io.IOException("Missing Wine files for " + arch);
        File previousDir = previous != null ? new File(previous.path, "lib/wine/" + oldArch) : null;
        File dir = new File(prefix, "drive_c/windows/" + dest);
        java.nio.file.Files.createDirectories(dir.toPath());
        for (File file : files) {
            String name = file.getName();
            if (name.equals("tabtip.exe") || name.equals("icu.dll")) continue;
            File target = new File(dir, name);
            // Keep user-installed DLLs and graphics wrappers in the shared prefix.
            if (target.exists() && (previousDir == null || !sameWineFile(target, new File(previousDir, name)))) continue;
            File source = wine.isArm64EC() && arch.equals("aarch64-windows") && name.equals("iexplore.exe")
                    ? new File(wine.path, "lib/wine/i386-windows/iexplore.exe") : file;
            if (!source.isFile()) continue;
            java.nio.file.Path tmp = java.nio.file.Files.createTempFile(dir.toPath(), ".wine-runtime-", ".tmp");
            try {
                java.nio.file.Files.copy(source.toPath(), tmp, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                java.nio.file.Files.move(tmp, target.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            } finally {
                java.nio.file.Files.deleteIfExists(tmp);
            }
        }
    }

    private boolean sameWineFile(File file, File builtin) throws java.io.IOException {
        if (!builtin.isFile() || !file.isFile() || file.length() != builtin.length()) return false;
        try (java.io.DataInputStream a = new java.io.DataInputStream(new java.io.FileInputStream(file));
             java.io.DataInputStream b = new java.io.DataInputStream(new java.io.FileInputStream(builtin))) {
            byte[] left = new byte[16384], right = new byte[left.length];
            for (long remaining = file.length(); remaining > 0; ) {
                int count = (int)Math.min(remaining, left.length);
                a.readFully(left, 0, count);
                b.readFully(right, 0, count);
                for (int i = 0; i < count; i++) if (left[i] != right[i]) return false;
                remaining -= count;
            }
        }
        return true;
    }

    public Container getContainerForShortcut(Shortcut shortcut) {
        // Search for the container by its ID
        for (Container container : containers) {
            if (container.id == shortcut.getContainerId()) {
                return container;
            }
        }
        return null;  // Return null if no matching container is found
    }

    // Utility method to run on UI thread
    private void runOnUiThread(Runnable action) {
        new Handler(Looper.getMainLooper()).post(action);
    }



}
