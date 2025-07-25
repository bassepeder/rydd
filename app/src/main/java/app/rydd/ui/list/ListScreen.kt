package app.rydd.ui.list

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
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
import kotlinx.coroutines.delay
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

    var openId by rememberSaveable { mutableStateOf<Long?>(null) }
    val dim by animateFloatAsState(if (openId != null) 1f else 0f, tween(260))
    // No placement animation while the card moves, or the rows below lag behind and slide over it.
    var cardMoving by remember { mutableStateOf(false) }
    LaunchedEffect(openId) {
        cardMoving = true
        delay(700)
        cardMoving = false
    }
    val placement = if (cardMoving) null else spring(stiffness = Spring.StiffnessMediumLow, visibilityThreshold = IntOffset.VisibilityThreshold)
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
            openId = id
            app.pendingOpen = null
        }
    }

    fun close() {
        val id = openId ?: return
        openId = null
        focus.clearFocus()
        store.deleteIfBlank(id)
    }

    val currentOpen by rememberUpdatedState(openId)
    DisposableEffect(Unit) {
        onDispose { currentOpen?.let(store::deleteIfBlank) }
    }
    BackHandler(enabled = openId != null) { close() }

    val colors = Rydd.colors
    Box(
        Modifier
            .fillMaxSize()
            .drawBehind { drawRect(lerp(colors.canvas, colors.sunken, dim)) }
            .imePadding(),
    ) {
        val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + TopBarHeight
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = top, bottom = 140.dp),
        ) {
            item(key = "header") {
                Box(Modifier.graphicsLayer { alpha = 1f - 0.62f * dim }.clickable(enabled = openId != null, indication = null, interactionSource = null) { close() }) {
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
            }
            for (section in sections) {
                section.header?.let { header ->
                    item(key = "h-${section.key}") {
                        SectionHeaderRow(
                            header = header,
                            today = today,
                            modifier = Modifier.animateItem(placementSpec = placement).graphicsLayer { alpha = 1f - 0.62f * dim },
                            onClick = when {
                                openId != null -> ::close
                                header is SectionHeader.ProjectGroup -> ({ open(Screen.Project(header.project.id)) })
                                header is SectionHeader.AreaGroup -> ({ open(Screen.Area(header.area.id)) })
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
                            open = openId == entry.task.id,
                            dimmed = if (openId == entry.task.id) 0f else dim,
                            dashed = spec.dashed,
                            onToggle = { store.setCompleted(entry.task.id, it) },
                            onClick = { if (openId != null) close() else openId = entry.task.id },
                            onTitle = { store.rename(entry.task.id, it) },
                            onNotes = { store.setNotes(entry.task.id, it) },
                            onClose = ::close,
                            modifier = Modifier.animateItem(placementSpec = placement),
                        )
                        is Entry.ProjectEntry -> ProjectRow(
                            project = entry.project,
                            progress = entry.progress,
                            onClick = { if (openId != null) close() else open(Screen.Project(entry.project.id)) },
                            modifier = Modifier.animateItem(placementSpec = placement).graphicsLayer { alpha = 1f - 0.62f * dim },
                        )
                    }
                }
            }
            if (sections.all { it.entries.isEmpty() }) {
                item(key = "empty") { EmptyState(spec, Modifier.animateItem(placementSpec = placement)) }
            }
            if (openId != null) {
                item(key = "dismiss") {
                    Spacer(
                        Modifier
                            .fillParentMaxHeight()
                            .fillMaxWidth()
                            .clickable(indication = null, interactionSource = null) { close() },
                    )
                }
            }
        }
        TopBar(title, collapsed, onBack = onBack, background = lerp(colors.canvas, colors.sunken, dim)) {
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
        AnimatedVisibility(
            visible = newTask != null && openId == null,
            enter = scaleIn(spring(dampingRatio = 0.6f, stiffness = 500f)) + fadeIn(),
            exit = scaleOut(tween(140), targetScale = 0.6f) + fadeOut(tween(140)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(20.dp),
        ) {
            PlusButton(onClick = { scope.launch { app.pendingOpen = store.add(newTask!!(today)) } })
        }
        val opened = openId?.let { id -> s.tasks.firstOrNull { it.id == id } }
        AnimatedVisibility(
            visible = opened != null,
            enter = slideInVertically(spring(dampingRatio = 0.9f, stiffness = 500f)) { it } + fadeIn(),
            exit = slideOutVertically(tween(160)) { it } + fadeOut(tween(160)),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            CardToolbar(
                onDelete = {
                    val id = openId ?: return@CardToolbar
                    openId = null
                    focus.clearFocus()
                    store.delete(id)
                },
                onDuplicate = { openId?.let(store::duplicate) },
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
