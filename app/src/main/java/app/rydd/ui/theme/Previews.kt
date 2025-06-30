package app.rydd.ui.theme

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
annotation class ThemePreviews

// Draws on the app's own canvas, or dark previews would show light text on white.
@Composable
fun PreviewSurface(content: @Composable () -> Unit) {
    RyddTheme {
        Box(Modifier.background(Rydd.colors.canvas)) {
            content()
        }
    }
}
