package fenrir.build.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColors = lightColorScheme(
    primary = LightFenrirPalette.accent,
    onPrimary = LightFenrirPalette.ink,
    primaryContainer = LightFenrirPalette.accentSoft,
    onPrimaryContainer = LightFenrirPalette.ink,
    secondary = LightFenrirPalette.surfaceSoft,
    onSecondary = LightFenrirPalette.ink,
    secondaryContainer = LightFenrirPalette.highlight,
    onSecondaryContainer = LightFenrirPalette.ink,
    background = LightFenrirPalette.page,
    onBackground = LightFenrirPalette.ink,
    surface = LightFenrirPalette.surface,
    onSurface = LightFenrirPalette.ink,
    surfaceVariant = LightFenrirPalette.surfaceSoft,
    onSurfaceVariant = LightFenrirPalette.inkMuted,
    outline = LightFenrirPalette.line,
    outlineVariant = LightFenrirPalette.lineSubtle,
    error = LightFenrirPalette.danger,
    onError = Color(0xFFFFF9EF),
)

private val DarkColors = darkColorScheme(
    primary = DarkFenrirPalette.accent,
    onPrimary = Color(0xFF171513),
    primaryContainer = DarkFenrirPalette.accentSoft,
    onPrimaryContainer = DarkFenrirPalette.ink,
    secondary = DarkFenrirPalette.surfaceSoft,
    onSecondary = DarkFenrirPalette.ink,
    secondaryContainer = DarkFenrirPalette.highlight,
    onSecondaryContainer = Color(0xFF171513),
    background = DarkFenrirPalette.page,
    onBackground = DarkFenrirPalette.ink,
    surface = DarkFenrirPalette.surface,
    onSurface = DarkFenrirPalette.ink,
    surfaceVariant = DarkFenrirPalette.surfaceSoft,
    onSurfaceVariant = DarkFenrirPalette.inkMuted,
    outline = DarkFenrirPalette.line,
    outlineVariant = DarkFenrirPalette.lineSubtle,
    error = DarkFenrirPalette.danger,
    onError = Color(0xFF171513),
)

object FenrirTheme {
    val palette: FenrirPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalFenrirPalette.current
}

@Composable
fun FenrirStudyTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) DarkFenrirPalette else LightFenrirPalette
    val colorScheme = if (darkTheme) DarkColors else LightColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    CompositionLocalProvider(LocalFenrirPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FenrirTypography,
            content = content,
        )
    }
}
