package com.winlator.cmod.ui.theme

import android.R as AndroidR
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.ColorStateList
import android.view.View
import androidx.appcompat.widget.Toolbar
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.graphics.ColorUtils
import androidx.drawerlayout.widget.DrawerLayout
import androidx.preference.PreferenceManager
import com.google.android.material.navigation.NavigationView
import com.winlator.cmod.MainActivity
import com.winlator.cmod.R

enum class WinlatorThemeType(
    val id: String,
    val displayName: String,
    val description: String
) {
    AMOLED("amoled", "AMOLED", "Pure black background for OLED displays");

    companion object {
        /** WinScaler ships a single (AMOLED) look; every old or unknown id maps to it. */
        fun fromId(id: String?): WinlatorThemeType = AMOLED
    }
}

object WinlatorThemeManager {
    private const val PREF_KEY = "winlator_ui_theme"
    private const val PREF_ACCENT = "winlator_ui_accent"
    private const val PREF_TINT = "winlator_ui_tint"
    private val currentState = mutableStateOf(WinlatorThemeType.AMOLED)
    /** Accent colour (ARGB) over the theme, 0 = the theme's own. */
    private val accentState = androidx.compose.runtime.mutableIntStateOf(0)
    /** Colour the whole interface is tinted with (ARGB), 0 = the theme's own. */
    private val tintState = androidx.compose.runtime.mutableIntStateOf(0)
    private var initialized = false

    private fun ensureInitialized(context: Context) {
        if (initialized) return
        val prefs = PreferenceManager.getDefaultSharedPreferences(context.applicationContext)
        // Only AMOLED is kept: a theme saved by an older build (or an unknown id) is switched to it.
        currentState.value = WinlatorThemeType.AMOLED
        if (prefs.getString(PREF_KEY, null) != WinlatorThemeType.AMOLED.id) {
            prefs.edit().putString(PREF_KEY, WinlatorThemeType.AMOLED.id).apply()
        }
        accentState.intValue = prefs.getInt(PREF_ACCENT, 0)
        tintState.intValue = prefs.getInt(PREF_TINT, 0)
        initialized = true
    }

    @Composable
    fun currentTheme(): WinlatorThemeType {
        val context = LocalContext.current
        ensureInitialized(context)
        return currentState.value
    }

    fun currentTheme(context: Context): WinlatorThemeType {
        ensureInitialized(context)
        return currentState.value
    }

    /** The accent colour; read in composition, so changing it recolours the UI at once. */
    val accent: Int get() = accentState.intValue

    fun accent(context: Context): Int { ensureInitialized(context); return accentState.intValue }

    fun setAccent(context: Context, argb: Int) {
        ensureInitialized(context)
        PreferenceManager.getDefaultSharedPreferences(context.applicationContext).edit().putInt(PREF_ACCENT, argb).apply()
        accentState.intValue = argb
    }

    /** The interface colour; read in composition like [accent]. */
    val tint: Int get() = tintState.intValue

    fun setTint(context: Context, argb: Int) {
        ensureInitialized(context)
        PreferenceManager.getDefaultSharedPreferences(context.applicationContext).edit().putInt(PREF_TINT, argb).apply()
        tintState.intValue = argb
    }

    fun setTheme(context: Context, theme: WinlatorThemeType) {
        ensureInitialized(context)
        if (currentState.value == theme) return
        PreferenceManager.getDefaultSharedPreferences(context.applicationContext)
            .edit()
            .putString(PREF_KEY, theme.id)
            .apply()
        currentState.value = theme
    }
}

private val AmoledColors = darkColorScheme(
    primary = Color.White, onPrimary = Color.Black,
    primaryContainer = Color(0xFF191919), onPrimaryContainer = Color.White,
    secondary = Color(0xFFD0D0D0), onSecondary = Color.Black,
    secondaryContainer = Color(0xFF101010), onSecondaryContainer = Color(0xFFECECEC),
    background = Color.Black, onBackground = Color(0xFFF7F7F7),
    surface = Color(0xFF050505), onSurface = Color(0xFFF7F7F7),
    surfaceVariant = Color(0xFF0D0D0D), onSurfaceVariant = Color(0xFFAAAAAA),
    outline = Color(0xFF383838), outlineVariant = Color(0xFF202020),
    error = Color(0xFFFFB4AB), onError = Color(0xFF690005)
)


