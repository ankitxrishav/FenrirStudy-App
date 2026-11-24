package fenrir.build.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class FenrirPalette(
    val page: Color,
    val surface: Color,
    val surfaceSoft: Color,
    val surfaceMuted: Color,
    val ink: Color,
    val inkMuted: Color,
    val line: Color,
    val lineSubtle: Color,
    val accent: Color,
    val accentSoft: Color,
    val highlight: Color,
    val success: Color,
    val danger: Color,
    val isDark: Boolean,
)

val LightFenrirPalette = FenrirPalette(
    page = Color(0xFFE9DFD0),
    surface = Color(0xFFFFF9EF),
    surfaceSoft = Color(0xFFF2E8D8),
    surfaceMuted = Color(0xFFE8DDCC),
    ink = Color(0xFF171513),
    inkMuted = Color(0xFF625B52),
    line = Color(0xFF24201B),
    lineSubtle = Color(0x2924201B),
    accent = Color(0xFFF36B32),
    accentSoft = Color(0xFFF9D8C1),
    highlight = Color(0xFFF1EE91),
    success = Color(0xFF56745D),
    danger = Color(0xFFB94736),
    isDark = false,
)

val DarkFenrirPalette = FenrirPalette(
    page = Color(0xFF12100E),
    surface = Color(0xFF1A1714),
    surfaceSoft = Color(0xFF231F1B),
    surfaceMuted = Color(0xFF2C2722),
    ink = Color(0xFFF2ECE1),
    inkMuted = Color(0xFFA49B8F),
    line = Color(0xFF3E372F),
    lineSubtle = Color(0x24F2ECE1),
    accent = Color(0xFFF36B32),
    accentSoft = Color(0xFF3D2317),
    highlight = Color(0xFFDFD874),
    success = Color(0xFF71977A),
    danger = Color(0xFFD66452),
    isDark = true,
)

val LocalFenrirPalette = staticCompositionLocalOf { LightFenrirPalette }

fun parseHexColor(hex: String?, fallback: Color = Color(0xFFF36B32)): Color {
    if (hex.isNullOrBlank()) return fallback
    return try {
        val cleaned = hex.trim().removePrefix("#")
        val value = cleaned.toLong(16)
        when (cleaned.length) {
            6 -> Color(0xFF000000 or value)
            8 -> Color(value)
            else -> fallback
        }
    } catch (_: Exception) {
        fallback
    }
}
