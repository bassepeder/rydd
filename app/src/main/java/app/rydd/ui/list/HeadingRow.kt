package app.rydd.ui.list

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.rydd.R
import app.rydd.data.Heading
import app.rydd.ui.components.InlineField
import app.rydd.ui.components.Menu
import app.rydd.ui.components.MenuItem
import app.rydd.ui.components.RyddIcons
import app.rydd.ui.components.Text
import app.rydd.ui.theme.PreviewSurface
import app.rydd.ui.theme.Rydd
import app.rydd.ui.theme.ThemePreviews

@Composable
fun HeadingRow(
    heading: Heading,
    autoFocus: Boolean,
    onTitle: (String) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    onFocused: () -> Unit = {},
    onLeftEmpty: () -> Unit = {},
) {
    var menu by remember { mutableStateOf(false) }
    Column(modifier.fillMaxWidth().padding(start = 20.dp, end = 6.dp, top = 22.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            InlineField(
                value = heading.title,
                onValueChange = onTitle,
                placeholder = stringResource(R.string.heading_untitled),
                style = Rydd.type.section,
                color = Rydd.colors.accent,
                autoFocus = autoFocus,
                onFocused = onFocused,
                onBlur = { if (it.isBlank()) onLeftEmpty() },
                modifier = Modifier.weight(1f),
            )
            Box {
                BarButton(RyddIcons.More, stringResource(R.string.a11y_more), onClick = { menu = true })
                Menu(
                    expanded = menu,
                    onDismiss = { menu = false },
                    offset = IntOffset(0, 110),
                    origin = TransformOrigin(1f, 0f),
                    items = listOf(
                        MenuItem(stringResource(R.string.action_delete_heading), RyddIcons.Trash, destructive = true, onClick = onDelete),
                    ),
                )
            }
        }
        Spacer(Modifier.fillMaxWidth().padding(end = 14.dp).height(1.dp).background(Rydd.colors.accent.copy(alpha = 0.35f)))
    }
}

@Composable
fun HeadingGap(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 10.dp)) {
        Text(stringResource(R.string.heading_untitled), style = Rydd.type.section, color = Rydd.colors.accent.copy(alpha = 0.6f))
        Spacer(Modifier.padding(top = 6.dp).fillMaxWidth().height(1.dp).background(Rydd.colors.accent.copy(alpha = 0.35f)))
    }
}

@ThemePreviews
@Composable
private fun HeadingRowPreview() {
    PreviewSurface {
        HeadingRow(
            heading = Heading(id = 1, projectId = 1, title = "Materials"),
            autoFocus = false,
            onTitle = {},
            onDelete = {},
        )
    }
}
