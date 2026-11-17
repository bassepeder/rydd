package app.rydd.ui.schedule

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import app.rydd.R
import app.rydd.data.DateParser
import app.rydd.data.Suggestion
import app.rydd.data.When
import app.rydd.ui.components.Icon
import app.rydd.ui.components.RyddIcons
import app.rydd.ui.components.Text
import app.rydd.ui.format.dayLabel
import app.rydd.ui.format.shortDate
import app.rydd.ui.format.timeLabel
import app.rydd.ui.theme.PreviewSurface
import app.rydd.ui.theme.Rydd
import app.rydd.ui.theme.ThemePreviews
import java.time.LocalDate
import java.time.LocalTime

enum class PickerMode { When, Deadline }

@Composable
fun WhenPicker(
    mode: PickerMode,
    current: When?,
    today: LocalDate,
    onPick: (When?) -> Unit,
    reminder: LocalTime? = null,
    onReminder: ((LocalTime?) -> Unit)? = null,
) {
    val colors = Rydd.colors
    val locale = LocalConfiguration.current.locales[0]
    val weekStart = Rydd.weekStart
    val parser = remember(locale, weekStart) { DateParser(locale, firstDayOfWeek = weekStart) }
    var query by remember { mutableStateOf("") }
    var editingReminder by remember { mutableStateOf(false) }
    var reminderTime by remember { mutableStateOf(reminder ?: nextHour()) }
    val suggestions = remember(query, today) {
        parser.suggest(query, today).filter { mode == PickerMode.When || it.choice is When.On || it.choice == When.Today }
    }
    fun pick(suggestion: Suggestion) {
        onPick(suggestion.choice)
        if (suggestion.time != null && onReminder != null && suggestion.choice != When.Someday) onReminder(suggestion.time)
    }
    val shape = RoundedCornerShape(18.dp)

    Column(
        Modifier
            .widthIn(max = 360.dp)
            .fillMaxWidth()
            .shadow(24.dp, shape, ambientColor = colors.scrim, spotColor = colors.scrim)
            .clip(shape)
            .background(colors.surface)
            .animateContentSize(spring(dampingRatio = 0.9f, stiffness = 600f))
            .padding(vertical = 14.dp),
    ) {
        Text(
            stringResource(
                when {
                    editingReminder -> R.string.reminder_title
                    mode == PickerMode.When -> R.string.when_title
                    else -> R.string.deadline_title
                },
            ),
            style = Rydd.type.title,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        if (editingReminder && onReminder != null) {
            ReminderEditor(
                time = reminderTime,
                onChange = { reminderTime = it },
                hasReminder = reminder != null,
                onRemove = { onReminder(null) },
                onSet = { onReminder(reminderTime) },
            )
            return@Column
        }
        SearchField(query, onQuery = { query = it }, onSubmit = { suggestions.firstOrNull()?.let(::pick) }, focusFirst = hardwareKeyboard())

        AnimatedContent(
            targetState = query.isBlank(),
            transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(100)) },
            label = "when-content",
        ) { browsing ->
            if (browsing) {
                Column {
                    if (mode == PickerMode.When) {
                        PickRow(RyddIcons.Today, colors.today, stringResource(R.string.when_today), current == When.Today) {
                            onPick(When.Today)
                        }
                        PickRow(RyddIcons.Evening, colors.evening, stringResource(R.string.when_evening), current == When.Evening) {
                            onPick(When.Evening)
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                    CalendarGrid(
                        today = today,
                        selected = (current as? When.On)?.date
                            ?: if (mode == PickerMode.Deadline && current == When.Today) today else null,
                        includeToday = mode == PickerMode.Deadline,
                        onPick = { onPick(if (it == today) When.Today else When.On(it)) },
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                    if (mode == PickerMode.When) {
                        Spacer(Modifier.height(6.dp))
                        PickRow(RyddIcons.Someday, colors.someday, stringResource(R.string.when_someday), current == When.Someday) {
                            onPick(When.Someday)
                        }
                    }
                }
            } else {
                Column(Modifier.heightIn(min = 120.dp)) {
                    if (suggestions.isEmpty()) {
                        Text(
                            stringResource(R.string.when_nothing),
                            style = Rydd.type.secondary,
                            color = colors.inkTertiary,
                            modifier = Modifier.padding(20.dp),
                        )
                    }
                    for (suggestion in suggestions) SuggestionRow(suggestion, today) { pick(suggestion) }
                }
            }
        }

        if (onReminder != null && query.isBlank() && current != When.Someday) {
            PickRow(
                RyddIcons.Reminder,
                colors.inkSecondary,
                reminder?.let { stringResource(R.string.reminder_at, timeLabel(it)) } ?: stringResource(R.string.reminder_add),
                selected = false,
            ) { editingReminder = true }
        }
        if (current != null) {
            Box(
                Modifier
                    .padding(start = 14.dp, end = 14.dp, top = 8.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.sunken)
                    .clickable { onPick(null) }
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.when_clear), style = Rydd.type.bodyStrong, color = colors.inkSecondary)
            }
        }
    }
}

