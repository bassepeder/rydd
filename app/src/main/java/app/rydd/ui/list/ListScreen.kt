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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.rydd.data.ListSection
import app.rydd.data.Lists
import app.rydd.data.Store
import app.rydd.data.Task
import app.rydd.ui.AppState
import app.rydd.ui.components.Icon
import app.rydd.ui.components.PlusButton
import app.rydd.ui.components.Text
import app.rydd.ui.nav.Screen
import app.rydd.ui.theme.PreviewSurface
import app.rydd.ui.theme.Rydd
import app.rydd.ui.theme.ThemePreviews
import kotlinx.coroutines.launch

@Composable
fun ListScreen(screen: Screen, store: Store, app: AppState, onBack: () -> Unit) {
    val spec = remember(screen) { specFor(screen) }
    val active by store.active.collectAsStateWithLifecycle()
    val today by store.today.collectAsStateWithLifecycle()
    val tasks = active.orEmpty()
    val sections = when (screen) {
        Screen.Inbox -> single(Lists.inbox(tasks))
        Screen.Today -> Lists.today(tasks, today)
        Screen.Upcoming -> Lists.upcoming(tasks, today)
        Screen.Anytime -> single(Lists.anytime(tasks, today))
        Screen.Someday -> single(Lists.someday(tasks))
        Screen.Logbook -> single(Lists.logbook(tasks))
        Screen.Home -> emptyList()
    }
    val visibleIds = sections.flatMap { s -> s.tasks.map { it.id } }

    var editing by rememberSaveable { mutableStateOf<Long?>(null) }
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    val listState = rememberLazyListState()
    val collapsed by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 40 } }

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
        if (tasks.firstOrNull { it.id == id }?.title?.isBlank() == true) store.delete(id)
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
            item(key = "header") { ListHeader(stringResource(spec.title), spec.icon, spec.tint()) }
            for (section in sections) {
                section.header?.let { header ->
                    item(key = "h-${section.key}") {
                        SectionHeaderRow(header, today, Modifier.animateItem())
                    }
                }
                items(section.tasks, key = { it.id }) { task ->
                    TaskRow(
                        task = task,
                        editing = editing == task.id,
                        dashed = spec.dashed,
                        onToggle = { store.setCompleted(task.id, it) },
                        onClick = {
                            stopEditing()
                            editing = task.id
                        },
                        onRename = { store.rename(task.id, it) },
                        onDoneEditing = ::stopEditing,
                        modifier = Modifier.animateItem(),
                    )
                }
            }
            if (visibleIds.isEmpty()) {
                item(key = "empty") { EmptyState(spec, Modifier.animateItem()) }
            }
        }
        TopBar(stringResource(spec.title), collapsed, onBack = onBack)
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

private fun single(tasks: List<Task>) = listOf(ListSection("all", null, tasks))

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
