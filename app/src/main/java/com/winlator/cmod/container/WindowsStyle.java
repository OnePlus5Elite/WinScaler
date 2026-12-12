package com.winlator.cmod.container;

public final class WindowsStyle {
    public static final String CLASSIC = "classic";
    public static final String DARK = "dark";
    public static final String WINDOWS11 = "windows11";

    private WindowsStyle() {}

    public static String normalize(String style) {
        if (style == null) return CLASSIC;
        String value = style.trim().toLowerCase(java.util.Locale.ROOT);
        if (value.equals(DARK)) return DARK;
        if (value.equals(WINDOWS11) || value.equals("win11")) return WINDOWS11;
        return CLASSIC;
    }

    public static boolean isDark(String style) {
        return DARK.equals(normalize(style));
    }

    public static boolean isWindows11(String style) {
        return WINDOWS11.equals(normalize(style));
    }
}