/**
 * The theme's colours, tinted with the interface colour and then given the accent colour
 * (Settings > Appearance). With no accent of its own, the interface colour is the accent too.
 */
internal fun winlatorColorScheme(theme: WinlatorThemeType): ColorScheme {
    val tint = WinlatorThemeManager.tint
    val accent = WinlatorThemeManager.accent.takeIf { it != 0 } ?: tint
    return baseColorScheme(theme).withTint(tint, false, true).withAccent(accent, false)
}

/** Interface colour swatches (the accent swatches without the neutral white). */
val WINLATOR_TINTS: List<Int> get() = WINLATOR_ACCENTS.dropLast(1)

/**
 * Backgrounds, cards, outlines and secondary text take on the interface colour; text stays
 * readable since only a small share of the colour is mixed into each tone.
 */
private fun ColorScheme.withTint(argb: Int, light: Boolean, amoled: Boolean): ColorScheme {
    if (argb == 0) return this
    val c = Color(argb)
    fun mix(base: Color, k: Float) = androidx.compose.ui.graphics.lerp(base, c, k)
    val s = if (light) 0.75f else 1f
    return copy(
        background = if (amoled) background else mix(background, 0.07f * s),
        surface = mix(surface, (if (amoled) 0.05f else 0.10f) * s),
        surfaceVariant = mix(surfaceVariant, 0.14f * s),
        surfaceContainerLowest = mix(background, 0.05f * s),
        surfaceContainerLow = mix(surface, 0.08f * s),
        surfaceContainer = mix(surface, 0.11f * s),
        surfaceContainerHigh = mix(surfaceVariant, 0.13f * s),
        surfaceContainerHighest = mix(surfaceVariant, 0.17f * s),
        surfaceBright = mix(surfaceVariant, 0.18f * s),
        surfaceDim = mix(background, 0.06f * s),
        inverseSurface = mix(inverseSurface, 0.10f),
        secondaryContainer = mix(secondaryContainer, 0.20f * s),
        onSecondaryContainer = mix(onSecondaryContainer, 0.15f),
        tertiary = mix(tertiary, 0.5f),
        tertiaryContainer = mix(tertiaryContainer, 0.25f * s),
        onBackground = mix(onBackground, 0.05f),
        onSurface = mix(onSurface, 0.05f),
        onSurfaceVariant = mix(onSurfaceVariant, 0.28f),
        outline = mix(outline, 0.32f),
        outlineVariant = mix(outlineVariant, 0.22f * s)
    )
}

/** Accent swatches of the palette (dark-theme shades; a light theme gets them darker). */
val WINLATOR_ACCENTS: List<Int> = listOf(
    0xFF82B8FF, 0xFF7FD3F5, 0xFF6FD6C4, 0xFF9DC9A8, 0xFFB5D46A, 0xFFF2D06B,
    0xFFFFB074, 0xFFFF7A1A, 0xFFFF8A8F, 0xFFF48FB1, 0xFFD0BCFF, 0xFFB9B4F5, 0xFFF4F4F6
).map { it.toInt() }

internal fun accentFor(argb: Int, light: Boolean): Color =
    if (light) androidx.compose.ui.graphics.lerp(Color(argb), Color.Black, 0.45f) else Color(argb)

internal fun accentOutlineColor(outline: Int, accent: Int): Int =
    ColorUtils.blendARGB(outline, accent, 0.25f)

private fun ColorScheme.withAccent(argb: Int, light: Boolean): ColorScheme {
    if (argb == 0) return this
    val a = accentFor(argb, light)
    val onA = if (a.luminance() > 0.45f) Color(0xFF111215) else Color.White
    val container = androidx.compose.ui.graphics.lerp(a, if (light) Color.White else Color.Black, 0.6f)
    return copy(
        primary = a, onPrimary = onA,
        primaryContainer = container, onPrimaryContainer = if (light) Color(0xFF15161A) else Color(0xFFF2F3F5),
        secondary = androidx.compose.ui.graphics.lerp(secondary, a, 0.35f)
    )
}

private fun baseColorScheme(theme: WinlatorThemeType): ColorScheme = AmoledColors

private val WinlatorTypography = Typography(
    displaySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 38.sp, lineHeight = 44.sp, letterSpacing = (-0.6).sp),
    headlineLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 34.sp, lineHeight = 40.sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 34.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 22.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 23.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 20.sp)
)

