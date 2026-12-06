package app.rydd.ui.list

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.rydd.R
import app.rydd.data.ChecklistItem
import app.rydd.data.Tag
import app.rydd.data.Task
import app.rydd.data.TaskStatus
import app.rydd.data.When
import app.rydd.ui.components.CheckState
import app.rydd.ui.components.Checkbox
import app.rydd.ui.components.Icon
import app.rydd.ui.components.InlineField
import app.rydd.ui.components.Menu
import app.rydd.ui.components.MenuItem
import app.rydd.ui.components.RyddIcons
import app.rydd.ui.components.Text
import app.rydd.ui.format.dayLabel
import app.rydd.ui.format.deadlineLabel
import app.rydd.ui.format.shortDate
import app.rydd.ui.format.tagLabel
import app.rydd.ui.format.timeLabel
import app.rydd.ui.schedule.repeatSummary
import app.rydd.ui.theme.PreviewSurface
import app.rydd.ui.theme.Rydd
import app.rydd.ui.theme.ThemePreviews
import java.time.LocalDate
import java.time.LocalTime

private val OpenSpring = spring<Float>(dampingRatio = 0.86f, stiffness = 420f)

class TaskActions(
    val toggle: (Task, Boolean) -> Unit,
    val setStatus: (Task, TaskStatus) -> Unit,
    val click: (Task) -> Unit,
    val title: (Task, String) -> Unit,
    val notes: (Task, String) -> Unit,
    val close: () -> Unit,
    val pickWhen: (Task) -> Unit,
    val pickDeadline: (Task) -> Unit,
    val schedule: (Task, When?) -> Unit,
    val deadline: (Task, LocalDate?) -> Unit,
    val reminder: (Task, LocalTime?) -> Unit,
    val select: (Task) -> Unit,
    val addItem: (Task, after: Long?, created: (Long) -> Unit) -> Unit,
    val pasteItems: (Task, after: Long, titles: List<String>, created: (Long) -> Unit) -> Unit,
    val editItem: (ChecklistItem, (ChecklistItem) -> ChecklistItem) -> Unit,
    val deleteItem: (ChecklistItem) -> Unit,
    val pickTags: (Task) -> Unit,
    val pickRepeat: (Task) -> Unit,
    val stopRepeat: (Task) -> Unit,
)

@Composable
fun TaskRow(
    task: Task,
    checklist: List<ChecklistItem>,
    tags: List<Tag>,
    subtitle: String?,
    open: Boolean,
    dimmed: () -> Float,
    dashed: Boolean,
    today: LocalDate,
    showWhen: Boolean,
    leaving: Boolean,
    selection: Boolean?,
    swipeEnabled: Boolean,
    actions: TaskActions,
    modifier: Modifier = Modifier,
    fresh: Boolean = false,
    flash: Boolean = false,
) {
    AnimatedVisibility(
        visible = !leaving,
        enter = EnterTransition.None,
        exit = shrinkVertically(tween(300), shrinkTowards = Alignment.Top) + fadeOut(tween(200)),
        modifier = modifier,
    ) {
        val schedule = stringResource(R.string.action_when)
        val select = stringResource(R.string.a11y_select)
        val tagsLabel = stringResource(R.string.tags_title)
        SwipeRow(
            enabled = swipeEnabled && !open && task.isOpen,
            onSwipeRight = { actions.pickWhen(task) },
            onSwipeLeft = { actions.select(task) },
            // The swipes do these too, but TalkBack can't swipe a single row.
            modifier = Modifier.semantics {
                if (task.isOpen && !open) {
                    customActions = listOf(
                        CustomAccessibilityAction(schedule) { actions.pickWhen(task); true },
                        CustomAccessibilityAction(select) { actions.select(task); true },
                        CustomAccessibilityAction(tagsLabel) { actions.pickTags(task); true },
                    )
                }
            },
        ) {
            TaskRowContent(task, checklist, tags, subtitle, open, dimmed, dashed, today, showWhen, selection, flash, actions)
            if (fresh && !open) FreshDot(Modifier.align(Alignment.CenterStart).padding(start = 5.dp))
        }
    }
}

