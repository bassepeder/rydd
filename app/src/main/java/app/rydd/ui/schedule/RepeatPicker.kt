package app.rydd.ui.schedule

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.rydd.R
import app.rydd.data.RepeatRule
import app.rydd.data.RepeatUnit
import app.rydd.ui.components.Icon
import app.rydd.ui.components.RyddIcons
import app.rydd.ui.components.Text
import app.rydd.ui.components.rememberHaptics
import app.rydd.ui.theme.PreviewSurface
import app.rydd.ui.theme.Rydd
import app.rydd.ui.theme.ThemePreviews
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.time.temporal.WeekFields

@Composable
fun RepeatPicker(current: RepeatRule?, onSet: (RepeatRule?) -> Unit) {
    val colors = Rydd.colors
    val haptics = rememberHaptics()
    val locale = LocalConfiguration.current.locales[0]
    var rule by remember { mutableStateOf(current ?: RepeatRule()) }
    val shape = RoundedCornerShape(18.dp)

    Column(
        Modifier
            .widthIn(max = 360.dp)
            .fillMaxWidth()
            .shadow(24.dp, shape, ambientColor = colors.scrim, spotColor = colors.scrim)
            .clip(shape)
            .background(colors.surface)
            .animateContentSize(spring(dampingRatio = 0.9f, stiffness = 600f))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(stringResource(R.string.repeat_title), style = Rydd.type.title, modifier = Modifier.align(Alignment.CenterHorizontally))

        Segmented(
            options = listOf(stringResource(R.string.repeat_on_schedule), stringResource(R.string.repeat_after_completion)),
            selected = if (rule.afterCompletion) 1 else 0,
            onSelect = { rule = rule.copy(afterCompletion = it == 1) },
        )

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.repeat_every), style = Rydd.type.bodyStrong)
            Stepper(rule.interval, onChange = {
                haptics.tick()
                rule = rule.copy(interval = it)
            })
        }
        Segmented(
            options = RepeatUnit.entries.map { unitName(it, rule.interval) },
            selected = rule.unit.ordinal,
            onSelect = { rule = rule.copy(unit = RepeatUnit.entries[it]) },
        )

        if (rule.unit == RepeatUnit.WEEK && !rule.afterCompletion) {
            val first = WeekFields.of(locale).firstDayOfWeek
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                for (i in 0 until 7) {
                    val day = first.plus(i.toLong())
                    val on = day in rule.weekdays
                    val background by animateColorAsState(if (on) colors.accent else colors.sunken, tween(140))
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(background)
                            .clickable {
                                haptics.tick()
                                rule = rule.copy(weekdays = if (on) rule.weekdays - day else rule.weekdays + day)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            day.getDisplayName(TextStyle.NARROW, locale),
                            style = Rydd.type.bodyStrong,
                            color = if (on) colors.onAccent else colors.ink,
                        )
                    }
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(RyddIcons.Repeat, tint = colors.inkSecondary, size = 16.dp)
            Text(
                repeatSummary(rule),
                style = Rydd.type.secondary,
                color = colors.inkSecondary,
                modifier = Modifier.padding(start = 8.dp),
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (current != null) {
                Button(stringResource(R.string.repeat_stop), colors.sunken, colors.inkSecondary, Modifier.weight(1f)) { onSet(null) }
            }
            Button(stringResource(R.string.reminder_set), colors.accent, colors.onAccent, Modifier.weight(1f)) { onSet(rule) }
        }
    }
}

@Composable
fun repeatSummary(rule: RepeatRule): String {
    val locale = LocalConfiguration.current.locales[0]
    val every = when (rule.unit) {
        RepeatUnit.DAY -> pluralStringResource(R.plurals.repeat_every_day, rule.interval, rule.interval)
        RepeatUnit.WEEK -> pluralStringResource(R.plurals.repeat_every_week, rule.interval, rule.interval)
        RepeatUnit.MONTH -> pluralStringResource(R.plurals.repeat_every_month, rule.interval, rule.interval)
        RepeatUnit.YEAR -> pluralStringResource(R.plurals.repeat_every_year, rule.interval, rule.interval)
    }
    if (rule.afterCompletion) return stringResource(R.string.repeat_after_summary, every)
    if (rule.unit != RepeatUnit.WEEK || rule.weekdays.isEmpty()) return every
    val first = WeekFields.of(locale).firstDayOfWeek
    val days = (0 until 7).map { first.plus(it.toLong()) }.filter { it in rule.weekdays }
        .joinToString(", ") { it.getDisplayName(TextStyle.SHORT, locale) }
    return stringResource(R.string.repeat_on_days, every, days)
}

@Composable
private fun unitName(unit: RepeatUnit, count: Int): String = when (unit) {
    RepeatUnit.DAY -> pluralStringResource(R.plurals.repeat_unit_day, count)
    RepeatUnit.WEEK -> pluralStringResource(R.plurals.repeat_unit_week, count)
    RepeatUnit.MONTH -> pluralStringResource(R.plurals.repeat_unit_month, count)
    RepeatUnit.YEAR -> pluralStringResource(R.plurals.repeat_unit_year, count)
}

@Composable
private fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val colors = Rydd.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(colors.sunken)
            .padding(3.dp),
    ) {
        options.forEachIndexed { index, label ->
            val on = index == selected
            val background by animateColorAsState(if (on) colors.surface else colors.sunken, tween(160))
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(background)
                    .clickable { onSelect(index) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = Rydd.type.secondary,
                    color = if (on) colors.ink else colors.inkSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun Stepper(value: Int, onChange: (Int) -> Unit) {
    val colors = Rydd.colors
    Row(
        Modifier.clip(RoundedCornerShape(10.dp)).background(colors.sunken),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).clickable(enabled = value > 1) { onChange(value - 1) }, contentAlignment = Alignment.Center) {
            Text("−", style = Rydd.type.title, color = if (value > 1) colors.ink else colors.inkTertiary)
        }
        Text(value.toString(), style = Rydd.type.bodyStrong, modifier = Modifier.widthIn(min = 28.dp), textAlign = TextAlign.Center)
        Box(Modifier.size(40.dp).clickable(enabled = value < 99) { onChange(value + 1) }, contentAlignment = Alignment.Center) {
            Text("+", style = Rydd.type.title)
        }
    }
}

@Composable
private fun Button(
    label: String,
    background: Color,
    ink: Color,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(background)
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) { Text(label, style = Rydd.type.bodyStrong, color = ink) }
}

@ThemePreviews
@Composable
private fun RepeatPickerPreview() {
    PreviewSurface {
        RepeatPicker(
            current = RepeatRule(unit = RepeatUnit.WEEK, weekdays = setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY)),
            onSet = {},
        )
    }
}
