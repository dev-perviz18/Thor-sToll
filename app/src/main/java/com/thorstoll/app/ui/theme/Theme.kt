package com.thorstoll.app.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.thorstoll.app.i18n.Copy
import com.thorstoll.app.model.Accent
import com.thorstoll.app.model.ThemeMode

data class Palette(
    val dark: Boolean,
    val bgTop: Color,
    val bgBottom: Color,
    val ink: Color,
    val muted: Color,
    val glass: Color,
    val stroke: Color,
    val sheen: Color,
    val accent: Color,
    val accentInk: Color,
    val field: Color,
    val danger: Color,
    val ok: Color,
)

fun paletteOf(mode: ThemeMode, accent: Accent): Palette {
    val custom = mode == ThemeMode.Custom
    val dark = mode != ThemeMode.Light
    val goldDark = Color(0xFFC6A15A)
    val goldLight = Color(0xFFE4C27A)
    val chosen = if (custom) accent.color else if (dark) goldLight else goldDark
    return if (dark) {
        Palette(
            dark = true,
            bgTop = Color(0xFF12324C),
            bgBottom = Color(0xFF061018),
            ink = Color(0xFFF4F7FB),
            muted = Color(0xFFB7C6D4),
            glass = Color.White.copy(alpha = 0.08f),
            stroke = Color.White.copy(alpha = 0.22f),
            sheen = Color.White.copy(alpha = 0.16f),
            accent = chosen,
            accentInk = Color(0xFF1B1408),
            field = Color.White.copy(alpha = 0.06f),
            danger = Color(0xFFFFB4B4),
            ok = Color(0xFF9BE7C4),
        )
    } else {
        Palette(
            dark = false,
            bgTop = Color(0xFFF4FBFE),
            bgBottom = Color(0xFFC5DDEA),
            ink = Color(0xFF102033),
            muted = Color(0xFF3C5870),
            glass = Color.White.copy(alpha = 0.62f),
            stroke = Color(0xFF203850).copy(alpha = 0.14f),
            sheen = Color.White.copy(alpha = 0.55f),
            accent = chosen,
            accentInk = Color(0xFF1B1408),
            field = Color.White.copy(alpha = 0.55f),
            danger = Color(0xFF9C3040),
            ok = Color(0xFF1E7A52),
        )
    }
}

val LocalPalette = staticCompositionLocalOf<Palette> { error("palette") }
val LocalCopy = staticCompositionLocalOf<Copy> { error("copy") }
val LocalLite = staticCompositionLocalOf { false }
