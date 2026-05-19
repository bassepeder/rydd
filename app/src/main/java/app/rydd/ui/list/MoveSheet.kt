package app.rydd.ui.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.rydd.R
import app.rydd.data.Area
import app.rydd.data.Destination
import app.rydd.data.Project
import app.rydd.data.Snapshot
import app.rydd.ui.components.Icon
import app.rydd.ui.components.ProgressPie
import app.rydd.ui.components.RyddIcons
import app.rydd.ui.components.Text
import app.rydd.ui.theme.PreviewSurface
import app.rydd.ui.theme.Rydd
import app.rydd.ui.theme.ThemePreviews

@Composable
fun MoveList(s: Snapshot, current: Destination?, onPick: (Destination) -> Unit) {
    val colors = Rydd.colors
    val loose = s.projects.filter { it.areaId == null }
    Text(
        stringResource(R.string.move_title),
        style = Rydd.type.title,
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        textAlign = TextAlign.Center,
    )
    LazyColumn(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
        item {
            MoveRow(current == Destination.Nowhere, onClick = { onPick(Destination.Nowhere) }) {
                Icon(RyddIcons.Close, tint = colors.inkTertiary, size = 20.dp)
                Label(stringResource(R.string.move_nowhere), colors.inkSecondary)
            }
        }
        item {
            MoveRow(current == Destination.Inbox, onClick = { onPick(Destination.Inbox) }) {
                Icon(RyddIcons.Inbox, tint = colors.accent, size = 20.dp)
                Label(stringResource(R.string.list_inbox))
            }
        }
        for (project in loose) {
            item(key = "p${project.id}") {
                MoveRow(current == Destination.Project(project.id), onClick = { onPick(Destination.Project(project.id)) }) {
                    ProgressPie(s.progress[project.id]?.fraction ?: 0f, size = 18.dp, color = colors.inkSecondary)
                    Label(project.title.ifEmpty { stringResource(R.string.project_untitled) })
                }
            }
            headings(s, project.id, current, indent = 44.dp, onPick)
        }
        for (area in s.areas) {
            item(key = "a${area.id}") {
                MoveRow(current == Destination.Area(area.id), onClick = { onPick(Destination.Area(area.id)) }) {
                    Icon(RyddIcons.Area, tint = colors.inkSecondary, size = 20.dp)
                    Label(area.title.ifEmpty { stringResource(R.string.area_untitled) }, bold = true)
                }
            }
            for (project in s.projects.filter { it.areaId == area.id }) {
                item(key = "p${project.id}") {
                    MoveRow(current == Destination.Project(project.id), indent = 44.dp, onClick = { onPick(Destination.Project(project.id)) }) {
                        ProgressPie(s.progress[project.id]?.fraction ?: 0f, size = 18.dp, color = colors.inkSecondary)
                        Label(project.title.ifEmpty { stringResource(R.string.project_untitled) })
                    }
                }
                headings(s, project.id, current, indent = 70.dp, onPick)
            }
        }
    }
}

private fun LazyListScope.headings(s: Snapshot, projectId: Long, current: Destination?, indent: Dp, onPick: (Destination) -> Unit) {
    items(s.headingsByProject[projectId].orEmpty(), key = { "h${it.id}" }) { heading ->
        val destination = Destination.Project(projectId, heading.id)
        MoveRow(current == destination, indent = indent, onClick = { onPick(destination) }) {
            Icon(RyddIcons.Heading, tint = Rydd.colors.accent, size = 18.dp)
            Label(heading.title.ifEmpty { stringResource(R.string.heading_untitled) }, Rydd.colors.inkSecondary)
        }
    }
}

@Composable
private fun MoveRow(selected: Boolean, onClick: () -> Unit, indent: Dp = 20.dp, content: @Composable () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(start = indent, end = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        content()
        Spacer(Modifier.weight(1f))
        if (selected) Icon(RyddIcons.Check, tint = Rydd.colors.accent, size = 20.dp)
    }
}

@Composable
private fun Label(text: String, color: Color = Rydd.colors.ink, bold: Boolean = false) {
    Box(Modifier.padding(start = 14.dp)) {
        Text(text, style = if (bold) Rydd.type.bodyStrong else Rydd.type.body, color = color, maxLines = 1)
    }
}

@Composable
fun AreaList(s: Snapshot, current: Long?, onPick: (Long?) -> Unit) {
    val colors = Rydd.colors
    Text(
        stringResource(R.string.move_title),
        style = Rydd.type.title,
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        textAlign = TextAlign.Center,
    )
    LazyColumn(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
        item {
            MoveRow(current == null, onClick = { onPick(null) }) {
                Icon(RyddIcons.Close, tint = colors.inkTertiary, size = 20.dp)
                Label(stringResource(R.string.move_no_area), colors.inkSecondary)
            }
        }
        items(s.areas, key = { "a${it.id}" }) { area ->
            MoveRow(current == area.id, onClick = { onPick(area.id) }) {
                Icon(RyddIcons.Area, tint = colors.inkSecondary, size = 20.dp)
                Label(area.title.ifEmpty { stringResource(R.string.area_untitled) }, bold = true)
            }
        }
    }
}

@ThemePreviews
@Composable
private fun MoveListPreview() {
    val areas = listOf(Area(id = 1, title = "Home"), Area(id = 2, title = "Work"))
    val projects = listOf(
        Project(id = 1, title = "Garden shed", areaId = 1),
        Project(id = 2, title = "Learn Spanish"),
        Project(id = 3, title = "Quarterly report", areaId = 2),
    )
    val snapshot = Snapshot(tasks = emptyList(), projects = projects, areas = areas, progress = emptyMap())
    PreviewSurface {
        Column {
            MoveList(s = snapshot, current = Destination.Inbox, onPick = {})
            AreaList(s = snapshot, current = 1L, onPick = {})
        }
    }
}