@Composable
private fun TaskRowContent(
    task: Task,
    checklist: List<ChecklistItem>,
    tags: List<Tag>,
    subtitle: String?,
    open: Boolean,
    dimmed: () -> Float,
    dashed: Boolean,
    today: LocalDate,
    showWhen: Boolean,
    selection: Boolean?,
    flash: Boolean,
    actions: TaskActions,
) {
    val colors = Rydd.colors
    val spring by animateFloatAsState(if (open) 1f else 0f, OpenSpring)
    val highlight by animateFloatAsState(if (selection == true || flash) 1f else 0f, tween(if (selection == null && !flash) 700 else 160))
    // The spring overshoots, and a negative corner radius crashes.
    val progress = spring.coerceIn(0f, 1f)
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = (10 * progress).dp, vertical = (10 * progress).dp)
            .graphicsLayer {
                alpha = 1f - 0.62f * dimmed()
                shadowElevation = 18.dp.toPx() * progress
                shape = RoundedCornerShape((14 * progress).dp)
                ambientShadowColor = colors.scrim
                spotShadowColor = colors.scrim
            }
            .drawBehind {
                if (highlight > 0f) drawRect(colors.accentSoft, alpha = highlight)
                if (progress > 0f) {
                    drawRoundRect(colors.surface, cornerRadius = CornerRadius((14 * progress).dp.toPx()), alpha = progress)
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = if (open) null else LocalIndication.current,
                enabled = !open,
                onClick = { actions.click(task) },
            ),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 46.dp)
                .padding(start = (6 - 4 * progress).dp, end = 20.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box {
                var statusMenu by remember { mutableStateOf(false) }
                Checkbox(
                    state = when (task.status) {
                        TaskStatus.OPEN -> CheckState.Open
                        TaskStatus.COMPLETED -> CheckState.Checked
                        TaskStatus.CANCELED -> CheckState.Canceled
                    },
                    onToggle = { actions.toggle(task, it) },
                    dashed = dashed,
                    onLongPress = { statusMenu = true },
                )
                Menu(
                    expanded = statusMenu,
                    onDismiss = { statusMenu = false },
                    alignment = Alignment.TopStart,
                    offset = IntOffset(0, 120),
                    origin = TransformOrigin(0f, 0f),
                    items = buildList {
                        if (task.status != TaskStatus.COMPLETED) {
                            add(MenuItem(stringResource(R.string.action_complete), RyddIcons.Check) { actions.setStatus(task, TaskStatus.COMPLETED) })
                        }
                        if (task.status != TaskStatus.CANCELED) {
                            add(MenuItem(stringResource(R.string.action_cancel_task), RyddIcons.Close) { actions.setStatus(task, TaskStatus.CANCELED) })
                        }
                        if (task.status != TaskStatus.OPEN) {
                            add(MenuItem(stringResource(R.string.action_reopen), RyddIcons.Undo) { actions.setStatus(task, TaskStatus.OPEN) })
                        }
                    },
                )
            }
            Column(Modifier.weight(1f).padding(vertical = 12.dp)) {
                if (open) {
                    InlineField(
                        value = task.title,
                        onValueChange = { actions.title(task, it) },
                        placeholder = stringResource(R.string.task_untitled),
                        style = Rydd.type.body,
                        autoFocus = task.title.isEmpty(),
                        onDone = actions.close,
                        wrap = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    ClosedTitle(task, checklist, tags, today, showWhen)
                }
                if (!subtitle.isNullOrEmpty() && !open) {
                    Text(subtitle, style = Rydd.type.secondary, color = colors.inkTertiary, maxLines = 1)
                }
            }
            val deadline = task.deadline
            if (deadline != null && !open) {
                val due = deadline <= today
                Row(Modifier.padding(top = 15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(RyddIcons.DeadlineFilled, tint = if (due) colors.deadline else colors.inkTertiary, size = 12.dp)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        deadlineLabel(deadline, today),
                        style = Rydd.type.caption,
                        color = if (due) colors.deadline else colors.inkTertiary,
                    )
                }
            }
            AnimatedVisibility(
                visible = selection != null,
                enter = fadeIn(tween(160)) + expandHorizontally(spring(stiffness = 700f)),
                exit = fadeOut(tween(120)) + shrinkHorizontally(tween(160)),
            ) {
                SelectionMark(selection == true, Modifier.padding(start = 12.dp, top = 12.dp))
            }
        }
        AnimatedVisibility(
            visible = open,
            enter = expandVertically(spring(dampingRatio = 0.86f, stiffness = 420f), expandFrom = Alignment.Top) +
                fadeIn(tween(220, delayMillis = 60)),
            exit = shrinkVertically(spring(dampingRatio = 1f, stiffness = 600f), shrinkTowards = Alignment.Top) +
                fadeOut(tween(100)),
        ) {
            CardDetails(task, checklist, tags, today, actions)
        }
    }
}

