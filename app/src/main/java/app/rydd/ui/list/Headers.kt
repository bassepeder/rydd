package app.rydd.ui.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.rydd.R
import app.rydd.data.Area
import app.rydd.data.Project
import app.rydd.ui.components.Icon
import app.rydd.ui.components.InlineField
import app.rydd.ui.components.ProgressPie
import app.rydd.ui.components.RyddIcons
import app.rydd.ui.theme.PreviewSurface
import app.rydd.ui.theme.Rydd
import app.rydd.ui.theme.ThemePreviews

@Composable
fun ProjectHeader(
    project: Project,
    progress: Float,
    onTitle: (String) -> Unit,
    onNotes: (String) -> Unit,
    onComplete: () -> Unit,
    finishing: Boolean = false,
) {
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 10.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            ProgressPie(
                if (finishing) 1f else progress,
                size = 26.dp,
                modifier = Modifier.padding(top = 4.dp).clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onComplete,
                ),
            )
            Spacer(Modifier.width(12.dp))
            InlineField(
                value = project.title,
                onValueChange = onTitle,
                placeholder = stringResource(R.string.project_untitled),
                style = Rydd.type.largeTitle,
                autoFocus = project.title.isEmpty(),
                wrap = true,
                modifier = Modifier.weight(1f),
            )
        }
        InlineField(
            value = project.notes,
            onValueChange = onNotes,
            placeholder = stringResource(R.string.notes_placeholder),
            style = Rydd.type.notes,
            color = Rydd.colors.inkSecondary,
            singleLine = false,
            modifier = Modifier.fillMaxWidth().padding(start = 38.dp, top = 10.dp),
        )
    }
}

@Composable
fun AreaHeader(area: Area, onTitle: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 14.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(RyddIcons.Area, tint = Rydd.colors.inkSecondary, size = 28.dp, modifier = Modifier.padding(top = 3.dp))
        Spacer(Modifier.width(10.dp))
        InlineField(
            value = area.title,
            onValueChange = onTitle,
            placeholder = stringResource(R.string.area_untitled),
            style = Rydd.type.largeTitle,
            autoFocus = area.title.isEmpty(),
            wrap = true,
            modifier = Modifier.weight(1f),
        )
    }
}

@ThemePreviews
@Composable
private fun HeadersPreview() {
    PreviewSurface {
        Column {
            ProjectHeader(
                project = Project(id = 1, title = "Garden shed", notes = "Before the autumn rain"),
                progress = 0.4f,
                onTitle = {},
                onNotes = {},
                onComplete = {},
            )
            AreaHeader(area = Area(id = 1, title = "Home"), onTitle = {})
        }
    }
}
