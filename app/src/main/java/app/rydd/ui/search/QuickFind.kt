package app.rydd.ui.search

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.rydd.R
import app.rydd.data.Search
import app.rydd.data.Snapshot
import app.rydd.data.Store
import app.rydd.data.Task
import app.rydd.ui.components.Icon
import app.rydd.ui.components.ProgressPie
import app.rydd.ui.components.RyddIcons
import app.rydd.ui.components.Text
import app.rydd.ui.nav.Screen
import app.rydd.ui.theme.PreviewSurface
import app.rydd.ui.theme.Rydd
import app.rydd.ui.theme.ThemePreviews
import kotlinx.coroutines.flow.MutableStateFlow

private data class BuiltIn(val screen: Screen, val title: Int, val icon: ImageVector, val tint: @Composable () -> Color)

private val builtIns = listOf(
    BuiltIn(Screen.Inbox, R.string.list_inbox, RyddIcons.Inbox) { Rydd.colors.accent },
    BuiltIn(Screen.Today, R.string.list_today, RyddIcons.Today) { Rydd.colors.today },
    BuiltIn(Screen.Upcoming, R.string.list_upcoming, RyddIcons.Upcoming) { Rydd.colors.upcoming },
    BuiltIn(Screen.Anytime, R.string.list_anytime, RyddIcons.Anytime) { Rydd.colors.anytime },
    BuiltIn(Screen.Someday, R.string.list_someday, RyddIcons.Someday) { Rydd.colors.someday },
    BuiltIn(Screen.Logbook, R.string.list_logbook, RyddIcons.Logbook) { Rydd.colors.logbook },
    BuiltIn(Screen.Trash, R.string.list_trash, RyddIcons.Trash) { Rydd.colors.trash },
    BuiltIn(Screen.Deadlines, R.string.list_deadlines, RyddIcons.DeadlineFilled) { Rydd.colors.deadline },
    BuiltIn(Screen.Repeating, R.string.list_repeating, RyddIcons.Repeat) { Rydd.colors.inkSecondary },
)

@Composable
fun QuickFind(
    visible: Boolean,
    store: Store,
    recent: List<Screen>,
    onOpen: (Screen) -> Unit,
    onOpenTask: (Task) -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(enabled = visible, onBack = onDismiss)
    AnimatedVisibility(visible, enter = fadeIn(tween(160)), exit = fadeOut(tween(140))) {
        Box(Modifier.fillMaxSize().background(Rydd.colors.canvas))
    }
    AnimatedVisibility(
        visible,
        enter = fadeIn(tween(180)) + slideInVertically(tween(240)) { -it / 12 },
        exit = fadeOut(tween(120)) + slideOutVertically(tween(160)) { -it / 16 },
    ) {
        Content(store, recent, onOpen, onOpenTask, onDismiss)
    }
}