@Composable
private fun ClosedTitle(task: Task, checklist: List<ChecklistItem>, tags: List<Tag>, today: LocalDate, showWhen: Boolean) {
    val colors = Rydd.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (showWhen) {
            when (val choice = task.whenChoice(today)) {
                When.Today -> Icon(RyddIcons.Today, tint = colors.today, size = 14.dp, modifier = Modifier.padding(end = 6.dp))
                When.Evening -> Icon(RyddIcons.Evening, tint = colors.evening, size = 13.dp, modifier = Modifier.padding(end = 6.dp))
                is When.On -> Text(
                    tagLabel(choice.date, today),
                    style = Rydd.type.caption,
                    color = colors.inkSecondary,
                    modifier = Modifier
                        .padding(end = 7.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(colors.sunken)
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                )
                else -> {}
            }
        }
        val faded by animateColorAsState(
            if (task.title.isEmpty() || !task.isOpen) colors.inkTertiary else colors.ink,
            tween(220),
        )
        Text(
            text = task.title.ifEmpty { stringResource(R.string.task_untitled) },
            color = faded,
            textDecoration = if (task.status == TaskStatus.CANCELED) TextDecoration.LineThrough else null,
            modifier = Modifier.weight(1f, fill = false),
        )
        for (tag in tags.take(2)) TagPill(tag.title, Modifier.padding(start = 6.dp))
        if (tags.size > 2) Text("+${tags.size - 2}", style = Rydd.type.caption, color = colors.inkTertiary, modifier = Modifier.padding(start = 4.dp))
        if (task.notes.isNotBlank()) {
            Icon(RyddIcons.Notes, tint = colors.inkTertiary, size = 14.dp, modifier = Modifier.padding(start = 6.dp))
        }
        if (task.repeat != null) {
            Icon(RyddIcons.Repeat, tint = colors.inkTertiary, size = 13.dp, modifier = Modifier.padding(start = 6.dp))
        }
        if (task.reminder != null && task.isOpen) {
            Icon(RyddIcons.Reminder, tint = colors.inkTertiary, size = 13.dp, modifier = Modifier.padding(start = 6.dp))
        }
        if (checklist.isNotEmpty()) {
            Icon(RyddIcons.Checklist, tint = colors.inkTertiary, size = 14.dp, modifier = Modifier.padding(start = 6.dp, end = 3.dp))
            Text("${checklist.count { it.done }}/${checklist.size}", style = Rydd.type.caption, color = colors.inkTertiary)
        }
    }
}

