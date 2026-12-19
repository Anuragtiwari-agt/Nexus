package com.nexusremote.core.theme

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class GlassTokens(
    val isDark: Boolean,
    val backgroundMain: Color,
    val backgroundSecondary: Color,
    // Tiered transparency for layered glass depth
    val primaryGlassTop: Color,
    val primaryGlassBottom: Color,
    val secondaryGlassTop: Color,
    val secondaryGlassBottom: Color,
    val subtleGlass: Color,
    val floatingBarTint: Color,
    val dialogBackdropTint: Color,
    // Specular lighting & fine translucent borders
    val glassSurface: Color,
    val glassHighlight: Color,
    val borderBright: Color,
    val borderSubtle: Color,
    val ambientShadow: Color,
    // Semantic accents
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val purpleAccent: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    // Text hierarchy
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    // Geometry & blur capability
    val cardRadius: Dp = 24.dp,
    val tileRadius: Dp = 20.dp,
    val controlRadius: Dp = 18.dp,
    val pillRadius: Dp = 28.dp,
    val borderWidth: Dp = 1.dp,
    val blurRadius: Dp = 22.dp,
    val supportsBlur: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
    val reduceMotion: Boolean = false,
)

val DarkGlassTokens = GlassTokens(
    isDark = true,
    backgroundMain = NexusGlassBackgroundMain,
    backgroundSecondary = NexusGlassBackgroundSecondary,
    primaryGlassTop = Color(0x22FFFFFF),       // ~13% top sheen for hero / primary panels
    primaryGlassBottom = Color(0x1118243E),    // cool translucent navy bottom
    secondaryGlassTop = Color(0x14FFFFFF),     // ~8% for secondary metric/list cards
    secondaryGlassBottom = Color(0x0B101827),
    subtleGlass = Color(0x0CFFFFFF),           // ~5% for nested chips & subtle rows
    floatingBarTint = Color(0xD90E1628),       // rich frosted dark navy base under nav/toolbar
    dialogBackdropTint = Color(0xED101827),
    glassSurface = NexusGlassSurface,
    glassHighlight = NexusGlassHighlight,
    borderBright = Color(0x36FFFFFF),
    borderSubtle = NexusGlassBorder,
    ambientShadow = Color(0x7002050D),
    primaryAccent = NexusGlassCyan,
    secondaryAccent = NexusGlassMint,
    purpleAccent = NexusGlassPurple,
    success = NexusGlassSuccess,
    warning = NexusGlassWarning,
    error = NexusGlassError,
    textPrimary = NexusGlassTextPrimary,
    textSecondary = NexusGlassTextSecondary,
    textMuted = NexusGlassTextMuted,
)

val LightGlassTokens = GlassTokens(
    isDark = false,
    backgroundMain = NexusLightPrimaryBg,
    backgroundSecondary = NexusLightSecondaryBg,
    primaryGlassTop = Color(0xE8FFFFFF),
    primaryGlassBottom = Color(0xCCF1F6FD),
    secondaryGlassTop = Color(0xCCFFFFFF),
    secondaryGlassBottom = Color(0xB3EBF2FC),
    subtleGlass = Color(0x8FFFFFFF),
    floatingBarTint = Color(0xE8F7FAFF),
    dialogBackdropTint = Color(0xF5FFFFFF),
    glassSurface = Color(0x99FFFFFF),
    glassHighlight = Color(0xD9FFFFFF),
    borderBright = Color(0xFFFFFFFF),
    borderSubtle = Color(0x80CBD5E1),
    ambientShadow = Color(0x1F0F172A),
    primaryAccent = Color(0xFF0284C7),
    secondaryAccent = Color(0xFF059669),
    purpleAccent = Color(0xFF7C3AED),
    success = Color(0xFF10B981),
    warning = Color(0xFFD97706),
    error = Color(0xFFE11D48),
    textPrimary = NexusLightTextPrimary,
    textSecondary = NexusLightTextSecondary,
    textMuted = NexusLightTextMuted,
)

val LocalGlassTokens = staticCompositionLocalOf { DarkGlassTokens }
val LocalGlassNavBottomPadding = staticCompositionLocalOf { 0.dp }

object GlassTheme {
    val tokens: GlassTokens
        @Composable get() = LocalGlassTokens.current

    val colors: NexusExtendedColors
        @Composable get() = LocalNexusColors.current
}
