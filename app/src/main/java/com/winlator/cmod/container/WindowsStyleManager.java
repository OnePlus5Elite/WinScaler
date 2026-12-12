package com.winlator.cmod.container;

import android.util.Log;

import com.winlator.cmod.core.WineRegistryEditor;

import java.io.File;
import java.util.Locale;

public final class WindowsStyleManager {
    private static final String TAG = "WindowsStyleManager";
    private static final String PERSONALIZE_KEY = "Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize";
    private static final String COLORS_KEY = "Control Panel\\Colors";
    private static final String DESKTOP_KEY = "Control Panel\\Desktop";
    private static final String FONT_SUBSTITUTES_KEY = "Software\\Microsoft\\Windows NT\\CurrentVersion\\FontSubstitutes";

    private WindowsStyleManager() {}

    public static boolean apply(Container container, String style) {
        style = WindowsStyle.normalize(style);
        if (style.equals(WindowsStyle.CLASSIC)) return true;

        File userReg = new File(container.getRootDir(), ".wine/user.reg");
        if (!userReg.isFile()) return false;

        try (WineRegistryEditor registry = new WineRegistryEditor(userReg)) {
            writePersonalization(registry, style);
            writeColors(registry);
            writeFontSmoothing(registry);
            writeFontSubstitutes(registry, container);
            return true;
        } catch (Exception e) {
            Log.e(TAG, "Unable to apply Windows style " + style + " to container " + container.id, e);
            return false;
        }
    }

    private static void writePersonalization(WineRegistryEditor registry, String style) {
        registry.setDwordValue(PERSONALIZE_KEY, "AppsUseLightTheme", 0);
        registry.setDwordValue(PERSONALIZE_KEY, "SystemUsesLightTheme", 0);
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
