package app.rydd.ui.list

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.rydd.R
import app.rydd.data.Entry
import app.rydd.data.Lists
import app.rydd.data.SectionHeader
import app.rydd.data.Snapshot
import app.rydd.data.Store
import app.rydd.ui.AppState
import app.rydd.ui.components.Icon
import app.rydd.ui.components.Menu
import app.rydd.ui.components.MenuItem
import app.rydd.ui.components.PlusButton
import app.rydd.ui.components.RyddIcons
import app.rydd.ui.components.Text
import app.rydd.ui.nav.Screen
import app.rydd.ui.theme.PreviewSurface
import app.rydd.ui.theme.Rydd
import app.rydd.ui.theme.ThemePreviews
import kotlinx.coroutines.launch

@Composable
fun ListScreen(screen: Screen, store: Store, app: AppState, open: (Screen) -> Unit, onBack: () -> Unit) {
    val spec = remember(screen) { specFor(screen) }
    val snapshot by store.snapshot.collectAsStateWithLifecycle()
    val today by store.today.collectAsStateWithLifecycle()
    val s = snapshot ?: Snapshot.Empty
    val project = (screen as? Screen.Project)?.let { s.projectsById[it.id] }
    val area = (screen as? Screen.Area)?.let { s.areasById[it.id] }

    // Completed or deleted while open.
    if (snapshot != null && ((screen is Screen.Project && project == null) || (screen is Screen.Area && area == null))) {
        LaunchedEffect(Unit) { onBack() }
    }

    val sections = when (screen) {
        Screen.Inbox -> Lists.inbox(s)
        Screen.Today -> Lists.today(s, today)
        Screen.Upcoming -> Lists.upcoming(s, today)
        Screen.Anytime -> Lists.anytime(s, today)
        Screen.Someday -> Lists.someday(s)
        Screen.Logbook -> Lists.logbook(s)
        is Screen.Project -> Lists.project(s, screen.id)
        is Screen.Area -> Lists.area(s, screen.id)
        Screen.Home -> emptyList()
    }
    val visibleIds = sections.flatMap { section -> section.tasks.map { it.id } }
    val title = spec.title?.let { stringResource(it) }
        ?: project?.title?.ifEmpty { stringResource(R.string.project_untitled) }
        ?: area?.title?.ifEmpty { stringResource(R.string.area_untitled) }
        ?: ""

    var editing by rememberSaveable { mutableStateOf<Long?>(null) }
    var menu by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    val listState = rememberLazyListState()
    val collapsed by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 40 }
    }

    LaunchedEffect(app.pendingOpen, visibleIds) {
        val id = app.pendingOpen ?: return@LaunchedEffect
        if (id in visibleIds) {
            editing = id
            app.pendingOpen = null
        }
    }

    fun stopEditing() {
        val id = editing ?: return
        editing = null
        focus.clearFocus()
        store.deleteIfBlank(id)
    }

    val currentEditing by rememberUpdatedState(editing)
    DisposableEffect(Unit) {
        onDispose { currentEditing?.let(store::deleteIfBlank) }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Rydd.colors.canvas)
            .imePadding(),
    ) {
        val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + TopBarHeight
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = top, bottom = 140.dp),
        ) {
            item(key = "header") {
                when {
                    project != null -> ProjectHeader(
                        project = project,
                        progress = s.progress[project.id]?.fraction ?: 0f,
                        onTitle = { t -> store.editProject(project.id) { it.copy(title = t) } },
                        onNotes = { n -> store.editProject(project.id) { it.copy(notes = n) } },
                        onComplete = { store.completeProject(project.id) },
                    )
                    area != null -> AreaHeader(area, onTitle = { t -> store.editArea(area.id) { it.copy(title = t) } })
                    else -> ListHeader(title, spec.icon, spec.tint())
                }
            }
            for (section in sections) {
                section.header?.let { header ->
                    item(key = "h-${section.key}") {
                        SectionHeaderRow(
                            header = header,
                            today = today,
                            modifier = Modifier.animateItem(),
                            onClick = when (header) {
                                is SectionHeader.ProjectGroup -> ({ open(Screen.Project(header.project.id)) })
                                is SectionHeader.AreaGroup -> ({ open(Screen.Area(header.area.id)) })
                                else -> null
                            },
                        )
                    }
                }
                items(section.entries, key = { it.key }) { entry ->
                    when (entry) {
                        is Entry.TaskEntry -> TaskRow(
                            task = entry.task,
                            subtitle = entry.subtitle,
                            editing = editing == entry.task.id,
                            dashed = spec.dashed,
                            onToggle = { store.setCompleted(entry.task.id, it) },
                            onClick = {
                                stopEditing()
                                editing = entry.task.id
                            },
                            onRename = { store.rename(entry.task.id, it) },
                            onDoneEditing = ::stopEditing,
                            modifier = Modifier.animateItem(),
                        )
                        is Entry.ProjectEntry -> ProjectRow(
                            project = entry.project,
                            progress = entry.progress,
                            onClick = { open(Screen.Project(entry.project.id)) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
            if (sections.all { it.entries.isEmpty() }) {
                item(key = "empty") { EmptyState(spec, Modifier.animateItem()) }
            }
        }
        TopBar(title, collapsed, onBack = onBack) {
            val items = when {
                project != null -> listOf(
                    MenuItem(stringResource(R.string.action_complete_project), RyddIcons.Logbook) {
                        store.completeProject(project.id)
                    },
                    MenuItem(stringResource(R.string.action_delete_project), RyddIcons.Trash, destructive = true) {
                        store.deleteProject(project.id)
                    },
                )
                area != null -> listOf(
                    MenuItem(stringResource(R.string.action_delete_area), RyddIcons.Trash, destructive = true) {
                        store.deleteArea(area.id)
                    },
                )
                else -> emptyList()
            }
            if (items.isNotEmpty()) {
                Box(Modifier.align(Alignment.CenterEnd).padding(end = 6.dp)) {
                    BarButton(RyddIcons.More, onClick = { menu = true })
                    Menu(menu, onDismiss = { menu = false }, items = items, offset = IntOffset(0, 120))
                }
            }
        }
        val newTask = spec.newTask
        if (newTask != null) {
            PlusButton(
                onClick = {
                    stopEditing()
                    scope.launch { app.pendingOpen = store.add(newTask(today)) }
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(20.dp),
            )
        }
    }
}

@Composable
private fun EmptyState(spec: ListSpec, modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(top = 120.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(spec.icon, tint = Rydd.colors.separator, size = 64.dp)
        Text(
            stringResource(spec.empty),
            style = Rydd.type.secondary,
            color = Rydd.colors.inkTertiary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 14.dp),
        )
    }
}

@ThemePreviews
@Composable
private fun EmptyStatePreview() {
    PreviewSurface {
        EmptyState(spec = specFor(Screen.Today), modifier = Modifier.padding(vertical = 48.dp))
    }
}