@Composable
private fun CardDetails(task: Task, checklist: List<ChecklistItem>, tags: List<Tag>, today: LocalDate, actions: TaskActions) {
    val colors = Rydd.colors
    var focusItem by remember { mutableStateOf<Long?>(null) }
    Column(Modifier.padding(start = 46.dp, end = 14.dp, bottom = 8.dp)) {
        InlineField(
            value = task.notes,
            onValueChange = { actions.notes(task, it) },
            placeholder = stringResource(R.string.notes_placeholder),
            style = Rydd.type.notes,
            color = colors.inkSecondary,
            singleLine = false,
            modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp).padding(end = 6.dp),
        )
        if (checklist.isNotEmpty()) {
            Box(Modifier.padding(start = 0.dp, bottom = 6.dp).offset(x = (-8).dp)) {
                ChecklistEditor(
                    items = checklist,
                    focusId = focusItem,
                    onFocusTaken = { focusItem = null },
                    onToggle = { item -> actions.editItem(item) { it.copy(done = !it.done) } },
                    onTitle = { item, title -> actions.editItem(item) { it.copy(title = title) } },
                    onAddAfter = { item -> actions.addItem(task, item.id) { focusItem = it } },
                    onPasteAfter = { item, titles -> actions.pasteItems(task, item.id, titles) { focusItem = it } },
                    onDelete = { item, previous ->
                        actions.deleteItem(item)
                        focusItem = previous?.id
                    },
                )
            }
        }
        if (tags.isNotEmpty()) {
            FlowRow(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { actions.pickTags(task) }
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(RyddIcons.Tag, tint = colors.inkTertiary, size = 17.dp, modifier = Modifier.padding(end = 4.dp))
                for (tag in tags) TagPill(tag.title)
            }
        }
        val choice = task.whenChoice(today)
        if (choice != null) {
            val (icon, tint, label) = when (choice) {
                When.Today -> Triple(RyddIcons.Today, colors.today, stringResource(R.string.when_today))
                When.Evening -> Triple(RyddIcons.Evening, colors.evening, stringResource(R.string.when_evening))
                When.Someday -> Triple(RyddIcons.Someday, colors.someday, stringResource(R.string.when_someday))
                is When.On -> Triple(RyddIcons.Upcoming, colors.upcoming, dayLabel(choice.date, today))
            }
            val reminder = task.reminder
            Attribute(
                icon,
                tint,
                if (reminder != null && choice != When.Someday) stringResource(R.string.when_with_time, label, timeLabel(reminder)) else label,
                onClick = { actions.pickWhen(task) },
                onClear = { actions.schedule(task, null) },
                trailingIcon = if (reminder != null) RyddIcons.Reminder else null,
            )
        }
        val rule = task.repeatRule
        if (rule != null) {
            Attribute(
                RyddIcons.Repeat,
                colors.inkSecondary,
                repeatSummary(rule),
                onClick = { actions.pickRepeat(task) },
                onClear = { actions.stopRepeat(task) },
            )
        }
        val deadline = task.deadline
        if (deadline != null) {
            Attribute(
                icon = RyddIcons.DeadlineFilled,
                tint = colors.deadline,
                label = stringResource(R.string.deadline_on, shortDate(deadline, today)),
                trailing = deadlineLabel(deadline, today),
                trailingColor = if (deadline <= today) colors.deadline else colors.inkTertiary,
                onClick = { actions.pickDeadline(task) },
                onClear = { actions.deadline(task, null) },
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            if (tags.isEmpty()) CardButton(RyddIcons.Tag, stringResource(R.string.tags_title)) { actions.pickTags(task) }
            if (checklist.isEmpty()) {
                CardButton(RyddIcons.Checklist, stringResource(R.string.a11y_checklist)) { actions.addItem(task, null) { focusItem = it } }
            }
            if (choice == null) CardButton(RyddIcons.Upcoming, stringResource(R.string.action_when)) { actions.pickWhen(task) }
            if (deadline == null) CardButton(RyddIcons.Deadline, stringResource(R.string.action_deadline)) { actions.pickDeadline(task) }
        }
    }
}

@Composable
private fun Attribute(
    icon: ImageVector,
    tint: Color,
    label: String,
    onClick: () -> Unit,
    onClear: () -> Unit,
    trailing: String? = null,
    trailingColor: Color = Rydd.colors.inkTertiary,
    trailingIcon: ImageVector? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .heightIn(min = 38.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, tint = tint, size = 17.dp)
        Spacer(Modifier.width(10.dp))
        Text(label, style = Rydd.type.bodyStrong, modifier = Modifier.weight(1f), maxLines = 1)
        if (trailing != null) Text(trailing, style = Rydd.type.secondary, color = trailingColor)
        if (trailingIcon != null) Icon(trailingIcon, tint = Rydd.colors.inkTertiary, size = 15.dp)
        Box(
            Modifier
                .size(36.dp)
                .clip(CircleShape)
                .clickable(onClick = onClear),
            contentAlignment = Alignment.Center,
        ) {
            Icon(RyddIcons.Close, tint = Rydd.colors.inkTertiary, size = 15.dp)
        }
    }
}

@Composable
private fun CardButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(onClickLabel = label, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, tint = Rydd.colors.inkTertiary, size = 20.dp)
    }
}

@Composable
private fun SelectionMark(selected: Boolean, modifier: Modifier = Modifier) {
    val colors = Rydd.colors
    val fill by animateFloatAsState(if (selected) 1f else 0f, spring(dampingRatio = 0.55f, stiffness = 800f))
    Box(
        modifier
            .size(22.dp)
            .drawBehind {
                val radius = size.minDimension / 2
                if (fill < 1f) {
                    drawCircle(colors.checkbox, radius - 0.8.dp.toPx(), style = Stroke(1.6.dp.toPx()))
                }
                if (fill > 0f) drawCircle(colors.accent, radius * fill.coerceIn(0f, 1.1f))
            },
        contentAlignment = Alignment.Center,
    ) {
        if (selected) Icon(RyddIcons.Check, tint = colors.onAccent, size = 14.dp)
    }
}

