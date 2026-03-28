package app.rydd.ui.list

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.rydd.R
import app.rydd.calendar.CalendarEvent
import app.rydd.data.Project
import app.rydd.data.SectionHeader
import app.rydd.ui.components.Icon
import app.rydd.ui.components.ProgressPie
import app.rydd.ui.components.RyddIcons
import app.rydd.ui.components.Text
import app.rydd.ui.format.capitalized
import app.rydd.ui.theme.PreviewSurface
import app.rydd.ui.theme.Rydd
import app.rydd.ui.theme.ThemePreviews
import java.time.LocalDate
import java.time.format.TextStyle

@Composable
fun SectionHeaderRow(
    header: SectionHeader,
    today: LocalDate,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    events: List<CalendarEvent> = emptyList(),
    onOpenEvent: (CalendarEvent) -> Unit = {},
) {
    Column(
        modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(start = 20.dp, end = 20.dp, top = 26.dp),
    ) {
        when (header) {
            SectionHeader.Evening -> Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(RyddIcons.Evening, tint = Rydd.colors.evening, size = 18.dp)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.section_evening), style = Rydd.type.section)
            }
            is SectionHeader.Day -> Row(verticalAlignment = Alignment.Bottom) {
                Text(header.date.dayOfMonth.toString(), style = Rydd.type.dayNumber)
                Spacer(Modifier.width(8.dp))
                Text(
                    dayName(header.date, today),
                    style = Rydd.type.bodyStrong,
                    color = Rydd.colors.inkSecondary,
                    modifier = Modifier.padding(bottom = 3.dp),
                )
            }
            is SectionHeader.ProjectGroup -> Row(verticalAlignment = Alignment.CenterVertically) {
                ProgressPie(header.progress, size = 16.dp, color = Rydd.colors.inkSecondary)
                Spacer(Modifier.width(8.dp))
                Text(
                    header.project.title.ifEmpty { stringResource(R.string.project_untitled) },
                    style = Rydd.type.section,
                    maxLines = 1,
                )
            }
            is SectionHeader.AreaGroup -> Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(RyddIcons.Area, tint = Rydd.colors.inkSecondary, size = 16.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    header.area.title.ifEmpty { stringResource(R.string.area_untitled) },
                    style = Rydd.type.section,
                    maxLines = 1,
                )
            }
            is SectionHeader.HeadingGroup -> Text(
                header.heading.title.ifEmpty { stringResource(R.string.heading_untitled) },
                style = Rydd.type.section,
                color = Rydd.colors.accent,
            )
            is SectionHeader.Later -> Toggle(
                if (header.expanded) stringResource(R.string.later_hide) else pluralStringResource(R.plurals.later_show, header.count, header.count),
                header.expanded,
            )
            is SectionHeader.Logged -> Toggle(
                if (header.expanded) stringResource(R.string.logged_hide) else pluralStringResource(R.plurals.logged_show, header.count, header.count),
                header.expanded,
            )
            is SectionHeader.RestOfMonth -> Text(
                stringResource(R.string.upcoming_rest_of, monthName(header.month, today, withYear = false, standalone = false)),
                style = Rydd.type.dayNumber,
            )
            is SectionHeader.Month -> Text(monthName(header.month, today, withYear = false), style = Rydd.type.dayNumber)
            is SectionHeader.Year -> Text(header.year.toString(), style = Rydd.type.dayNumber)
            is SectionHeader.LoggedDay -> Text(
                if (header.date == today) stringResource(R.string.day_today) else stringResource(R.string.day_yesterday),
                style = Rydd.type.section,
            )
            is SectionHeader.LoggedMonth -> Text(monthName(header.month, today), style = Rydd.type.section)
        }
        if (events.isNotEmpty()) EventLines(events, onOpenEvent, Modifier.padding(top = 6.dp))
        if (header !is SectionHeader.Later && header !is SectionHeader.Logged) {
            Spacer(Modifier.height(6.dp))
            Spacer(Modifier.fillMaxWidth().height(1.dp).background(Rydd.colors.separator))
        } else {
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
fun dayName(date: LocalDate, today: LocalDate): String = when (date) {
    today -> stringResource(R.string.day_today)
    today.plusDays(1) -> stringResource(R.string.day_tomorrow)
    else -> date.dayOfWeek.getDisplayName(TextStyle.FULL, LocalConfiguration.current.locales[0])
        .capitalized(LocalConfiguration.current.locales[0])
}

@Composable
private fun monthName(month: LocalDate, today: LocalDate, withYear: Boolean = true, standalone: Boolean = true): String {
    val locale = LocalConfiguration.current.locales[0]
    val name = month.month.getDisplayName(TextStyle.FULL_STANDALONE, locale).let { if (standalone) it.capitalized(locale) else it }
    return if (month.year == today.year || !withYear) name else "$name ${month.year}"
}

@Composable
private fun Toggle(label: String, expanded: Boolean) {
    val turn by animateFloatAsState(if (expanded) 90f else 0f, spring(dampingRatio = 0.8f, stiffness = 600f))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = Rydd.type.secondary, color = Rydd.colors.inkTertiary)
        Icon(RyddIcons.Chevron, tint = Rydd.colors.inkTertiary, size = 14.dp, modifier = Modifier.padding(start = 4.dp).rotate(turn))
    }
}

@ThemePreviews
@Composable
private fun SectionHeadersPreview() {
    val today = LocalDate.now()
    PreviewSurface {
        Column {
            SectionHeaderRow(header = SectionHeader.Evening, today = today)
            SectionHeaderRow(header = SectionHeader.Day(today.plusDays(1)), today = today)
            SectionHeaderRow(header = SectionHeader.Day(today.plusDays(4)), today = today)
            SectionHeaderRow(
                header = SectionHeader.ProjectGroup(Project(id = 1, title = "Garden shed"), 0.4f),
                today = today,
            )
        }
    }
}