@Composable
private fun SearchField(query: String, onQuery: (String) -> Unit, onSubmit: () -> Unit, focusFirst: Boolean) {
    val colors = Rydd.colors
    val focus = remember { FocusRequester() }
    LaunchedEffect(focusFirst) { if (focusFirst) focus.requestFocus() }
    Row(
        Modifier
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(colors.sunken)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(RyddIcons.Search, tint = colors.inkTertiary, size = 17.dp)
        Spacer(Modifier.width(8.dp))
        BasicTextField(
            value = query,
            onValueChange = onQuery,
            singleLine = true,
            textStyle = Rydd.type.body.copy(color = colors.ink),
            cursorBrush = SolidColor(colors.accent),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onSubmit() }),
            modifier = Modifier.weight(1f).focusRequester(focus),
            decorationBox = { inner ->
                Box {
                    if (query.isEmpty()) {
                        Text(stringResource(R.string.when_search), style = Rydd.type.body, color = colors.inkTertiary, maxLines = 1)
                    }
                    inner()
                }
            },
        )
    }
}

@Composable
private fun PickRow(icon: ImageVector, tint: Color, label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) Rydd.colors.accentSoft else Color.Transparent)
            .clickable(onClick = onClick)
            .heightIn(min = 44.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, tint = tint, size = 20.dp)
        Spacer(Modifier.width(12.dp))
        Text(label, style = Rydd.type.bodyStrong)
    }
}

@Composable
private fun SuggestionRow(suggestion: Suggestion, today: LocalDate, onClick: () -> Unit) {
    val colors = Rydd.colors
    val choice = suggestion.choice
    val (icon, tint) = when (choice) {
        When.Today -> RyddIcons.Today to colors.today
        When.Evening -> RyddIcons.Evening to colors.evening
        When.Someday -> RyddIcons.Someday to colors.someday
        is When.On -> RyddIcons.Upcoming to colors.upcoming
    }
    val label = when (choice) {
        When.Today -> stringResource(R.string.when_today)
        When.Evening -> stringResource(R.string.when_evening)
        When.Someday -> stringResource(R.string.when_someday)
        is When.On -> dayLabel(choice.date, today)
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 46.dp)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, tint = tint, size = 20.dp)
        Text(label, style = Rydd.type.bodyStrong, modifier = Modifier.weight(1f))
        val detail = listOfNotNull(
            (choice as? When.On)?.date?.let { shortDate(it, today) }?.takeIf { it != label },
            suggestion.time?.let { timeLabel(it) },
        ).joinToString(" · ")
        if (detail.isNotEmpty()) Text(detail, style = Rydd.type.secondary, color = colors.inkTertiary)
    }
}

@Composable
private fun ReminderEditor(
    time: LocalTime,
    onChange: (LocalTime) -> Unit,
    hasReminder: Boolean,
    onRemove: () -> Unit,
    onSet: () -> Unit,
) {
    val colors = Rydd.colors
    Column(Modifier.padding(top = 10.dp)) {
        TimeWheel(time, onChange)
        Row(Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (hasReminder) {
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.sunken)
                        .clickable(onClick = onRemove)
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(stringResource(R.string.reminder_remove), style = Rydd.type.bodyStrong, color = colors.inkSecondary) }
            }
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.accent)
                    .clickable(onClick = onSet)
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center,
            ) { Text(stringResource(R.string.reminder_set), style = Rydd.type.bodyStrong, color = colors.onAccent) }
        }
    }
}

private fun nextHour(): LocalTime = LocalTime.now().plusHours(1).withMinute(0).withSecond(0).withNano(0)

@Composable
internal fun DayDot(selected: Boolean, content: @Composable () -> Unit) {
    Box(
        Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (selected) Rydd.colors.accent else Color.Transparent),
        contentAlignment = Alignment.Center,
    ) { content() }
}

// With a keyboard attached, typing a date right away should just work, like on a computer.
@Composable
private fun hardwareKeyboard(): Boolean = LocalConfiguration.current.let {
    it.keyboard == Configuration.KEYBOARD_QWERTY && it.hardKeyboardHidden == Configuration.HARDKEYBOARDHIDDEN_NO
}

@ThemePreviews
@Composable
private fun WhenPickerPreview() {
    PreviewSurface {
        WhenPicker(
            mode = PickerMode.When,
            current = When.Today,
            today = LocalDate.now(),
            onPick = {},
        )
    }
}