// Not editable, it isn't a real to-do yet.
@Composable
fun RepeatRow(task: Task, modifier: Modifier = Modifier) {
    val colors = Rydd.colors
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 46.dp)
            .padding(start = 6.dp, end = 20.dp)
            .graphicsLayer { alpha = 0.5f },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(CheckState.Open, onToggle = {}, dashed = true)
        Text(
            task.title.ifEmpty { stringResource(R.string.task_untitled) },
            color = colors.inkSecondary,
            modifier = Modifier.weight(1f, fill = false),
            maxLines = 1,
        )
        Icon(RyddIcons.Repeat, tint = colors.inkTertiary, size = 13.dp, modifier = Modifier.padding(start = 6.dp))
    }
}

@Composable
private fun FreshDot(modifier: Modifier = Modifier) {
    val color = Rydd.colors.today
    Box(
        modifier
            .size(6.dp)
            .drawBehind { drawCircle(color) },
    )
}

@ThemePreviews
@Composable
private fun TaskRowPreview() {
    val actions = TaskActions(
        toggle = { _, _ -> },
        setStatus = { _, _ -> },
        click = {},
        title = { _, _ -> },
        notes = { _, _ -> },
        close = {},
        pickWhen = {},
        pickDeadline = {},
        schedule = { _, _ -> },
        deadline = { _, _ -> },
        reminder = { _, _ -> },
        select = {},
        addItem = { _, _, _ -> },
        pasteItems = { _, _, _, _ -> },
        editItem = { _, _ -> },
        deleteItem = {},
        pickTags = {},
        pickRepeat = {},
        stopRepeat = {},
    )
    PreviewSurface {
        Column {
            TaskRow(
                task = Task(id = 1, title = "Buy milk"),
                checklist = emptyList(),
                tags = emptyList(),
                subtitle = null,
                open = false,
                dimmed = { 0f },
                dashed = false,
                today = LocalDate.now(),
                showWhen = false,
                leaving = false,
                selection = null,
                swipeEnabled = false,
                actions = actions,
            )
            TaskRow(
                task = Task(id = 2, title = "Call the dentist", notes = "Ask for a morning slot", deadline = LocalDate.now().plusDays(2)),
                checklist = emptyList(),
                tags = emptyList(),
                subtitle = null,
                open = false,
                dimmed = { 0f },
                dashed = false,
                today = LocalDate.now(),
                showWhen = false,
                leaving = false,
                selection = null,
                swipeEnabled = false,
                actions = actions,
            )
            TaskRow(
                task = Task(id = 3, title = "Book flights to Bergen", status = TaskStatus.COMPLETED),
                checklist = emptyList(),
                tags = emptyList(),
                subtitle = null,
                open = false,
                dimmed = { 0f },
                dashed = false,
                today = LocalDate.now(),
                showWhen = false,
                leaving = false,
                selection = null,
                swipeEnabled = false,
                actions = actions,
            )
        }
    }
}

@ThemePreviews
@Composable
private fun OpenTaskPreview() {
    val actions = TaskActions(
        toggle = { _, _ -> },
        setStatus = { _, _ -> },
        click = {},
        title = { _, _ -> },
        notes = { _, _ -> },
        close = {},
        pickWhen = {},
        pickDeadline = {},
        schedule = { _, _ -> },
        deadline = { _, _ -> },
        reminder = { _, _ -> },
        select = {},
        addItem = { _, _, _ -> },
        pasteItems = { _, _, _, _ -> },
        editItem = { _, _ -> },
        deleteItem = {},
        pickTags = {},
        pickRepeat = {},
        stopRepeat = {},
    )
    PreviewSurface {
        TaskRow(
            task = Task(id = 1, title = "Fix the garden gate", notes = "The bottom hinge is loose. Longer screws from the hardware store."),
            checklist = emptyList(),
            tags = emptyList(),
            subtitle = null,
            open = true,
            dimmed = { 0f },
            dashed = false,
            today = LocalDate.now(),
            showWhen = false,
            leaving = false,
            selection = null,
            swipeEnabled = false,
            actions = actions,
        )
    }
}
