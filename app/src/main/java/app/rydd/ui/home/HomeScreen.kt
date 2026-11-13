package app.rydd.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.rydd.R
import app.rydd.data.Area
import app.rydd.data.Lists
import app.rydd.data.Progress
import app.rydd.data.Project
import app.rydd.data.Snapshot
import app.rydd.data.Store
import app.rydd.data.Task
import app.rydd.ui.AppState
import app.rydd.ui.Shortcut
import app.rydd.ui.components.Icon
import app.rydd.ui.components.Menu
import app.rydd.ui.components.MenuItem
import app.rydd.ui.components.PlusButton
import app.rydd.ui.components.ProgressPie
import app.rydd.ui.components.PullIndicator
import app.rydd.ui.components.RyddIcons
import app.rydd.ui.components.Text
import app.rydd.ui.components.rememberPullToSearch
import app.rydd.ui.list.MaxListWidth
import app.rydd.ui.nav.Screen
import app.rydd.ui.theme.PreviewSurface
import app.rydd.ui.theme.Rydd
import app.rydd.ui.theme.ThemePreviews
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(store: Store, app: AppState, open: (Screen) -> Unit) {
    val snapshot by store.snapshot.collectAsStateWithLifecycle()
    val today by store.today.collectAsStateWithLifecycle()
    val s = snapshot ?: Snapshot.Empty
    val colors = Rydd.colors
    val scope = rememberCoroutineScope()
    var menu by remember { mutableStateOf(false) }
    val projects = s.projects.filter { it.isActive(today) }
    val settingsLabel = stringResource(R.string.settings_title)
    DisposableEffect(app) {
        val handler: (Shortcut) -> Unit = { shortcut ->
            if (shortcut == Shortcut.New) {
                scope.launch {
                    app.pendingOpen = store.add(Task())
                    open(Screen.Inbox)
                }
            }
        }
        app.onShortcut = handler
        onDispose { if (app.onShortcut === handler) app.onShortcut = null }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
        val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val pull = rememberPullToSearch { app.quickFind = true }
        PullIndicator(pull, Modifier.align(Alignment.TopCenter).padding(top = top + 8.dp))
        LazyColumn(
            modifier = Modifier
                .fillMaxHeight()
                .widthIn(max = MaxListWidth)
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .nestedScroll(pull)
                .graphicsLayer { translationY = pull.pull },
            contentPadding = PaddingValues(top = top + 12.dp, bottom = 140.dp),
        ) {
            item {
                Row(
                    Modifier
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.sunken)
                        .clickable { app.quickFind = true }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(RyddIcons.Search, tint = colors.inkTertiary, size = 18.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.search_placeholder), color = colors.inkTertiary)
                }
            }
            item { Spacer(Modifier.height(14.dp)) }
            item {
                val count = Lists.inbox(s).sumOf { it.entries.size }
                HomeRow(stringResource(R.string.list_inbox), RyddIcons.Inbox, colors.accent, count) { open(Screen.Inbox) }
            }
            item { Spacer(Modifier.height(18.dp)) }
            item {
                val tasks = Lists.today(s, today).flatMap { it.tasks }
                val due = tasks.count { task -> task.deadline?.let { it <= today } == true }
                HomeRow(stringResource(R.string.list_today), RyddIcons.Today, colors.today, tasks.size, due = due) {
                    open(Screen.Today)
                }
            }
            item { HomeRow(stringResource(R.string.list_upcoming), RyddIcons.Upcoming, colors.upcoming) { open(Screen.Upcoming) } }
            item { HomeRow(stringResource(R.string.list_anytime), RyddIcons.Anytime, colors.anytime) { open(Screen.Anytime) } }
            item { HomeRow(stringResource(R.string.list_someday), RyddIcons.Someday, colors.someday) { open(Screen.Someday) } }
            item { Spacer(Modifier.height(18.dp)) }
            item { HomeRow(stringResource(R.string.list_logbook), RyddIcons.Logbook, colors.logbook) { open(Screen.Logbook) } }
            item { HomeRow(stringResource(R.string.list_trash), RyddIcons.Trash, colors.trash) { open(Screen.Trash) } }

            val loose = projects.filter { it.areaId == null }
            if (loose.isNotEmpty()) item(key = "loose-gap") { Spacer(Modifier.height(18.dp)) }
            items(loose, key = { "p${it.id}" }) { ProjectHomeRow(it, s, Modifier.animateItem(), open) }
            for (area in s.areas) {
                item(key = "a${area.id}") {
                    Column {
                        Spacer(Modifier.height(18.dp))
                        HomeRow(
                            area.title.ifEmpty { stringResource(R.string.area_untitled) },
                            RyddIcons.Area,
                            colors.inkSecondary,
                            bold = true,
                            trailing = {
                                val inArea = projects.count { it.areaId == area.id }
                                if (inArea > 0) {
                                    val turn by animateFloatAsState(if (area.collapsed) 0f else 90f, spring(dampingRatio = 0.8f, stiffness = 600f))
                                    Box(
                                        Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .clickable(onClickLabel = stringResource(if (area.collapsed) R.string.a11y_expand else R.string.a11y_collapse)) {
                                                store.editArea(area.id) { it.copy(collapsed = !it.collapsed) }
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (area.collapsed) Text(inArea.toString(), style = Rydd.type.secondary, color = colors.inkTertiary, modifier = Modifier.padding(end = 26.dp))
                                        Icon(RyddIcons.Chevron, tint = colors.inkTertiary, size = 16.dp, modifier = Modifier.rotate(turn))
                                    }
                                }
                            },
                        ) { open(Screen.Area(area.id)) }
                    }
                }
                if (!area.collapsed) {
                    items(projects.filter { it.areaId == area.id }, key = { "p${it.id}" }) {
                        ProjectHomeRow(it, s, Modifier.animateItem(), open)
                    }
                }
            }
        }
        // Rows fade out under the buttons instead of running into the settings icon.
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(130.dp)
                .drawBehind {
                    drawRect(Brush.verticalGradient(0f to colors.canvas.copy(alpha = 0f), 0.55f to colors.canvas))
                    drawRect(colors.canvas, topLeft = Offset(0f, size.height), size = Size(size.width, 200.dp.toPx()))
                },
        )
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .navigationBarsPadding()
                .padding(start = 14.dp, bottom = 26.dp)
                .size(44.dp)
                .clip(CircleShape)
                .clickable(onClickLabel = stringResource(R.string.settings_title)) { open(Screen.Settings) }
                .semantics { contentDescription = settingsLabel },
            contentAlignment = Alignment.Center,
        ) {
            Icon(RyddIcons.Settings, tint = colors.inkSecondary, size = 22.dp)
        }
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(20.dp),
        ) {
            PlusButton(onClick = { menu = true })
            Menu(
                expanded = menu,
                onDismiss = { menu = false },
                alignment = Alignment.BottomEnd,
                offset = IntOffset(0, -180),
                origin = TransformOrigin(1f, 1f),
                items = listOf(
                    MenuItem(stringResource(R.string.action_new_task), RyddIcons.Inbox) {
                        scope.launch {
                            app.pendingOpen = store.add(Task())
                            open(Screen.Inbox)
                        }
                    },
                    MenuItem(stringResource(R.string.action_new_project), RyddIcons.Project) {
                        scope.launch { open(Screen.Project(store.addProject(areaId = null))) }
                    },
                    MenuItem(stringResource(R.string.action_new_area), RyddIcons.Area) {
                        scope.launch { open(Screen.Area(store.addArea())) }
                    },
                ),
            )
        }
    }
}

