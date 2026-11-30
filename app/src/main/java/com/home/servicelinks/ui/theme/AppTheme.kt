package com.home.servicelinks.ui.theme

import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/**
 * Reusable design system extracted from HomeBills.
 *
 * Usage:
 *   AppTheme(mode = AppThemeMode.System, dynamicColor = false) { YourScreen() }
 * Inside any composable:
 *   MaterialTheme.colorScheme.*   (standard Material 3 roles, already mapped)
 *   MaterialTheme.appColors.*     (extra app roles: topCard, accent, actionText ...)
 *
 * Requires Material3 1.2+ (ripple configuration) and androidx.core (WindowCompat).
 */

// ───────────────────────────── Palette ─────────────────────────────

object AppPalette {
    /** Fixed accent (red/pink). Used for the year pill, selected chips and every danger button.
     *  It never changes with theme mode or dynamic colour. */
    val accent = Color(0xFFC2185B)
    val onAccent = Color.White

    // Light
    val lightBackground           = Color(0xFFF5F5F5)
    val lightContainerLowest      = Color(0xFFFFFFFF)
    val lightContainerLow         = Color(0xFFFCFCFB)
    val lightContainer            = Color(0xFFFFFFFF)
    val lightContainerHigh        = Color(0xFFF0F0EF)
    val lightContainerHighest     = Color(0xFFEBEBEB)
    val lightText                 = Color(0xFF191918)
    val lightMuted                = Color(0xFF6F6F69)
    val lightOutline              = Color(0xFFD6D6D3)
    val lightOutlineVariant       = Color(0xFFE3E3E1)
    val lightPrimary              = Color(0xFF0057FF)
    val lightOnPrimary            = Color(0xFFFFFFFF)
    val lightSecondaryContainer   = Color(0xFFE5EEFF)
    val lightOnSecondaryContainer = Color(0xFF0057FF)

    // Dark (neutral)
    val darkBackground            = Color(0xFF191919)
    val darkContainerLowest       = Color(0xFF141414)
    val darkContainerLow          = Color(0xFF1D1D1B)
    val darkContainer             = Color(0xFF242422)
    val darkContainerHigh         = Color(0xFF2C2C2A)
    val darkContainerHighest      = Color(0xFF343432)
    val darkText                  = Color(0xFFF2F2EF)
    val darkMuted                 = Color(0xFFAAA9A2)
    val darkOutline               = Color(0xFF5A5A56)
    val darkOutlineVariant        = Color(0xFF3A3A37)
    val darkPrimary               = Color(0xFF3378FF)
    val darkOnPrimary             = Color(0xFFFFFFFF)
    val darkSecondaryContainer    = Color(0xFF1E2A42)
    val darkOnSecondaryContainer  = Color(0xFF8DB2FF)

    // Navy dark (optional second dark theme)
    val navyBackground            = Color(0xFF040A2F)
    val navyContainerLowest       = Color(0xFF02072A)
    val navyContainerLow          = Color(0xFF080F3A)
    val navyContainer             = Color(0xFF0C1542)
    val navyContainerHigh         = Color(0xFF121B4C)
    val navyContainerHighest      = Color(0xFF172156)
    val navyText                  = Color(0xFFE2E3FF)
    val navyMuted                 = Color(0xFFA3A8D5)
    val navyOutline               = Color(0xFF6D739D)
    val navyOutlineVariant        = Color(0xFF404775)
    val navyPrimary               = Color(0xFF8AACFF)
    val navyOnPrimary             = Color(0xFF002B6B)
    val navySecondaryContainer    = Color(0xFF293CA1)
    val navyOnSecondaryContainer  = Color(0xFFC7CDFF)

    // Tertiary (amber)
    val amber300     = Color(0xFFFFD27A)
    val amber900     = Color(0xFF4A3500)
    val amberOnLight = Color(0xFF7A5900)
}

enum class AppThemeMode { System, Light, Dark, Navy }

// ───────────────────────────── Colour schemes ─────────────────────────────

private fun lightScheme(): ColorScheme = with(AppPalette) {
    lightColorScheme(
        primary = lightPrimary, onPrimary = lightOnPrimary,
        primaryContainer = lightSecondaryContainer, onPrimaryContainer = lightOnSecondaryContainer,
        secondary = lightPrimary, onSecondary = lightOnPrimary,
        secondaryContainer = lightSecondaryContainer, onSecondaryContainer = lightOnSecondaryContainer,
        tertiary = amberOnLight, onTertiary = Color.White,
        tertiaryContainer = amber300, onTertiaryContainer = amber900,
        background = lightBackground, onBackground = lightText,
        surface = lightBackground, onSurface = lightText,
        surfaceVariant = lightContainerHigh, onSurfaceVariant = lightMuted,
        surfaceContainerLowest = lightContainerLowest, surfaceContainerLow = lightContainerLow,
        surfaceContainer = lightContainer, surfaceContainerHigh = lightContainerHigh,
        surfaceContainerHighest = lightContainerHighest,
        surfaceTint = lightPrimary, outline = lightOutline, outlineVariant = lightOutlineVariant,
        inverseSurface = lightText, inverseOnSurface = lightBackground, inversePrimary = darkPrimary
    )
}

