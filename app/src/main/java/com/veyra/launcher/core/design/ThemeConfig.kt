package com.veyra.launcher.core.design

import kotlinx.serialization.Serializable

/** Animation intensity tri-state from the Theming screen. */
@Serializable
enum class AnimationIntensity(val displayName: String) {
    Low("Low"),
    Medium("Medium"),
    High("High");

    companion object {
        fun fromName(name: String?): AnimationIntensity =
            entries.firstOrNull { it.displayName.equals(name, ignoreCase = true) } ?: Medium
    }

    /** Tween duration multiplier used to throttle motion. */
    val scale: Float
        get() = when (this) {
            Low -> 0.4f
            Medium -> 1f
            High -> 1.6f
        }
}

/** Icon styling option from the Theming screen. */
@Serializable
enum class IconStyle(val displayName: String) {
    Default("Default"),
    Outlined("Outlined"),
    Filled("Filled");

    companion object {
        fun fromName(name: String?): IconStyle =
            entries.firstOrNull { it.displayName.equals(name, ignoreCase = true) } ?: Default
    }
}

/**
 * Persisted theme configuration. Stored as JSON in DataStore (small, flat data).
 * Pure data — the [VeyraTheme] composable interprets it.
 */
@Serializable
data class ThemeConfig(
    val presetId: String = ThemePreset.Midnight.id,
    val accentName: String = AccentColor.Teal.displayName,
    val darkMode: Boolean = true,
    val useDynamicColor: Boolean = false,
    val wallpaperDerivedAccent: Boolean = false,
    val iconStyle: String = IconStyle.Default.displayName,
    val animationIntensity: String = AnimationIntensity.Medium.displayName,
    val showAppLabels: Boolean = true,
    val iconSizePct: Int = 100, // 60..140
) {
    val preset: ThemePreset get() = ThemePreset.fromId(presetId)
    val accent: AccentColor get() = AccentColor.fromName(accentName)
    val iconStyleEnum: IconStyle get() = IconStyle.fromName(iconStyle)
    val animation: AnimationIntensity get() = AnimationIntensity.fromName(animationIntensity)
}

val DefaultThemeConfig = ThemeConfig()