@Composable
private fun ProjectHomeRow(project: Project, s: Snapshot, modifier: Modifier, open: (Screen) -> Unit) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clickable { open(Screen.Project(project.id)) }
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(22.dp), contentAlignment = Alignment.Center) {
            ProgressPie(s.progress[project.id]?.fraction ?: 0f, size = 17.dp, color = Rydd.colors.inkSecondary)
        }
        Spacer(Modifier.width(14.dp))
        Text(
            project.title.ifEmpty { stringResource(R.string.project_untitled) },
            color = if (project.title.isEmpty()) Rydd.colors.inkTertiary else Rydd.colors.ink,
            maxLines = 1,
        )
    }
}

@Composable
private fun HomeRow(
    title: String,
    icon: ImageVector,
    tint: Color,
    count: Int = 0,
    bold: Boolean = false,
    due: Int = 0,
    trailing: @Composable () -> Unit = {},
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, tint = tint, size = 22.dp)
        Spacer(Modifier.width(14.dp))
        Text(
            title,
            style = if (bold) Rydd.type.section.copy(fontSize = Rydd.type.bodyStrong.fontSize) else Rydd.type.bodyStrong,
            modifier = Modifier.weight(1f),
            maxLines = 1,
        )
        if (due > 0) {
            Text(
                due.toString(),
                style = Rydd.type.caption,
                color = Rydd.colors.onAccent,
                modifier = Modifier
                    .padding(end = 8.dp)
                    .background(Rydd.colors.deadline, RoundedCornerShape(50))
                    .padding(horizontal = 7.dp, vertical = 1.dp),
            )
        }
        if (count > 0) Text(count.toString(), style = Rydd.type.secondary, color = Rydd.colors.inkTertiary)
        trailing()
    }
}

@ThemePreviews
@Composable
private fun HomeScreenPreview() {
    val project = Project(id = 1, title = "Garden shed", areaId = 1)
    val snapshot = Snapshot(
        tasks = emptyList(),
        projects = listOf(project),
        areas = listOf(Area(id = 1, title = "Home")),
        progress = mapOf(1L to Progress(1L, 5, 2)),
    )
    PreviewSurface {
        Column(Modifier.padding(vertical = 12.dp)) {
            HomeRow(
                title = stringResource(R.string.list_inbox),
                icon = RyddIcons.Inbox,
                tint = Rydd.colors.accent,
                count = 3,
                onClick = {},
            )
            Spacer(Modifier.height(18.dp))
            HomeRow(
                title = stringResource(R.string.list_today),
                icon = RyddIcons.Today,
                tint = Rydd.colors.today,
                count = 4,
                due = 1,
                onClick = {},
            )
            HomeRow(
                title = stringResource(R.string.list_upcoming),
                icon = RyddIcons.Upcoming,
                tint = Rydd.colors.upcoming,
                onClick = {},
            )
            HomeRow(
                title = stringResource(R.string.list_anytime),
                icon = RyddIcons.Anytime,
                tint = Rydd.colors.anytime,
                onClick = {},
            )
            HomeRow(
                title = stringResource(R.string.list_someday),
                icon = RyddIcons.Someday,
                tint = Rydd.colors.someday,
                onClick = {},
            )
            Spacer(Modifier.height(18.dp))
            HomeRow(
                title = stringResource(R.string.list_logbook),
                icon = RyddIcons.Logbook,
                tint = Rydd.colors.logbook,
                onClick = {},
            )
            Spacer(Modifier.height(18.dp))
            HomeRow(
                title = "Home",
                icon = RyddIcons.Area,
                tint = Rydd.colors.inkSecondary,
                bold = true,
                onClick = {},
            )
            ProjectHomeRow(project = project, s = snapshot, modifier = Modifier, open = {})
        }
    }
}