private fun darkScheme(): ColorScheme = with(AppPalette) {
    darkColorScheme(
        primary = darkPrimary, onPrimary = darkOnPrimary,
        primaryContainer = darkSecondaryContainer, onPrimaryContainer = darkOnSecondaryContainer,
        secondary = darkPrimary, onSecondary = darkOnPrimary,
        secondaryContainer = darkSecondaryContainer, onSecondaryContainer = darkOnSecondaryContainer,
        tertiary = amber300, onTertiary = amber900,
        tertiaryContainer = amber300, onTertiaryContainer = amber900,
        background = darkBackground, onBackground = darkText,
        surface = darkBackground, onSurface = darkText,
        surfaceVariant = darkContainerHigh, onSurfaceVariant = darkMuted,
        surfaceContainerLowest = darkContainerLowest, surfaceContainerLow = darkContainerLow,
        surfaceContainer = darkContainer, surfaceContainerHigh = darkContainerHigh,
        surfaceContainerHighest = darkContainerHighest,
        surfaceTint = darkPrimary, outline = darkOutline, outlineVariant = darkOutlineVariant,
        inverseSurface = darkText, inverseOnSurface = darkBackground, inversePrimary = lightPrimary
    )
}

private fun navyScheme(): ColorScheme = with(AppPalette) {
    darkColorScheme(
        primary = navyPrimary, onPrimary = navyOnPrimary,
        primaryContainer = navySecondaryContainer, onPrimaryContainer = navyOnSecondaryContainer,
        secondary = navyPrimary, onSecondary = navyOnPrimary,
        secondaryContainer = navySecondaryContainer, onSecondaryContainer = navyOnSecondaryContainer,
        tertiary = amber300, onTertiary = amber900,
        tertiaryContainer = amber300, onTertiaryContainer = amber900,
        background = navyBackground, onBackground = navyText,
        surface = navyBackground, onSurface = navyText,
        surfaceVariant = navyContainerHigh, onSurfaceVariant = navyMuted,
        surfaceContainerLowest = navyContainerLowest, surfaceContainerLow = navyContainerLow,
        surfaceContainer = navyContainer, surfaceContainerHigh = navyContainerHigh,
        surfaceContainerHighest = navyContainerHighest,
        surfaceTint = navyPrimary, outline = navyOutline, outlineVariant = navyOutlineVariant,
        inverseSurface = navyText, inverseOnSurface = navyBackground, inversePrimary = lightPrimary
    )
}

/** True when Material You dynamic colour can be used (Android 12+). */
val dynamicColorSupported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

// ───────────────────────────── Extra app roles ─────────────────────────────

@Immutable
data class AppColors(
    val scheme: ColorScheme,
    val isDark: Boolean,
    /** List / settings item cards and entry-field fill. */
    val itemContainer: Color,
    /** Panels one step below the item cards. */
    val panelColor: Color,
    /** Dialog / elevated card colour. */
    val dialogCardColor: Color,
    /** Accent for outlines, focused fields, cursor. */
    val actionBlue: Color,
    /** Text/icon colour ON a secondaryContainer button (Save, Add ...). */
    val actionText: Color,
    val mainText: Color,
    val secondaryText: Color,
    /** Hero info cards, floating-nav active item, bottom "total" rows:
     *  accent blue + onPrimary in light theme, secondaryContainer in dark themes. */
    val topCardContainer: Color,
    val topCardContent: Color,
    /** Small pills sitting ON a top card (inverted so they stay visible). */
    val topPillContainer: Color,
    val topPillContent: Color,
    /** Fixed red accent: year pill, selected chips, danger buttons. */
    val accent: Color,
    val onAccent: Color
)

fun appColors(
    isDark: Boolean,
    dynamicColor: Boolean = false,
    context: Context? = null,
    navy: Boolean = false
): AppColors {
    val scheme = when {
        dynamicColor && dynamicColorSupported && context != null ->
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        isDark && navy -> navyScheme()
        isDark -> darkScheme()
        else -> lightScheme()
    }
    return AppColors(
        scheme = scheme,
        isDark = isDark,
        itemContainer = scheme.surfaceContainer,
        panelColor = scheme.surfaceContainerLow,
        dialogCardColor = scheme.surfaceContainerHigh,
        actionBlue = scheme.primary,
        actionText = scheme.onSecondaryContainer,
        mainText = scheme.onSurface,
        secondaryText = scheme.onSurfaceVariant,
        topCardContainer = if (isDark) scheme.secondaryContainer else scheme.primary,
        topCardContent = if (isDark) scheme.onSecondaryContainer else scheme.onPrimary,
        topPillContainer = if (isDark) scheme.primary else scheme.onPrimary,
        topPillContent = if (isDark) scheme.onPrimary else scheme.primary,
        accent = AppPalette.accent,
        onAccent = AppPalette.onAccent
    )
}

val LocalAppColors = staticCompositionLocalOf<AppColors> { error("Wrap your UI in AppTheme { }") }

val MaterialTheme.appColors: AppColors
    @Composable get() = LocalAppColors.current

// ───────────────────────────── Theme wrapper ─────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTheme(
    mode: AppThemeMode = AppThemeMode.System,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val isDark = when (mode) {
        AppThemeMode.Light -> false
        AppThemeMode.Dark, AppThemeMode.Navy -> true
        AppThemeMode.System -> systemDark
    }
    val colors = remember(isDark, dynamicColor, mode) {
        appColors(isDark, dynamicColor, context, navy = mode == AppThemeMode.Navy)
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as android.app.Activity).window
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !isDark
            controller.isAppearanceLightNavigationBars = !isDark
        }
    }

    CompositionLocalProvider(
        LocalAppColors provides colors,
        // No ripple / pressed-state overlay anywhere in the app
        LocalRippleConfiguration provides RippleConfiguration(
            color = Color.Transparent,
            rippleAlpha = RippleAlpha(0f, 0f, 0f, 0f)
        )
    ) {
        MaterialTheme(colorScheme = colors.scheme, content = content)
    }
}
