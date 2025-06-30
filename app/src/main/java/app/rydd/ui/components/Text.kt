package app.rydd.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.rydd.ui.theme.PreviewSurface
import app.rydd.ui.theme.Rydd
import app.rydd.ui.theme.ThemePreviews

@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = Rydd.type.body,
    color: Color = Rydd.colors.ink,
    maxLines: Int = Int.MAX_VALUE,
    textAlign: TextAlign = TextAlign.Unspecified,
    textDecoration: TextDecoration? = null,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = style.merge(color = color, textAlign = textAlign, textDecoration = textDecoration),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

@ThemePreviews
@Composable
private fun TypeScalePreview() {
    PreviewSurface {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Today", style = Rydd.type.largeTitle)
            Text("Garden shed", style = Rydd.type.title)
            Text("Buy milk", style = Rydd.type.body)
            Text("Buy milk", style = Rydd.type.bodyStrong)
            Text("This Evening", style = Rydd.type.section)
            Text("Oat milk if they have it", style = Rydd.type.notes)
            Text("Home", style = Rydd.type.secondary, color = Rydd.colors.inkSecondary)
            Text("2 days left", style = Rydd.type.caption, color = Rydd.colors.inkSecondary)
            Text("14", style = Rydd.type.dayNumber)
        }
    }
}
