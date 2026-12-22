package app.rydd.ui.list

import android.content.Intent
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
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.rydd.R
import app.rydd.calendar.CalendarEvents
import app.rydd.data.Destination
import app.rydd.data.Entry
import app.rydd.data.ListSection
import app.rydd.data.Lists
import app.rydd.data.Project
import app.rydd.data.SectionHeader
import app.rydd.data.Snapshot
import app.rydd.data.Start
import app.rydd.data.Store
import app.rydd.data.Task
import app.rydd.data.TaskStatus
import app.rydd.data.When
import app.rydd.data.shareText
import app.rydd.settings.Logging
import app.rydd.settings.Settings
import app.rydd.ui.AppState
import app.rydd.ui.Shortcut
import app.rydd.ui.components.Confirm
import app.rydd.ui.components.Icon
import app.rydd.ui.components.Menu
import app.rydd.ui.components.MenuItem
import app.rydd.ui.components.Overlay
import app.rydd.ui.components.PlusButton
import app.rydd.ui.components.PlusDrag
import app.rydd.ui.components.PullIndicator
import app.rydd.ui.components.RyddIcons
import app.rydd.ui.components.Sheet
import app.rydd.ui.components.Text
import app.rydd.ui.components.rememberHaptics
import app.rydd.ui.components.rememberPullToSearch
import app.rydd.ui.nav.Screen
import app.rydd.ui.schedule.PickerMode
import app.rydd.ui.schedule.RepeatPicker
import app.rydd.ui.schedule.WhenPicker
import app.rydd.ui.theme.PreviewSurface
import app.rydd.ui.theme.Rydd
import app.rydd.ui.theme.ThemePreviews
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import java.time.ZoneId

private data class Picker(val ids: List<Long>, val mode: PickerMode)

private val NoDim: () -> Float = { 0f }

// Full-width rows on a tablet are hard to read.
val MaxListWidth = 680.dp

private class ConfirmRequest(val message: String, val action: String, val run: () -> Unit)

private const val LingerMillis = 1600L
// a bit longer than the 300 ms shrink
private const val LeaveMillis = 500L

