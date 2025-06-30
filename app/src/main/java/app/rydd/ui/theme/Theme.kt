package app.rydd.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

val LocalRyddColors = staticCompositionLocalOf { LightColors }
val LocalRyddType = staticCompositionLocalOf { RyddType() }

object Rydd {
    val colors: RyddColors
        @Composable @ReadOnlyComposable get() = LocalRyddColors.current
    val type: RyddType
        @Composable @ReadOnlyComposable get() = LocalRyddType.current
}

@Composable
fun RyddTheme(
    dark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (dark) DarkColors else LightColors
    CompositionLocalProvider(
        LocalRyddColors provides colors,
        LocalRyddType provides RyddType(),
        LocalTextSelectionColors provides TextSelectionColors(
            handleColor = colors.accent,
            backgroundColor = colors.accent.copy(alpha = 0.25f),
        ),
        content = content,
    )
}
