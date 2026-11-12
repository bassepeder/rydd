package app.rydd.ui.schedule

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.rydd.ui.components.Icon
import app.rydd.ui.components.RyddIcons
import app.rydd.ui.components.Text
import app.rydd.ui.theme.PreviewSurface
import app.rydd.ui.theme.Rydd
import app.rydd.ui.theme.ThemePreviews
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters

private const val WEEKS = 52
private val CellHeight = 42.dp

@Composable
fun CalendarGrid(
    today: LocalDate,
    selected: LocalDate?,
    includeToday: Boolean,
    onPick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val firstDay = Rydd.weekStart
    val start = remember(today, firstDay) { today.with(TemporalAdjusters.previousOrSame(firstDay)) }
    val colors = Rydd.colors

    Column(modifier) {
        Row(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
            for (i in 0 until 7) {
                Text(
                    firstDay.plus(i.toLong()).getDisplayName(TextStyle.NARROW, locale),
                    style = Rydd.type.caption,
                    color = colors.inkTertiary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        // fewer weeks in a short window (landscape, split screen)
        val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
        val rows = if (windowHeight < 600.dp) 3 else 5
        LazyColumn(Modifier.fillMaxWidth().height(CellHeight * rows)) {
            items((0 until WEEKS).toList(), key = { it }) { week ->
                Row(Modifier.fillMaxWidth().height(CellHeight)) {
                    for (i in 0 until 7) {
                        val date = start.plusDays(week * 7L + i)
                        Box(Modifier.weight(1f).height(CellHeight), contentAlignment = Alignment.Center) {
                            if (date >= today) DayCell(date, today, date == selected, includeToday, onPick)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(date: LocalDate, today: LocalDate, selected: Boolean, includeToday: Boolean, onPick: (LocalDate) -> Unit) {
    val colors = Rydd.colors
    val locale = LocalConfiguration.current.locales[0]
    val clickable = date > today || includeToday
    Box(
        Modifier.clickable(
            enabled = clickable,
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
        ) { onPick(date) },
        contentAlignment = Alignment.Center,
    ) {
        DayDot(selected) {
            when {
                date == today -> Icon(RyddIcons.Today, tint = if (selected) colors.onAccent else colors.today, size = 20.dp)
                date.dayOfMonth == 1 -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        date.month.getDisplayName(TextStyle.SHORT, locale).trimEnd('.'),
                        style = Rydd.type.caption.copy(fontSize = 9.sp, lineHeight = 10.sp),
                        color = if (selected) colors.onAccent else colors.upcoming,
                    )
                    Text("1", style = Rydd.type.bodyStrong.copy(lineHeight = 16.sp), color = if (selected) colors.onAccent else colors.ink)
                }
                else -> Text(
                    date.dayOfMonth.toString(),
                    style = Rydd.type.bodyStrong,
                    color = if (selected) colors.onAccent else colors.ink,
                )
            }
        }
    }
}

@ThemePreviews
@Composable
private fun CalendarGridPreview() {
    val today = LocalDate.now()
    PreviewSurface {
        CalendarGrid(
            today = today,
            selected = today.plusDays(3),
            includeToday = true,
            onPick = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}