@Composable
fun ListScreen(
    screen: Screen,
    store: Store,
    settings: Settings,
    calendar: CalendarEvents,
    app: AppState,
    open: (Screen) -> Unit,
    onBack: () -> Unit,
) {
    val spec = remember(screen) { specFor(screen) }
    val snapshot by store.snapshot.collectAsStateWithLifecycle()
    val today by store.today.collectAsStateWithLifecycle()
    val kept = remember { mutableStateListOf<Long>() }
    val leaving = remember { mutableStateListOf<Long>() }
    val prefs by settings.prefs.collectAsStateWithLifecycle()
    val zone = remember { ZoneId.systemDefault() }
    // With daily logging, everything finished today stays where it was, ticked, until tomorrow.
    val finishedToday = if (prefs.logging == Logging.DAILY) {
        snapshot?.tasks.orEmpty().filter { task -> task.completedAt?.atZone(zone)?.toLocalDate() == today }.map { it.id }
    } else {
        emptyList()
    }
    val keptSet = kept.toSet() + finishedToday
    val s = remember(snapshot, keptSet) { (snapshot ?: Snapshot.Empty).copy(kept = keptSet) }
    val logged by (if (screen == Screen.Logbook) store.logged else remember { MutableStateFlow(emptyList()) })
        .collectAsStateWithLifecycle()
    val trashedTasks by (if (screen == Screen.Trash) store.trashedTasks else remember { MutableStateFlow(emptyList()) })
        .collectAsStateWithLifecycle()
    val trashedProjects by (if (screen == Screen.Trash) store.trashedProjects else remember { MutableStateFlow(emptyList()) })
        .collectAsStateWithLifecycle()
    val projectLogged by remember(screen) {
        if (screen is Screen.Project) store.loggedIn(screen.id) else MutableStateFlow(emptyList())
    }.collectAsStateWithLifecycle(emptyList())
    var showLater by rememberSaveable { mutableStateOf(false) }
    var showLogged by rememberSaveable { mutableStateOf(false) }
    val showsEvents = prefs.showCalendar && (screen == Screen.Today || screen == Screen.Upcoming)
    val events by remember(showsEvents, today) {
        if (showsEvents) calendar.observe(today, if (screen == Screen.Today) 1 else 8) else MutableStateFlow(emptyList())
    }.collectAsStateWithLifecycle(emptyList())
    val eventsByDay = remember(events) { events.groupBy { it.day(ZoneId.systemDefault()) } }
    val resources = LocalResources.current
    val context = LocalContext.current
    var confirm by remember { mutableStateOf<ConfirmRequest?>(null) }
    val haptics = rememberHaptics()
    val project = (screen as? Screen.Project)?.let { s.projectsById[it.id] }
    val area = (screen as? Screen.Area)?.let { s.areasById[it.id] }
    val tag = (screen as? Screen.Tag)?.let { s.tagsById[it.id] }

    // Completed or deleted while open.
    if (snapshot != null && ((screen is Screen.Project && project == null) || (screen is Screen.Area && area == null))) {
        LaunchedEffect(Unit) { onBack() }
    }

    val rawSections = remember(s, screen, today, logged, trashedTasks, trashedProjects, projectLogged, showLater, showLogged) {
        when (screen) {
            Screen.Inbox -> Lists.inbox(s)
            Screen.Today -> Lists.today(s, today)
            Screen.Upcoming -> Lists.upcoming(s, today)
            Screen.Anytime -> Lists.anytime(s, today)
            Screen.Someday -> Lists.someday(s)
            Screen.Logbook -> Lists.logbook(s, logged, today, ZoneId.systemDefault())
            Screen.Trash -> Lists.trash(s, trashedTasks, trashedProjects)
            is Screen.Project -> Lists.project(s, screen.id, today, projectLogged, showLater, showLogged)
            is Screen.Area -> Lists.area(s, screen.id, today, showLater)
            is Screen.Tag -> Lists.tag(s, screen.id)
            Screen.Deadlines -> Lists.deadlines(s)
            Screen.Repeating -> Lists.repeating(s)
            Screen.Home, Screen.Settings -> emptyList()
        }
    }
    var tagFilter by rememberSaveable { mutableStateOf(emptySet<Long>()) }
    val tagsHere = remember(rawSections, s.taskTags) {
        rawSections.flatMap { it.tasks }.flatMap { s.taskTags[it.id].orEmpty() }.toSet()
            .let { ids -> s.tags.filter { it.id in ids } }
    }
    val activeFilter = tagFilter.filter { id -> tagsHere.any { it.id == id } }.toSet()
    val sections = if (activeFilter.isEmpty()) rawSections else rawSections.map { section ->
        section.copy(
            entries = section.entries.filter { entry ->
                entry is Entry.TaskEntry && s.taskTags[entry.task.id].orEmpty().containsAll(activeFilter)
            },
        )
    }.filter { it.entries.isNotEmpty() || it.header is SectionHeader.Day }
    val visibleIds = sections.flatMap { section -> section.tasks.map { it.id } }

    // Worked out once on the way in. Otherwise the dots vanish while looking.
    var fresh by remember { mutableStateOf(emptySet<Long>()) }
    if (screen == Screen.Today) {
        val todayIds by rememberUpdatedState(visibleIds.toSet())
        LaunchedEffect(snapshot != null) {
            if (snapshot == null) return@LaunchedEffect
            val seen = settings.prefs.value.seenToday
            fresh = if (seen == null) emptySet() else todayIds - seen
        }
        DisposableEffect(Unit) {
            onDispose { settings.setSeenToday(todayIds) }
        }
        LifecycleEventEffect(Lifecycle.Event.ON_STOP) { settings.setSeenToday(todayIds) }
    }
    val title = spec.title?.let { stringResource(it) }
        ?: project?.title?.ifEmpty { stringResource(R.string.project_untitled) }
        ?: area?.title?.ifEmpty { stringResource(R.string.area_untitled) }
        ?: tag?.title
        ?: ""

    var openId by rememberSaveable { mutableStateOf<Long?>(null) }
    // only read in draw and layer lambdas, keeps the list from recomposing
    val dimState = animateFloatAsState(if (openId != null) 1f else 0f, tween(260))
    val dim: () -> Float = dimState::value
    // No placement animation while the card moves, or the rows below lag behind and slide over it.
    var cardMoving by remember { mutableStateOf(false) }
    LaunchedEffect(openId) {
        cardMoving = true
        delay(700)
        cardMoving = false
    }
    var menu by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    val listState = rememberLazyListState()
    val pull = rememberPullToSearch { app.quickFind = true }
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

    // Its to-do left the list some other way.
    LaunchedEffect(visibleIds) {
        if (snapshot != null && openId != null && openId !in visibleIds && screen != Screen.Trash) openId = null
    }

    fun close() {
        val id = openId ?: return
        openId = null
        focus.clearFocus()
        store.deleteIfBlank(id)
    }

    val currentOpen by rememberUpdatedState(openId)
    DisposableEffect(Unit) {
        onDispose {
            currentOpen?.let(store::deleteIfBlank)
            store.deleteEmptyHeadings()
        }
    }
    BackHandler(enabled = openId != null) { close() }

    val selected = remember { mutableStateListOf<Long>() }
    val selecting = selected.isNotEmpty()
    BackHandler(enabled = selecting && openId == null) { selected.clear() }
    LaunchedEffect(visibleIds) { selected.retainAll(visibleIds.toSet()) }
    fun toggleSelected(id: Long) {
        haptics.tick()
        if (id in selected) selected -= id else selected += id
    }

    fun linger(ids: List<Long>) {
        if (screen == Screen.Logbook || prefs.logging == Logging.DAILY) return
        kept += ids
        scope.launch {
            delay(LingerMillis)
            val still = ids.filter { it in kept }
            leaving += still
            delay(LeaveMillis)
            kept -= still.toSet()
            leaving -= still.toSet()
        }
    }

    val reorder = remember(listState) {
        ReorderState(listState) { from, to ->
            val tucked = setOf("later", "logged")
            from.key !in tucked && to.key !in tucked && (
                from.key == to.key || screen == Screen.Today || screen is Screen.Project ||
                    (screen == Screen.Upcoming && to.header is SectionHeader.Day)
                )
        }
    }
    reorder.onMoved = { haptics.tick() }
    LaunchedEffect(snapshot) { reorder.settle() }
    val plusDrop = remember(listState) { PlusDropState(listState) }
    val sectionRows = remember(sections) { rowsOf(sections) }
    val departing = departingRows(sectionRows, LeaveMillis)
    val baseRows = reorder.rows ?: departing.rows
    // Rows below already follow a shrinking row, a placement animation on top makes them overlap.
    val placement = if (cardMoving || leaving.isNotEmpty() || departing.leaving.isNotEmpty()) {
        null
    } else {
        spring(stiffness = Spring.StiffnessMediumLow, visibilityThreshold = IntOffset.VisibilityThreshold)
    }
    val rows = plusDrop.gap?.let { index ->
        val section = sectionFor(baseRows, index, sections.firstOrNull()) ?: return@let null
        baseRows.toMutableList().apply { add(index.coerceIn(0, size), ListRow.Gap(section)) }
    } ?: baseRows

    // An open card keeps clear of the toolbar while it grows and while the keyboard comes and goes.
    // Leaves the list alone while it's being scrolled.
    val density = LocalDensity.current
    val ime = WindowInsets.ime
    val navigation = WindowInsets.navigationBars
    LaunchedEffect(openId) {
        val id = openId ?: return@LaunchedEffect
        val key = baseRows.firstOrNull { ((it as? ListRow.Item)?.entry as? Entry.TaskEntry)?.task?.id == id }?.key ?: return@LaunchedEffect
        val toolbar = with(density) { 72.dp.toPx() }
        // the keyboard covers the navigation bar when it's up
        snapshotFlow { listState.layoutInfo to (navigation.getBottom(density) - ime.getBottom(density)).coerceAtLeast(0) }
            .collect { (info, below) ->
                if (listState.isScrollInProgress) return@collect
                val card = info.visibleItemsInfo.firstOrNull { it.key == key } ?: return@collect
                val hidden = (card.offset + card.size - (info.viewportEndOffset - toolbar - below)).coerceAtMost(card.offset.toFloat())
                if (hidden > 0.5f) listState.scrollBy(hidden)
            }
    }
    var quickEntry by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(reorder.dragging, plusDrop.active) {
        if (reorder.dragging == null && !plusDrop.active) return@LaunchedEffect
        val edge = with(density) { 90.dp.toPx() }
        while (reorder.dragging != null || plusDrop.active) {
            val info = listState.layoutInfo
            val y = if (plusDrop.active) plusDrop.pointerY else reorder.pointerY
            val top = info.beforeContentPadding.toFloat()
            val bottom = info.viewportSize.height.toFloat()
            val speed = when {
                y < top + edge -> -((top + edge - y) / edge).coerceIn(0.2f, 1f) * 22f
                y > bottom - edge -> ((y - (bottom - edge)) / edge).coerceIn(0.2f, 1f) * 22f
                else -> 0f
            }
            if (speed != 0f) {
                listState.scrollBy(speed)
                if (reorder.dragging != null) reorder.drag(0f, y)
            }
            withFrameNanos {}
        }
    }

    fun applyDrop(drop: Drop) {
        val task = (rows.firstOrNull { it.key == drop.taskKey } as? ListRow.Item)?.entry?.let { it as? Entry.TaskEntry }?.task
            ?: return
        val inToday = screen == Screen.Today
        fun orderOf(t: Task) = if (inToday) t.todayOrder else t.sortOrder
        val above = drop.above?.task?.let(::orderOf)
        val below = drop.below?.task?.let(::orderOf)
        val order = when {
            above != null && below != null -> (above + below) / 2
            above != null -> above + 1
            below != null -> below - 1
            else -> orderOf(task)
        }
        val header = drop.section.header
        store.move(task.id, order, inToday) { t ->
            when {
                screen == Screen.Today -> t.copy(evening = header == SectionHeader.Evening)
                screen is Screen.Project -> t.copy(headingId = (header as? SectionHeader.HeadingGroup)?.heading?.id)
                screen == Screen.Upcoming && header is SectionHeader.Day && header.date != t.startDate ->
                    t.copy(start = Start.ANYTIME, startDate = header.date, evening = false)
                else -> t
            }
        }
    }

    fun allowsNew(section: ListSection): Boolean = section.key != "later" && section.key != "logged" && when (screen) {
        Screen.Upcoming -> section.header is SectionHeader.Day
        Screen.Logbook -> false
        Screen.Someday -> section.key != "someday-projects"
        is Screen.Area -> section.key == "tasks"
        else -> true
    }

    fun templateFor(section: ListSection): Task? = when (screen) {
        Screen.Today -> Task(start = Start.ANYTIME, startDate = today, evening = section.header == SectionHeader.Evening)
        Screen.Upcoming -> (section.header as? SectionHeader.Day)?.let { Task(start = Start.ANYTIME, startDate = it.date) }
        Screen.Anytime, Screen.Someday -> {
            val start = if (screen == Screen.Someday) Start.SOMEDAY else Start.ANYTIME
            when (val header = section.header) {
                is SectionHeader.ProjectGroup -> Task(start = start, projectId = header.project.id)
                is SectionHeader.AreaGroup -> Task(start = start, areaId = header.area.id)
                else -> Task(start = start)
            }
        }
        is Screen.Project -> Task(
            start = Start.ANYTIME,
            projectId = screen.id,
            headingId = (section.header as? SectionHeader.HeadingGroup)?.heading?.id,
        )
        else -> spec.newTask?.invoke(today)
    }

    val headingEdge = if (screen is Screen.Project) with(density) { 72.dp.toPx() } else null

    fun dropHeading(index: Int) {
        val projectId = (screen as? Screen.Project)?.id ?: return
        val section = sectionFor(baseRows, index, sections.firstOrNull()) ?: return
        val after = (section.header as? SectionHeader.HeadingGroup)?.heading?.id
        val takes = baseRows.drop(index)
            .takeWhile { it !is ListRow.Header }
            .mapNotNull { ((it as? ListRow.Item)?.entry as? Entry.TaskEntry)?.task?.id }
        haptics.drop()
        scope.launch { app.pendingHeading = store.addHeading(projectId, after, takes) }
    }

    val plusDrag = object : PlusDrag {
        override fun start(at: Offset) {
            plusDrop.active = true
            plusDrop.update(at, baseRows, sections.firstOrNull(), headingEdge, ::allowsNew)
        }

        override fun move(at: Offset) {
            if (plusDrop.update(at, baseRows, sections.firstOrNull(), headingEdge, ::allowsNew)) haptics.tick()
        }

        override fun end(at: Offset) {
            val index = plusDrop.gap
            val inbox = plusDrop.overInbox
            val heading = plusDrop.headingMode
            plusDrop.reset()
            if (inbox) {
                haptics.drop()
                quickEntry = true
                return
            }
            index ?: return
            if (heading) {
                dropHeading(index)
                return
            }
            val section = sectionFor(baseRows, index, sections.firstOrNull()) ?: return
            val template = templateFor(section) ?: return
            val inToday = screen == Screen.Today
            fun orderOf(t: Task) = if (inToday) t.todayOrder else t.sortOrder
            val above = neighbourTask(baseRows, index, -1)?.task?.let(::orderOf)
            val below = neighbourTask(baseRows, index - 1, 1)?.task?.let(::orderOf)
            val order = when {
                above != null && below != null -> (above + below) / 2
                above != null -> above + 1
                below != null -> below - 1
                else -> 0.0
            }
            haptics.drop()
            scope.launch { app.pendingOpen = store.insertAt(template, order, inToday) }
        }

        override fun cancel() = plusDrop.reset()
    }

    // Let the circle fill before leaving.
    var finishing by remember { mutableStateOf(false) }
    fun finishProject(project: Project) {
        if (finishing) return
        finishing = true
        haptics.confirm()
        scope.launch {
            delay(650)
            val at = store.completeProject(project.id)
            app.offerUndo(resources.getString(R.string.undo_project_completed)) { store.reopenProject(project.id, at) }
        }
    }

    // light up the copies for a moment
    var flashing by remember { mutableStateOf(emptySet<Long>()) }
    fun flash(ids: List<Long>) {
        flashing = ids.toSet()
        scope.launch {
            delay(900)
            flashing = emptySet()
        }
    }

    fun trash(ids: List<Long>) {
        store.trash(ids)
        app.offerUndo(resources.getQuantityString(R.plurals.undo_trashed, ids.size, ids.size)) { store.restore(ids) }
    }

    var picker by remember { mutableStateOf<Picker?>(null) }

    val targets = { openId?.let(::listOf) ?: selected.toList() }
    val onShortcut: (Shortcut) -> Unit = { shortcut ->
        when (shortcut) {
            Shortcut.New -> spec.newTask?.let { make -> scope.launch { app.pendingOpen = store.add(make(today)) } }
            Shortcut.Today -> targets().takeIf { it.isNotEmpty() }?.let { store.schedule(it, When.Today) }
            Shortcut.Evening -> targets().takeIf { it.isNotEmpty() }?.let { store.schedule(it, When.Evening) }
            Shortcut.Someday -> targets().takeIf { it.isNotEmpty() }?.let { store.schedule(it, When.Someday) }
            Shortcut.Delete -> targets().takeIf { it.isNotEmpty() }?.let { ids ->
                openId = null
                selected.clear()
                trash(ids)
            }
            Shortcut.Find -> {}
        }
    }
    DisposableEffect(app) {
        app.onShortcut = onShortcut
        onDispose { if (app.onShortcut === onShortcut) app.onShortcut = null }
    }
    var tagPicker by remember { mutableStateOf<List<Long>?>(null) }
    var moving by remember { mutableStateOf<List<Long>?>(null) }
    var repeating by remember { mutableStateOf<Long?>(null) }
    var movingProject by remember { mutableStateOf<Long?>(null) }
    val actions = remember(store) {
        TaskActions(
            toggle = { task, done ->
                if (done) {
                    haptics.confirm()
                    if (openId == task.id) close()
                    store.setStatus(task.id, TaskStatus.COMPLETED)
                    linger(listOf(task.id))
                } else {
                    kept -= task.id
                    store.setStatus(task.id, TaskStatus.OPEN)
                }
            },
            setStatus = { task, status ->
                if (status != TaskStatus.OPEN) haptics.confirm()
                store.setStatus(task.id, status)
            },
            click = { task ->
                when {
                    selected.isNotEmpty() -> toggleSelected(task.id)
                    openId != null -> close()
                    else -> openId = task.id
                }
            },
            title = { task, title -> store.rename(task.id, title) },
            notes = { task, notes -> store.setNotes(task.id, notes) },
            close = { close() },
            pickWhen = { task ->
                focus.clearFocus()
                picker = Picker(listOf(task.id), PickerMode.When)
            },
            pickDeadline = { task ->
                focus.clearFocus()
                picker = Picker(listOf(task.id), PickerMode.Deadline)
            },
            schedule = { task, choice -> store.schedule(listOf(task.id), choice) },
            deadline = { task, date -> store.setDeadline(listOf(task.id), date) },
            reminder = { task, time ->
                store.setReminder(task.id, time)
                if (time != null) app.askNotifications = true
            },
            select = { task -> toggleSelected(task.id) },
            addItem = { task, after, created -> scope.launch { created(store.addChecklistItem(task.id, after)) } },
            pasteItems = { task, after, titles, created ->
                scope.launch { store.addChecklistItems(task.id, after, titles)?.let(created) }
            },
            editItem = { item, change -> store.editChecklistItem(item.id, change) },
            deleteItem = { item -> store.deleteChecklistItem(item.id) },
            pickTags = { task ->
                focus.clearFocus()
                tagPicker = listOf(task.id)
            },
            pickRepeat = { task ->
                focus.clearFocus()
                repeating = task.id
            },
            stopRepeat = { task -> store.setRepeat(task.id, null) },
        )
    }

    val colors = Rydd.colors
    Box(
        Modifier
            .fillMaxSize()
            .drawBehind { drawRect(lerp(colors.canvas, colors.sunken, dim())) }
            .imePadding(),
    ) {
        val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + TopBarHeight
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxHeight()
                .widthIn(max = MaxListWidth)
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .nestedScroll(pull)
                .graphicsLayer { translationY = pull.pull }
                .onGloballyPositioned {
                    plusDrop.listTop = it.boundsInRoot().top
                    plusDrop.listLeft = it.boundsInRoot().left
                }
                .reorderable(
                    state = reorder,
                    rows = { rowsOf(sections) to sections.firstOrNull() },
                    enabled = screen != Screen.Logbook && screen != Screen.Trash && openId == null && !selecting,
                    onStart = { haptics.lift() },
                    onDrop = { drop ->
                        haptics.drop()
                        applyDrop(drop)
                    },
                ),
            contentPadding = PaddingValues(top = top, bottom = 140.dp),
        ) {
            item(key = "header") {
                ClosesCard(openId != null, ::close, Modifier.graphicsLayer { alpha = 1f - 0.62f * dim() }) {
                    when {
                        project != null -> ProjectHeader(
                            project = project,
                            progress = s.progress[project.id]?.fraction ?: 0f,
                            onTitle = { t -> store.editProject(project.id) { it.copy(title = t) } },
                            onNotes = { n -> store.editProject(project.id) { it.copy(notes = n) } },
                            onComplete = { finishProject(project) },
                            finishing = finishing,
                        )
                        area != null -> AreaHeader(area, onTitle = { t -> store.editArea(area.id) { it.copy(title = t) } })
                        else -> ListHeader(title, spec.icon, spec.tint())
                    }
                }
            }
            if (screen == Screen.Today && events.isNotEmpty()) {
                item(key = "events") {
                    ClosesCard(openId != null, ::close, Modifier.animateItem().graphicsLayer { alpha = 1f - 0.62f * dim() }) {
                        Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 6.dp)) {
                            EventLines(events, onOpen = calendar::open)
                            Spacer(Modifier.padding(top = 6.dp).fillMaxWidth().height(1.dp).background(colors.separator))
                        }
                    }
                }
            }
            if (tagsHere.isNotEmpty()) {
                item(key = "tag-filter") {
                    ClosesCard(openId != null, ::close, Modifier.animateItem().graphicsLayer { alpha = 1f - 0.62f * dim() }) {
                        TagFilterBar(
                            tags = tagsHere,
                            active = activeFilter,
                            onToggle = { tag ->
                                haptics.tick()
                                tagFilter = if (tag.id in tagFilter) tagFilter - tag.id else tagFilter + tag.id
                            },
                        )
                    }
                }
            }
            items(rows, key = { it.key }) { row ->
                val dragged = row.key == reorder.dragging
                val rowModifier = Modifier
                    .animateItem(placementSpec = if (dragged) null else placement)
                    .then(
                        if (dragged) {
                            Modifier
                                .zIndex(1f)
                                .graphicsLayer {
                                    translationY = reorder.draggingOffset
                                    scaleX = 1.02f
                                    scaleY = 1.02f
                                    shadowElevation = 14.dp.toPx()
                                    shape = RoundedCornerShape(10.dp)
                                    clip = true
                                }
                                .background(colors.surface)
                        } else {
                            Modifier
                        },
                    )
                when (row) {
                    is ListRow.Gap -> if (plusDrop.headingMode) HeadingGap(rowModifier) else GapRow(rowModifier)
                    is ListRow.Header -> if (row.section.header is SectionHeader.HeadingGroup) {
                        val heading = row.section.header.heading
                        ClosesCard(openId != null, ::close, rowModifier.graphicsLayer { alpha = 1f - 0.62f * dim() }) {
                            HeadingRow(
                                heading = heading,
                                autoFocus = app.pendingHeading == heading.id,
                                onTitle = { title ->
                                    app.pendingHeading = null
                                    store.renameHeading(heading.id, title)
                                },
                                onDelete = { store.deleteHeading(heading.id) },
                                onFocused = { app.pendingHeading = null },
                                onLeftEmpty = { store.deleteHeadingIfEmpty(heading.id) },
                            )
                        }
                    } else SectionHeaderRow(
                        header = row.section.header!!,
                        today = today,
                        events = (row.section.header as? SectionHeader.Day)?.let { eventsByDay[it.date] }.orEmpty(),
                        onOpenEvent = calendar::open,
                        modifier = rowModifier.graphicsLayer { alpha = 1f - 0.62f * dim() },
                        onClick = when (val header = row.section.header) {
                            is SectionHeader.ProjectGroup -> ({ if (openId != null) close() else open(Screen.Project(header.project.id)) })
                            is SectionHeader.AreaGroup -> ({ if (openId != null) close() else open(Screen.Area(header.area.id)) })
                            is SectionHeader.Later -> ({ if (openId != null) close() else showLater = !showLater })
                            is SectionHeader.Logged -> ({ if (openId != null) close() else showLogged = !showLogged })
                            else -> if (openId != null) ::close else null
                        },
                    )
                    is ListRow.Item -> when (val entry = row.entry) {
                        is Entry.TaskEntry -> TaskRow(
                            task = entry.task,
                            checklist = s.checklists[entry.task.id].orEmpty(),
                            tags = s.tagsOf(entry.task),
                            subtitle = entry.subtitle,
                            open = openId == entry.task.id,
                            dimmed = if (openId == entry.task.id) NoDim else dim,
                            dashed = spec.dashed,
                            today = today,
                            showWhen = spec.showWhen || row.section.showDates,
                            leaving = entry.task.id in leaving || row.key in departing.leaving,
                            fresh = entry.task.id in fresh,
                            flash = entry.task.id in flashing,
                            selection = if (selecting) entry.task.id in selected else null,
                            swipeEnabled = openId == null && reorder.dragging == null && screen != Screen.Trash,
                            actions = actions,
                            modifier = rowModifier,
                        )
                        is Entry.RepeatEntry -> RepeatRow(entry.task, rowModifier.graphicsLayer { alpha = 1f - 0.62f * dim() })
                        is Entry.ProjectEntry -> ProjectRow(
                            project = entry.project,
                            progress = entry.progress,
                            onClick = {
                                when {
                                    openId != null -> close()
                                    screen == Screen.Trash -> store.restoreProject(entry.project.id)
                                    else -> open(Screen.Project(entry.project.id))
                                }
                            },
                            modifier = rowModifier.graphicsLayer { alpha = 1f - 0.62f * dim() },
                        )
                    }
                }
            }
            if (sections.all { it.entries.isEmpty() && it.header == null } && screen != Screen.Upcoming) {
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
        PullIndicator(pull, Modifier.align(Alignment.TopCenter).padding(top = top))
        TopBar(title, collapsed, onBack = onBack, background = { lerp(colors.canvas, colors.sunken, dim()) }) {
            val items = when {
                project != null -> listOf(
                    MenuItem(stringResource(R.string.action_new_heading), RyddIcons.Heading) {
                        scope.launch {
                            val last = s.headingsByProject[project.id]?.lastOrNull()?.id
                            app.pendingHeading = store.addHeading(project.id, last, emptyList())
                        }
                    },
                    MenuItem(stringResource(R.string.action_move_project), RyddIcons.Move) { movingProject = project.id },
                    if (project.start == Start.SOMEDAY) {
                        MenuItem(stringResource(R.string.action_project_active), RyddIcons.Anytime) {
                            store.editProject(project.id) { it.copy(start = Start.ANYTIME) }
                        }
                    } else {
                        MenuItem(stringResource(R.string.action_project_someday), RyddIcons.Someday) {
                            store.editProject(project.id) { it.copy(start = Start.SOMEDAY, startDate = null) }
                        }
                    },
                    MenuItem(stringResource(R.string.action_complete_project), RyddIcons.Logbook) { finishProject(project) },
                    MenuItem(stringResource(R.string.action_delete_project), RyddIcons.Trash, destructive = true) {
                        store.trashProject(project.id)
                        app.offerUndo(resources.getString(R.string.undo_project_trashed)) { store.restoreProject(project.id) }
                    },
                )
                area != null -> listOf(
                    MenuItem(stringResource(R.string.action_delete_area), RyddIcons.Trash, destructive = true) {
                        confirm = ConfirmRequest(
                            resources.getString(R.string.confirm_delete_area, area.title.ifEmpty { resources.getString(R.string.area_untitled) }),
                            resources.getString(R.string.action_delete),
                        ) { store.deleteArea(area.id) }
                    },
                )
                screen == Screen.Trash && (trashedTasks.isNotEmpty() || trashedProjects.isNotEmpty()) -> listOf(
                    MenuItem(stringResource(R.string.action_empty_trash), RyddIcons.Trash, destructive = true) {
                        confirm = ConfirmRequest(
                            resources.getString(R.string.confirm_empty_trash),
                            resources.getString(R.string.action_empty_trash),
                        ) { store.emptyTrash() }
                    },
                )
                else -> emptyList()
            }
            if (items.isNotEmpty()) {
                Box(Modifier.align(Alignment.CenterEnd).padding(end = 6.dp)) {
                    BarButton(RyddIcons.More, stringResource(R.string.a11y_more), onClick = { menu = true })
                    Menu(menu, onDismiss = { menu = false }, items = items, offset = IntOffset(0, 120))
                }
            }
        }
        val newTask = spec.newTask
        AnimatedVisibility(
            visible = newTask != null && openId == null && !selecting,
            enter = scaleIn(spring(dampingRatio = 0.6f, stiffness = 500f)) + fadeIn(),
            exit = scaleOut(tween(140), targetScale = 0.6f) + fadeOut(tween(140)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(20.dp),
        ) {
            PlusButton(
                onClick = { scope.launch { app.pendingOpen = store.add(newTask!!(today)) } },
                drag = plusDrag,
            )
        }
        AnimatedVisibility(
            visible = plusDrop.active,
            enter = scaleIn(spring(dampingRatio = 0.6f, stiffness = 600f), initialScale = 0.5f) + fadeIn(),
            exit = scaleOut(tween(160), targetScale = 0.6f) + fadeOut(tween(160)),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .navigationBarsPadding()
                .padding(20.dp),
        ) {
            InboxTarget(
                highlighted = plusDrop.overInbox,
                modifier = Modifier.onGloballyPositioned {
                    val bounds = it.boundsInRoot()
                    plusDrop.inboxCenter = bounds.center
                    plusDrop.inboxRadius = bounds.width
                },
            )
        }
        val opened = openId?.let { id -> (if (screen == Screen.Trash) trashedTasks else s.tasks).firstOrNull { it.id == id } }
        AnimatedVisibility(
            visible = opened != null,
            enter = slideInVertically(spring(dampingRatio = 0.9f, stiffness = 500f)) { it } + fadeIn(),
            exit = slideOutVertically(tween(160)) { it } + fadeOut(tween(160)),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            if (screen == Screen.Trash) {
                TrashToolbar(
                    onRestore = {
                        val id = openId ?: return@TrashToolbar
                        openId = null
                        store.restore(listOf(id))
                    },
                    onDelete = {
                        val id = openId ?: return@TrashToolbar
                        openId = null
                        store.deleteForever(listOf(id))
                    },
                )
            } else {
                CardToolbar(
                    onMove = {
                        focus.clearFocus()
                        moving = listOfNotNull(openId)
                    },
                    onDelete = {
                        val id = openId ?: return@CardToolbar
                        openId = null
                        focus.clearFocus()
                        trash(listOf(id))
                    },
                    onDuplicate = {
                        val id = openId ?: return@CardToolbar
                        close()
                        scope.launch { flash(store.duplicate(listOf(id))) }
                    },
                    onRepeat = {
                        focus.clearFocus()
                        repeating = openId
                    },
                    onShare = {
                        val task = openId?.let { id -> s.tasks.firstOrNull { it.id == id } } ?: return@CardToolbar
                        val send = Intent(Intent.ACTION_SEND)
                            .setType("text/plain")
                            .putExtra(Intent.EXTRA_TITLE, task.title)
                            .putExtra(Intent.EXTRA_TEXT, shareText(task, s.checklists[task.id].orEmpty()))
                        context.startActivity(Intent.createChooser(send, null))
                    },
                    // No projects inside projects.
                    onConvert = opened?.takeIf { it.projectId == null }?.let { task ->
                        {
                            openId = null
                            focus.clearFocus()
                            scope.launch { store.convertToProject(task.id)?.let { open(Screen.Project(it)) } }
                        }
                    },
                )
            }
        }

        AnimatedVisibility(
            visible = selecting && openId == null,
            enter = slideInVertically(spring(dampingRatio = 0.9f, stiffness = 500f)) { it } + fadeIn(),
            exit = slideOutVertically(tween(160)) { it } + fadeOut(tween(160)),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            val ids = selected.toList()
            SelectionToolbar(
                count = selected.size,
                onClear = { selected.clear() },
                onWhen = { picker = Picker(ids, PickerMode.When) },
                onMove = { moving = ids },
                onDeadline = { picker = Picker(ids, PickerMode.Deadline) },
                onComplete = {
                    haptics.confirm()
                    store.setStatus(ids, TaskStatus.COMPLETED)
                    linger(ids)
                    selected.clear()
                },
                onDuplicate = { scope.launch { flash(store.duplicate(ids)) } },
                onTags = { tagPicker = ids },
                onDelete = {
                    trash(ids)
                    selected.clear()
                },
            )
        }

        Overlay(visible = confirm != null, onDismiss = { confirm = null }) {
            val request = confirm ?: return@Overlay
            Confirm(
                message = request.message,
                confirm = request.action,
                cancel = stringResource(R.string.action_cancel),
                onConfirm = {
                    confirm = null
                    request.run()
                },
                onCancel = { confirm = null },
            )
        }

        val repeatTask = repeating?.let { id -> s.tasks.firstOrNull { it.id == id } }
        Overlay(visible = repeatTask != null, onDismiss = { repeating = null }) {
            val task = repeatTask ?: return@Overlay
            RepeatPicker(task.repeatRule) { rule ->
                repeating = null
                store.setRepeat(task.id, rule)
            }
        }

        Sheet(visible = movingProject != null, onDismiss = { movingProject = null }) {
            val id = movingProject ?: return@Sheet
            AreaList(s, current = s.projectsById[id]?.areaId) { areaId ->
                movingProject = null
                haptics.confirm()
                store.editProject(id) { it.copy(areaId = areaId) }
            }
        }

        val moveTargets = moving.orEmpty()
        Sheet(visible = moveTargets.isNotEmpty(), onDismiss = { moving = null }) {
            val tasks = moveTargets.mapNotNull { id -> s.tasks.firstOrNull { it.id == id } }
            MoveList(
                s = s,
                current = tasks.map { Destination.of(it) }.distinct().singleOrNull(),
                onPick = { destination ->
                    moving = null
                    selected.clear()
                    if (openId in moveTargets) close()
                    haptics.confirm()
                    store.moveTo(moveTargets, destination)
                },
            )
        }

        val tagTargets = tagPicker.orEmpty()
        Overlay(visible = tagTargets.isNotEmpty(), onDismiss = { tagPicker = null }) {
            val common = tagTargets.map { s.taskTags[it].orEmpty() }.reduceOrNull { a, b -> a intersect b }.orEmpty()
            TagPicker(
                tags = s.tags,
                selected = common,
                onToggle = { tag, on -> store.setTagged(tagTargets, tag.id, on) },
                onCreate = { title -> scope.launch { store.setTagged(tagTargets, store.addTag(title), true) } },
                onDone = {
                    tagPicker = null
                    selected.clear()
                },
            )
        }

        Overlay(visible = quickEntry, onDismiss = { quickEntry = false }) {
            QuickEntry(onSave = { title, notes ->
                quickEntry = false
                if (title.isNotBlank()) scope.launch { store.add(Task(start = Start.INBOX, title = title.trim(), notes = notes)) }
            })
        }

        val pickerTasks = picker?.ids?.mapNotNull { id -> s.tasks.firstOrNull { it.id == id } }.orEmpty()
        Overlay(visible = pickerTasks.isNotEmpty(), onDismiss = { picker = null }) {
            val mode = picker?.mode ?: return@Overlay
            val single = pickerTasks.singleOrNull()
            WhenPicker(
                mode = mode,
                current = when {
                    single == null -> null
                    mode == PickerMode.When -> single.whenChoice(today)
                    else -> single.deadline?.let { When.On(it) }
                },
                today = today,
                reminder = single?.reminder,
                onReminder = if (single != null && mode == PickerMode.When) {
                    { time ->
                        picker = null
                        store.setReminder(single.id, time)
                        if (time != null) app.askNotifications = true
                    }
                } else {
                    null
                },
                onPick = { choice ->
                    val ids = pickerTasks.map { it.id }
                    picker = null
                    selected.clear()
                    if (mode == PickerMode.When) {
                        store.schedule(ids, choice)
                    } else {
                        store.setDeadline(ids, if (choice == When.Today) today else (choice as? When.On)?.date)
                    }
                },
            )
        }
    }
}

// Taps outside an open card only close it, even on a text field or the project's circle.
@Composable
private fun ClosesCard(open: Boolean, onClose: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier) {
        content()
        if (open) {
            Box(
                Modifier
                    .matchParentSize()
                    .clickable(interactionSource = null, indication = null, onClickLabel = stringResource(R.string.a11y_close_card), onClick = onClose),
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
            style = Rydd.type.secondary.copy(lineBreak = LineBreak.Heading),
            color = Rydd.colors.inkTertiary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(top = 14.dp)
                .widthIn(max = 260.dp),
        )
    }
}

@ThemePreviews
@Composable
private fun EmptyStatePreview() {
    PreviewSurface {
        EmptyState(spec = specFor(Screen.Trash), modifier = Modifier.padding(vertical = 48.dp))
    }
}