@Composable
private fun Content(
    store: Store,
    recent: List<Screen>,
    onOpen: (Screen) -> Unit,
    onOpenTask: (Task) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = Rydd.colors
    val snapshot by store.snapshot.collectAsStateWithLifecycle()
    val s = snapshot ?: Snapshot.Empty
    var query by rememberSaveable { mutableStateOf("") }
    var deep by rememberSaveable { mutableStateOf(false) }
    val logged by (if (deep) store.logged else remember { MutableStateFlow(emptyList()) }).collectAsStateWithLifecycle()
    val results = remember(s, query, deep, logged) { Search.run(s, query, deep, logged) }
    val listTitles = builtIns.associateWith { stringResource(it.title) }
    val matchingLists = if (query.isBlank()) emptyList() else builtIns.filter { listTitles[it]!!.contains(query.trim(), ignoreCase = true) }
    val focus = remember { FocusRequester() }
    val windowFocused = LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(windowFocused) { if (windowFocused) focus.requestFocus() }

    Column(Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
        Row(Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.sunken)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(RyddIcons.Search, tint = colors.inkTertiary, size = 18.dp)
                Spacer(Modifier.width(8.dp))
                BasicTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        if (it.isBlank()) deep = false
                    },
                    singleLine = true,
                    textStyle = Rydd.type.body.copy(color = colors.ink),
                    cursorBrush = SolidColor(colors.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { deep = true }),
                    modifier = Modifier.weight(1f).focusRequester(focus),
                    decorationBox = { inner ->
                        Box {
                            if (query.isEmpty()) Text(stringResource(R.string.search_placeholder), color = colors.inkTertiary)
                            inner()
                        }
                    },
                )
            }
            Text(
                stringResource(R.string.action_cancel),
                style = Rydd.type.bodyStrong,
                color = colors.accent,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            )
        }

        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 40.dp)) {
            if (query.isBlank()) {
                // deleted lists and Settings have nothing to show here
                val shown = recent.filter { screen ->
                    when (screen) {
                        is Screen.Project -> screen.id in s.projectsById
                        is Screen.Area -> screen.id in s.areasById
                        is Screen.Tag -> screen.id in s.tagsById
                        else -> builtIns.any { it.screen == screen }
                    }
                }
                if (shown.isNotEmpty()) section(R.string.search_recent)
                items(shown, key = { "r$it" }) { screen -> ScreenRow(screen, s) { onOpen(screen) } }
                return@LazyColumn
            }
            if (matchingLists.isNotEmpty()) section(R.string.search_lists)
            items(matchingLists, key = { "l${it.screen}" }) { builtIn ->
                ResultRow(onClick = { onOpen(builtIn.screen) }) {
                    Icon(builtIn.icon, tint = builtIn.tint(), size = 20.dp)
                    Label(stringResource(builtIn.title))
                }
            }
            if (results.projects.isNotEmpty()) section(R.string.search_projects)
            items(results.projects, key = { "p${it.id}" }) { project ->
                ResultRow(onClick = { onOpen(Screen.Project(project.id)) }) {
                    ProgressPie(s.progress[project.id]?.fraction ?: 0f, size = 18.dp, color = colors.inkSecondary)
                    Label(project.title, project.areaId?.let { s.areasById[it]?.title })
                }
            }
            if (results.areas.isNotEmpty()) section(R.string.search_areas)
            items(results.areas, key = { "a${it.id}" }) { area ->
                ResultRow(onClick = { onOpen(Screen.Area(area.id)) }) {
                    Icon(RyddIcons.Area, tint = colors.inkSecondary, size = 20.dp)
                    Label(area.title)
                }
            }
            if (results.tags.isNotEmpty()) section(R.string.search_tags)
            items(results.tags, key = { "g${it.id}" }) { tag ->
                ResultRow(onClick = { onOpen(Screen.Tag(tag.id)) }) {
                    Icon(RyddIcons.Tag, tint = colors.inkSecondary, size = 20.dp)
                    Label(tag.title)
                }
            }
            if (results.tasks.isNotEmpty()) section(R.string.search_tasks)
            items(results.tasks, key = { "t${it.id}" }) { task ->
                ResultRow(onClick = { onOpenTask(task) }) {
                    Box(
                        Modifier
                            .size(16.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (task.isOpen) colors.checkbox.copy(alpha = 0.35f) else colors.accent.copy(alpha = 0.5f)),
                    )
                    Label(task.title, s.parentTitle(task))
                }
            }
            if (!deep) {
                item(key = "continue") {
                    Text(
                        stringResource(R.string.search_continue),
                        style = Rydd.type.secondary,
                        color = colors.accent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { deep = true }
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                    )
                }
            } else if (matchingLists.isEmpty() && results.projects.isEmpty() && results.areas.isEmpty() &&
                results.tags.isEmpty() && results.tasks.isEmpty()
            ) {
                item(key = "nothing") {
                    Text(
                        stringResource(R.string.search_nothing, query.trim()),
                        style = Rydd.type.secondary,
                        color = colors.inkTertiary,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            }
        }
    }
}

private fun LazyListScope.section(title: Int) {
    item(key = "s$title") {
        Text(
            stringResource(title),
            style = Rydd.type.caption,
            color = Rydd.colors.inkTertiary,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 4.dp),
        )
    }
}

@Composable
private fun ScreenRow(screen: Screen, s: Snapshot, onClick: () -> Unit) {
    val builtIn = builtIns.firstOrNull { it.screen == screen }
    ResultRow(onClick = onClick) {
        when {
            builtIn != null -> {
                Icon(builtIn.icon, tint = builtIn.tint(), size = 20.dp)
                Label(stringResource(builtIn.title))
            }
            screen is Screen.Project -> {
                ProgressPie(s.progress[screen.id]?.fraction ?: 0f, size = 18.dp, color = Rydd.colors.inkSecondary)
                Label(s.projectsById[screen.id]?.title.orEmpty())
            }
            screen is Screen.Area -> {
                Icon(RyddIcons.Area, tint = Rydd.colors.inkSecondary, size = 20.dp)
                Label(s.areasById[screen.id]?.title.orEmpty())
            }
            screen is Screen.Tag -> {
                Icon(RyddIcons.Tag, tint = Rydd.colors.inkSecondary, size = 20.dp)
                Label(s.tagsById[screen.id]?.title.orEmpty())
            }
        }
    }
}

@Composable
private fun ResultRow(onClick: () -> Unit, content: @Composable () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) { content() }
}

@Composable
private fun Label(title: String, subtitle: String? = null) {
    Column(Modifier.padding(start = 14.dp)) {
        Text(title, maxLines = 1)
        if (!subtitle.isNullOrEmpty()) Text(subtitle, style = Rydd.type.secondary, color = Rydd.colors.inkTertiary, maxLines = 1)
    }
}

@ThemePreviews
@Composable
private fun ScreenRowsPreview() {
    PreviewSurface {
        Column(Modifier.padding(vertical = 8.dp)) {
            ScreenRow(screen = Screen.Today, s = Snapshot.Empty, onClick = {})
            ScreenRow(screen = Screen.Upcoming, s = Snapshot.Empty, onClick = {})
            ScreenRow(screen = Screen.Logbook, s = Snapshot.Empty, onClick = {})
        }
    }
}