private val WinlatorShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp), small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp), large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun WinlatorTheme(content: @Composable () -> Unit) {
    val theme = WinlatorThemeManager.currentTheme()
    val colors = winlatorColorScheme(theme)
    ApplySystemBarAppearance(theme)
    ApplyLegacyChrome(colors)
    MaterialTheme(colorScheme = colors, typography = WinlatorTypography, shapes = WinlatorShapes) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground
        ) {
            content()
        }
    }
}

@Composable
fun WinZTheme(content: @Composable () -> Unit) = WinlatorTheme(content)

/**
 * The app's colours and type for something drawn over a screen (a banner, a toast): no background
 * of its own. [WinlatorTheme] fills its whole area with the screen colour, which put an opaque
 * rectangle behind a see-through card.
 */
@Composable
fun WinZOverlayTheme(content: @Composable () -> Unit) {
    val colors = winlatorColorScheme(WinlatorThemeManager.currentTheme())
    MaterialTheme(colorScheme = colors, typography = WinlatorTypography, shapes = WinlatorShapes) {
        CompositionLocalProvider(LocalContentColor provides colors.onSurface) { content() }
    }
}

@Composable
private fun ApplySystemBarAppearance(theme: WinlatorThemeType) {
    val activity = LocalContext.current.findActivity() ?: return
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window ?: activity.window
    DisposableEffect(window, theme) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = false
        controller.isAppearanceLightNavigationBars = false
        onDispose { }
    }
}

@Composable
private fun ApplyLegacyChrome(colors: ColorScheme) {
    val activity = LocalContext.current.findActivity()
    DisposableEffect(activity, colors) {
        activity?.let { host ->
            val background = colors.background.toArgb()
            val surface = colors.surface.toArgb()
            val onSurface = colors.onSurface.toArgb()

            host.window.decorView.setBackgroundColor(background)
            host.findViewById<DrawerLayout>(R.id.DrawerLayout)?.let { drawerLayout ->
                drawerLayout.setBackgroundColor(background)
                if (drawerLayout.childCount > 0) {
                    drawerLayout.getChildAt(0)?.setBackgroundColor(background)
                }
            }
            host.findViewById<View>(R.id.FLFragmentContainer)?.setBackgroundColor(background)

            val toolbar = host.findViewById<Toolbar>(R.id.Toolbar)
            val glassHeader = host is MainActivity && host.isLibraryGlassHeader
            if (glassHeader) {
                toolbar?.setBackgroundResource(R.drawable.ui_glass_header)
                toolbar?.setTitleTextColor(android.graphics.Color.WHITE)
                toolbar?.navigationIcon = toolbar?.navigationIcon?.mutate()?.apply { setTint(android.graphics.Color.WHITE) }
                toolbar?.menu?.let { menu ->
                    for (i in 0 until menu.size()) {
                        menu.getItem(i).icon?.mutate()?.setTint(android.graphics.Color.WHITE)
                    }
                }
            } else {
                toolbar?.setBackgroundColor(surface)
                toolbar?.setTitleTextColor(onSurface)
                toolbar?.navigationIcon = toolbar?.navigationIcon?.mutate()?.apply { setTint(onSurface) }
                toolbar?.menu?.let { menu ->
                    for (i in 0 until menu.size()) {
                        menu.getItem(i).icon?.mutate()?.setTint(onSurface)
                    }
                }
            }

            val selectedStates = arrayOf(
                intArrayOf(AndroidR.attr.state_checked),
                intArrayOf()
            )
            val navColors = intArrayOf(colors.primary.toArgb(), colors.onSurfaceVariant.toArgb())
            val tint = ColorStateList(selectedStates, navColors)

            host.findViewById<NavigationView>(R.id.NavigationView)?.let { drawer ->
                drawer.setBackgroundColor(surface)
                drawer.itemIconTintList = tint
                drawer.itemTextColor = ColorStateList.valueOf(onSurface)
            }
        }
        onDispose { }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** Theme colours for the View-based parts (toolbar menus) that Compose doesn't draw. */
object ThemeColors {
    /** Icons and text on the top bar: dark in the white theme, light in the dark ones. */
    @JvmStatic
    fun onSurface(context: Context): Int =
        winlatorColorScheme(WinlatorThemeManager.currentTheme(context)).onSurface.toArgb()
}
