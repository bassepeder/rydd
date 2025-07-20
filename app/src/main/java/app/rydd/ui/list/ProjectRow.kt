package app.rydd.ui.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.rydd.R
import app.rydd.data.Project
import app.rydd.ui.components.ProgressPie
import app.rydd.ui.components.Text
import app.rydd.ui.theme.PreviewSurface
import app.rydd.ui.theme.Rydd
import app.rydd.ui.theme.ThemePreviews

@Composable
fun ProjectRow(project: Project, progress: Float, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProgressPie(progress, size = 20.dp)
        Spacer(Modifier.width(14.dp))
        Text(
            project.title.ifEmpty { stringResource(R.string.project_untitled) },
            style = Rydd.type.bodyStrong,
            color = if (project.title.isEmpty()) Rydd.colors.inkTertiary else Rydd.colors.ink,
            maxLines = 1,
        )
    }
}

@ThemePreviews
@Composable
private fun ProjectRowPreview() {
    PreviewSurface {
        Column {
            ProjectRow(
                project = Project(id = 1, title = "Garden shed"),
                progress = 0.6f,
                onClick = {},
            )
            ProjectRow(
                project = Project(id = 2, title = "Learn Spanish"),
                progress = 0f,
                onClick = {},
            )
        }
    }
}
