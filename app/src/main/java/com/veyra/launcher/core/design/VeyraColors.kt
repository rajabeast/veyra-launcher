package com.veyra.launcher.core.design

import androidx.compose.ui.graphics.Color

/**
 * Veyra design tokens extracted verbatim from the approved design (design/ folder).
 *
 * Dark surfaces are the canonical look; the [ThemePreset] system can also provide
 * light palettes while preserving the same brand accent.
 */
object VeyraColors {
    val bg = Color(0xFF0A0A0C)
    val surface = Color(0xFF141418)
    val surface2 = Color(0xFF1C1C22)
    val surface3 = Color(0xFF242428)
    val fg = Color(0xFFF0F0F2)
    val muted = Color(0xFF7A7A82)
    val border = Color(0xFF2A2A30)

    val accent = Color(0xFF3DD6C8)
    val accentSoft = Color(0x1F3DD6C8) // 12% of accent

    val warm = Color(0xFFFFB347)
    val warmSoft = Color(0x1FFFFB347)
    val blue = Color(0xFF6391FF)
    val blueSoft = Color(0x1F6391FF)
    val purple = Color(0xFFA882FF)
    val purpleSoft = Color(0x1FA882FF)
    val amber = Color(0xFFFBBF24)

    val danger = Color(0xFFEF4444)
    val dangerSoft = Color(0x1AEF4444)
    val onAccent = Color(0xFF0A0A0C)
}

/** Soft (12% alpha) background lump for accent-coloured icon chips. */
fun Color.soft(): Color = this.copy(alpha = 0.12f)

/** Accent color choices offered by the Theming screen. */
enum class AccentColor(val displayName: String, val color: Color) {
    Teal("Teal", Color(0xFF3DD6C8)),
    Blue("Blue", Color(0xFF4A9EFF)),
    Purple("Purple", Color(0xFFA855F7)),
    Pink("Pink", Color(0xFFEC4899)),
    Orange("Orange", Color(0xFFF97316)),
    Green("Green", Color(0xFF22C55E));

    companion object {
        fun fromName(name: String?): AccentColor =
            entries.firstOrNull { it.displayName.equals(name, ignoreCase = true) } ?: Teal
    }
}

/** A complete color palette for one theme preset, both modes. */
data class VeyraPalette(
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val surface3: Color,
    val fg: Color,
    val muted: Color,
    val border: Color,
) {
    val accentSoft: AccentColor? = null
}

/** Theme presets from the Theming screen. */
enum class ThemePreset(
    val id: String,
    val displayName: String,
    val description: String,
    val preview: List<Color>,
) {
    Midnight(
        "midnight",
        "Midnight",
        "Dark premium interface",
        listOf(Color(0xFF1A1A2E), Color(0xFF16213E), Color(0xFF0F3460)),
    ),
    Aurora(
        "aurora",
        "Aurora",
        "Soft dynamic gradients",
        listOf(Color(0xFF667EEA), Color(0xFF764BA2)),
    ),
    Mono(
        "mono",
        "Mono",
        "Minimal black & white",
        listOf(Color(0xFF1A1A1A), Color(0xFF4A4A4A)),
    ),
    Material(
        "material",
        "Material",
        "Android adaptive colors",
        listOf(Color(0xFF009688), Color(0xFF4CAF50)),
    ),
    Paper(
        "paper",
        "Paper",
        "Warm minimal interface",
        listOf(Color(0xFFF5F0E8), Color(0xFFE8DCC8)),
    ),
    Glass(
        "glass",
        "Glass",
        "Subtle translucent interface",
        listOf(Color(0x1AFFFFFF), Color(0x0DFFFFFF)),
    );

    fun palette(dark: Boolean): VeyraPalette = when (this) {
        Midnight -> if (dark) VeyraPalette(
            bg = VeyraColors.bg, surface = VeyraColors.surface, surface2 = VeyraColors.surface2,
            surface3 = VeyraColors.surface3, fg = VeyraColors.fg, muted = VeyraColors.muted,
            border = VeyraColors.border,
        ) else VeyraPalette(
            bg = Color(0xFFF1F0F8), surface = Color(0xFFFFFFFF), surface2 = Color(0xFFEDECF4),
            surface3 = Color(0xFFDDDCE6), fg = Color(0xFF14141B), muted = Color(0xFF6A6A78),
            border = Color(0xFFE2E1EA),
        )

        Aurora -> if (dark) VeyraPalette(
            Color(0xFF0D0B16), Color(0xFF171424), Color(0xFF221D35), Color(0xFF2D2747),
            Color(0xFFF0F0F2), Color(0xFF8A86A0), Color(0xFF332D4D),
        ) else VeyraPalette(
            Color(0xFFF4F1FB), Color(0xFFFFFFFF), Color(0xFFE9E4F5), Color(0xFFD7CEEE),
            Color(0xFF1A1630), Color(0xFF6C6690), Color(0xFFDDD4F0),
        )

        Mono -> if (dark) VeyraPalette(
            Color(0xFF0A0A0A), Color(0xFF141414), Color(0xFF1E1E1E), Color(0xFF2A2A2A),
            Color(0xFFF2F2F2), Color(0xFF808080), Color(0xFF262626),
        ) else VeyraPalette(
            Color(0xFFF4F4F4), Color(0xFFFFFFFF), Color(0xFFEAEAEA), Color(0xFFD9D9D9),
            Color(0xFF111111), Color(0xFF707070), Color(0xFFE0E0E0),
        )

        Material -> if (dark) VeyraPalette(
            Color(0xFF0E1311), Color(0xFF121B17), Color(0xFF1A2621), Color(0xFF23322B),
            Color(0xFFF0F0F2), Color(0xFF7E948B), Color(0xFF2A3B33),
        ) else VeyraPalette(
            Color(0xFFF2F8F5), Color(0xFFFFFFFF), Color(0xFFE4EEE9), Color(0xFFD3E2DA),
            Color(0xFF10251B), Color(0xFF5F756B), Color(0xFFD3E2DA),
        )

        Paper -> if (dark) VeyraPalette(
            Color(0xFF15120C), Color(0xFF1E1A12), Color(0xFF292419), Color(0xFF35301F),
            Color(0xFFF2EEE4), Color(0xFF9A917E), Color(0xFF36301F),
        ) else VeyraPalette(
            Color(0xFFF5F0E8), Color(0xFFFFFCF6), Color(0xFFECE4D6), Color(0xFFDDD2BE),
            Color(0xFF241F16), Color(0xFF7C7362), Color(0xFFE0D6C4),
        )

        Glass -> if (dark) VeyraPalette(
            Color(0xFF07080A), Color(0xE6141418), Color(0xCC1C1C22), Color(0xB3242428),
            Color(0xFFF0F0F2), Color(0xFF7A7A82), Color(0xFF2A2A30),
        ) else VeyraPalette(
            Color(0xFFE9ECEF), Color(0xE6FFFFFF), Color(0xCCF1F3F5), Color(0xB3E2E5E8),
            Color(0xFF14161A), Color(0xFF666B74), Color(0xFFD2D6DC),
        )
    }

    companion object {
        fun fromId(id: String?): ThemePreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: Midnight
    }
}