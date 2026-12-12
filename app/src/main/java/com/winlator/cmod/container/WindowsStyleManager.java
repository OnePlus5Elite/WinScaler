package com.winlator.cmod.container;

import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import android.util.Log;

import com.winlator.cmod.core.ImageUtils;
import com.winlator.cmod.core.MSBitmap;
import com.winlator.cmod.core.WineRegistryEditor;

import java.io.File;
import java.util.Locale;

public final class WindowsStyleManager {
    private static final String TAG = "WindowsStyleManager";
    private static final String PERSONALIZE_KEY = "Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize";
    private static final String COLORS_KEY = "Control Panel\\Colors";
    private static final String DESKTOP_KEY = "Control Panel\\Desktop";
    private static final String FONT_SUBSTITUTES_KEY = "Software\\Microsoft\\Windows NT\\CurrentVersion\\FontSubstitutes";
    private static final String DWM_KEY = "Software\\Microsoft\\Windows\\Dwm";
    private static final String WALLPAPER_FILE_NAME = "windows-wallpaper.bmp";
    private static final String WALLPAPER_REGISTRY_PATH = "C:\\WinScaler\\" + WALLPAPER_FILE_NAME;

    private WindowsStyleManager() {}

    public static boolean apply(Context context, Container container, String style, Uri wallpaperUri) {
        style = WindowsStyle.normalize(style);
        if (style.equals(WindowsStyle.CLASSIC)) return true;

        File userReg = new File(container.getRootDir(), ".wine/user.reg");
        if (!userReg.isFile()) return false;

        try (WineRegistryEditor registry = new WineRegistryEditor(userReg)) {
            writePersonalization(registry);
            writeColors(registry);
            writeAccent(registry, style);
            writeFontSmoothing(registry);
            writeFontSubstitutes(registry, container);
            if (WindowsStyle.isWindows11(style)) {
                File wallpaper = prepareWallpaper(context, container, wallpaperUri);
                if (wallpaper != null) {
                    registry.setStringValue(DESKTOP_KEY, "Wallpaper", WALLPAPER_REGISTRY_PATH);
                }
            }
            return true;
        } catch (Exception e) {
            Log.e(TAG, "Unable to apply Windows style " + style + " to container " + container.id, e);
            return false;
        }
    }

    public static long wallpaperStamp(Container container) {
        File file = getWallpaperFile(container);
        return file.isFile() ? file.lastModified() : 0L;
    }

    private static File getWallpaperFile(Container container) {
        return new File(container.getRootDir(), ".wine/drive_c/WinScaler/" + WALLPAPER_FILE_NAME);
    }

    private static File prepareWallpaper(Context context, Container container, Uri wallpaperUri) {
        File target = getWallpaperFile(container);
        if (wallpaperUri == null) return target.isFile() ? target : null;
        if (context == null) return target.isFile() ? target : null;

        Bitmap bitmap = null;
        File temp = new File(target.getParentFile(), WALLPAPER_FILE_NAME + ".tmp");
        try {
            bitmap = ImageUtils.getBitmapFromUri(context, wallpaperUri, 2560);
            if (bitmap == null) return target.isFile() ? target : null;
            target.getParentFile().mkdirs();
            if (!MSBitmap.create(bitmap, temp)) return target.isFile() ? target : null;
            if (!temp.renameTo(target)) return target.isFile() ? target : null;
            return target;
        } catch (Exception e) {
            Log.w(TAG, "Unable to copy Windows style wallpaper for container " + container.id, e);
            return target.isFile() ? target : null;
        } finally {
            if (bitmap != null) bitmap.recycle();
            if (temp.exists() && !temp.equals(target)) temp.delete();
        }
    }

    private static void writePersonalization(WineRegistryEditor registry) {
        registry.setDwordValue(PERSONALIZE_KEY, "AppsUseLightTheme", 0);
        registry.setDwordValue(PERSONALIZE_KEY, "SystemUsesLightTheme", 0);
    }

    private static void writeAccent(WineRegistryEditor registry, String style) {
        if (!WindowsStyle.isWindows11(style)) return;
        registry.setDwordValue(PERSONALIZE_KEY, "EnableTransparency", 1);
        registry.setDwordValue(DWM_KEY, "ColorPrevalence", 0);
        registry.setDwordValue(DWM_KEY, "AccentColor", 0xFFD47800);
        registry.setDwordValue(DWM_KEY, "ColorizationColor", 0xC40078D4);
    }

    private static void writeColors(WineRegistryEditor registry) {
        setColor(registry, "Window", "32 32 32");
        setColor(registry, "WindowText", "255 255 255");
        setColor(registry, "Menu", "32 32 32");
        setColor(registry, "MenuText", "255 255 255");
        setColor(registry, "MenuBar", "32 32 32");
        setColor(registry, "ActiveTitle", "32 32 32");
        setColor(registry, "TitleText", "255 255 255");
        setColor(registry, "InactiveTitle", "32 32 32");
        setColor(registry, "InactiveTitleText", "200 200 200");
        setColor(registry, "ButtonFace", "45 45 45");
        setColor(registry, "ButtonText", "255 255 255");
        setColor(registry, "ButtonHighlight", "64 64 64");
        setColor(registry, "ButtonShadow", "20 20 20");
        setColor(registry, "Highlight", "0 120 212");
        setColor(registry, "HighlightText", "255 255 255");
        setColor(registry, "ActiveBorder", "69 69 69");
        setColor(registry, "InactiveBorder", "45 45 45");
        setColor(registry, "ApplicationWorkspace", "24 24 24");
        setColor(registry, "Background", "24 24 24");
        setColor(registry, "GrayText", "160 160 160");
    }

    private static void setColor(WineRegistryEditor registry, String name, String value) {
        registry.setStringValue(COLORS_KEY, name, value);
    }

    private static void writeFontSmoothing(WineRegistryEditor registry) {
        registry.setStringValue(DESKTOP_KEY, "FontSmoothing", "2");
        registry.setDwordValue(DESKTOP_KEY, "FontSmoothingType", 2);
        registry.setDwordValue(DESKTOP_KEY, "FontSmoothingOrientation", 1);
    }

    private static void writeFontSubstitutes(WineRegistryEditor registry, Container container) {
        String font = findSegoeFont(container);
        if (font == null) return;
        registry.setStringValue(FONT_SUBSTITUTES_KEY, "MS Shell Dlg", font);
        registry.setStringValue(FONT_SUBSTITUTES_KEY, "MS Shell Dlg 2", font);
    }

    private static String findSegoeFont(Container container) {
        File fontsDir = new File(container.getRootDir(), ".wine/drive_c/windows/Fonts");
        File[] files = fontsDir.listFiles();
        if (files == null) return null;

        boolean hasSegoe = false;
        boolean hasVariable = false;
        for (File file : files) {
            String name = file.getName().toLowerCase(Locale.ROOT);
            if (!name.endsWith(".ttf")) continue;
            if (name.contains("segui") || name.contains("segoe")) {
                hasSegoe = true;
                if (name.contains("segui") && name.contains("var")) hasVariable = true;
            }
        }
        if (hasVariable) return "Segoe UI Variable";
        if (hasSegoe) return "Segoe UI";
        return null;
    }
}
