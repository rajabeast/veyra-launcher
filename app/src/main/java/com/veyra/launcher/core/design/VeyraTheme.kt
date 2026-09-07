package com.veyra.launcher.core.design

import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/**
 * Extra tokens the design uses that Material's [ColorScheme] cannot express,
 * exposed to every composable through [LocalVeyraTokens].
 */
@Immutable
data class VeyraTokens(
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val surface3: Color,
    val fg: Color,
    val muted: Color,
    val border: Color,
    val accent: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val warm: Color,
    val warmSoft: Color,
    val blue: Color,
    val blueSoft: Color,
    val purple: Color,
    val purpleSoft: Color,
    val danger: Color,
    val dangerSoft: Color,
    val amber: Color,
)

val LocalVeyraTokens = staticCompositionLocalOf {
    VeyraTokens(
        bg = VeyraColors.bg,
        surface = VeyraColors.surface,
        surface2 = VeyraColors.surface2,
        surface3 = VeyraColors.surface3,
        fg = VeyraColors.fg,
        muted = VeyraColors.muted,
        border = VeyraColors.border,
        accent = VeyraColors.accent,
        accentSoft = VeyraColors.accentSoft,
        onAccent = VeyraColors.onAccent,
        warm = VeyraColors.warm,
        warmSoft = VeyraColors.warmSoft,
        blue = VeyraColors.blue,
        blueSoft = VeyraColors.blueSoft,
        purple = VeyraColors.purple,
        purpleSoft = VeyraColors.purpleSoft,
        danger = VeyraColors.danger,
        dangerSoft = VeyraColors.dangerSoft,
        amber = VeyraColors.amber,
    )
}

@Composable
fun currentTokens(): VeyraTokens = LocalVeyraTokens.current

/** Pure mapping so it is cheap on recomposition and trivially testable. */
fun buildVeyraColorScheme(palette: VeyraPalette, accent: Color): ColorScheme {
    val al: (Color, Float) -> Color = { c, a -> c.copy(alpha = a) }
    return ColorScheme(
        primary = accent,
        onPrimary = VeyraColors.onAccent,
        primaryContainer = al(accent, 0.18f),
        onPrimaryContainer = accent,
        inversePrimary = accent,
        secondary = palette.muted,
        onSecondary = palette.fg,
        secondaryContainer = palette.surface3,
        onSecondaryContainer = palette.fg,
        tertiary = palette.fg,
        onTertiary = palette.bg,
        tertiaryContainer = palette.surface3,
        onTertiaryContainer = palette.fg,
        background = palette.bg,
        onBackground = palette.fg,
        surface = palette.surface,
        onSurface = palette.fg,
        surfaceVariant = palette.surface2,
        onSurfaceVariant = palette.muted,
        surfaceTint = accent,
        inverseSurface = palette.surface3,
        inverseOnSurface = palette.fg,
        error = VeyraColors.danger,
        onError = Color.White,
        errorContainer = VeyraColors.dangerSoft,
        onErrorContainer = VeyraColors.danger,
        outline = palette.border,
        outlineVariant = palette.border,
        scrim = Color.Black.copy(alpha = 0.6f),
        surfaceContainer = palette.surface,
        surfaceContainerLow = palette.surface,
        surfaceContainerLowest = palette.bg,
        surfaceContainerHigh = palette.surface2,
        surfaceContainerHighest = palette.surface3,
        surfaceBright = palette.surface,
        surfaceDim = palette.bg,
    )
}

/**
 * Root theme provider. Interprets [config] and feeds the whole Compose tree
 * Material colors + [LocalVeyraTokens].
 */
@Composable
fun VeyraTheme(
    config: ThemeConfig,
    wallpaperAccentOverride: Color? = null,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val accent = wallpaperAccentOverride ?: config.accent.color
    val palette = config.preset.palette(config.darkMode)

    val scheme = if (config.useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val base = if (config.darkMode) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        base.copy(
            primary = accent,
            onPrimary = VeyraColors.onAccent,
            primaryContainer = accent.copy(alpha = 0.18f),
            onPrimaryContainer = accent,
            background = palette.bg,
            onBackground = palette.fg,
            surface = palette.surface,
            onSurface = palette.fg,
            surfaceVariant = palette.surface2,
            onSurfaceVariant = palette.muted,
            outline = palette.border,
            outlineVariant = palette.border,
        )
    } else {
        buildVeyraColorScheme(palette, accent)
    }

    val tokens = VeyraTokens(
        bg = palette.bg,
        surface = palette.surface,
        surface2 = palette.surface2,
        surface3 = palette.surface3,
        fg = palette.fg,
        muted = palette.muted,
        border = palette.border,
        accent = accent,
        accentSoft = accent.copy(alpha = 0.12f),
        onAccent = VeyraColors.onAccent,
        warm = VeyraColors.warm,
        warmSoft = VeyraColors.warmSoft,
        blue = VeyraColors.blue,
        blueSoft = VeyraColors.blueSoft,
        purple = VeyraColors.purple,
        purpleSoft = VeyraColors.purpleSoft,
        danger = VeyraColors.danger,
        dangerSoft = VeyraColors.dangerSoft,
        amber = VeyraColors.amber,
    )

    CompositionLocalProvider(LocalVeyraTokens provides tokens) {
        MaterialTheme(
            colorScheme = scheme,
            typography = veyraMaterialTypography(),
            content = content,
        )
    }
}

private fun veyraMaterialTypography(): androidx.compose.material3.Typography {
    val d = androidx.compose.material3.Typography()
    return d.copy(
        displayLarge = VeyraType.Clock,
        displayMedium = VeyraType.ClockCompact,
        headlineLarge = VeyraType.FeatureTitle,
        headlineMedium = VeyraType.ScreenTitle,
        headlineSmall = VeyraType.ScreenTitleSmall,
        titleLarge = VeyraType.Greeting,
        titleMedium = VeyraType.Value,
        titleSmall = VeyraType.Body,
        bodyLarge = VeyraType.Value,
        bodyMedium = VeyraType.Body,
        bodySmall = VeyraType.BodySmall,
        labelLarge = VeyraType.Body,
        labelMedium = VeyraType.UppercaseLabel,
        labelSmall = VeyraType.AppLabel,
    )
}