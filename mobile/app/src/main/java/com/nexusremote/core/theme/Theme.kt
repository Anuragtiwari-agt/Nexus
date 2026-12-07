package com.nexusremote.core.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.nexusremote.domain.models.AccentPreset
import com.nexusremote.domain.models.ThemeMode

@Immutable
data class NexusExtendedColors(
    val isDark: Boolean,
    val secondaryBackground: Color,
    val cardBackground: Color,
    val elevatedSurface: Color,
    val subtleDivider: Color,
    val secondaryText: Color,
    val mutedText: Color,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val tertiaryAccent: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val hapticEnabled: Boolean = true,
)

private val DarkExtendedBase = NexusExtendedColors(
    isDark = true,
    secondaryBackground = NexusDarkSecondaryBg,
    cardBackground = NexusDarkSurfaceContainer,
    elevatedSurface = NexusDarkElevatedSurface,
    subtleDivider = Color(0xFF313E54),
    secondaryText = NexusTextSecondary,
    mutedText = NexusTextMuted,
    primaryAccent = NexusAccentPrimary,
    secondaryAccent = NexusAccentSecondary,
    tertiaryAccent = NexusAccentTertiary,
    success = NexusAccentSecondary,
    warning = NexusWarning,
    danger = NexusError,
)

private val LightExtendedBase = NexusExtendedColors(
    isDark = false,
    secondaryBackground = NexusLightSecondaryBg,
    cardBackground = NexusLightSurfaceContainer,
    elevatedSurface = NexusLightElevatedSurface,
    subtleDivider = Color(0xFFCBD5E1),
    secondaryText = NexusLightTextSecondary,
    mutedText = NexusLightTextMuted,
    primaryAccent = Color(0xFF0284C7),
    secondaryAccent = Color(0xFF059669),
    tertiaryAccent = Color(0xFF7C3AED),
    success = Color(0xFF10B981),
    warning = Color(0xFFD97706),
    danger = Color(0xFFE11D48),
)

val LocalNexusColors = staticCompositionLocalOf { DarkExtendedBase }

private fun accentColorFor(preset: AccentPreset, isDark: Boolean): Color = when (preset) {
    AccentPreset.SKY -> if (isDark) NexusAccentPrimary else Color(0xFF0284C7)
    AccentPreset.MINT -> if (isDark) NexusAccentSecondary else Color(0xFF059669)
    AccentPreset.VIOLET -> if (isDark) NexusAccentTertiary else Color(0xFF7C3AED)
}

@Composable
fun NexusRemoteTheme(
    darkTheme: Boolean = true,
    themeMode: ThemeMode? = null,
    dynamicColor: Boolean = false,
    accentPreset: AccentPreset = AccentPreset.SKY,
    hapticEnabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> systemDark
        null -> darkTheme
    }

    val context = LocalContext.current
    val resolvedAccent = accentColorFor(accentPreset, useDark)

    val colorScheme = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else if (useDark) {
        darkColorScheme(
            primary = resolvedAccent,
            onPrimary = NexusDarkPrimaryBg,
            secondary = NexusAccentSecondary,
            onSecondary = NexusDarkPrimaryBg,
            tertiary = NexusAccentTertiary,
            onTertiary = NexusDarkPrimaryBg,
            background = NexusDarkPrimaryBg,
            onBackground = NexusTextPrimary,
            surface = NexusDarkSecondaryBg,
            onSurface = NexusTextPrimary,
            surfaceVariant = NexusDarkSurfaceContainer,
            onSurfaceVariant = NexusTextSecondary,
            surfaceContainer = NexusDarkSurfaceContainer,
            surfaceContainerHigh = NexusDarkElevatedSurface,
            error = NexusError,
            onError = NexusTextPrimary,
            outline = Color(0xFF334155),
        )
    } else {
        lightColorScheme(
            primary = resolvedAccent,
            onPrimary = Color.White,
            secondary = Color(0xFF059669),
            onSecondary = Color.White,
            tertiary = Color(0xFF7C3AED),
            onTertiary = Color.White,
            background = NexusLightPrimaryBg,
            onBackground = NexusLightTextPrimary,
            surface = NexusLightSecondaryBg,
            onSurface = NexusLightTextPrimary,
            surfaceVariant = NexusLightSurfaceContainer,
            onSurfaceVariant = NexusLightTextSecondary,
            surfaceContainer = NexusLightSurfaceContainer,
            surfaceContainerHigh = NexusLightElevatedSurface,
            error = Color(0xFFE11D48),
            onError = Color.White,
            outline = Color(0xFFCBD5E1),
        )
    }

    val extended = (if (useDark) DarkExtendedBase else LightExtendedBase).copy(
        primaryAccent = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            colorScheme.primary
        } else {
            resolvedAccent
        },
        hapticEnabled = hapticEnabled,
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !useDark
                    isAppearanceLightNavigationBars = !useDark
                }
            }
        }
    }

    CompositionLocalProvider(LocalNexusColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NexusTypography,
            content = content,
        )
    }
}

object NexusTheme {
    val colors: NexusExtendedColors
        @Composable get() = LocalNexusColors.current
}
