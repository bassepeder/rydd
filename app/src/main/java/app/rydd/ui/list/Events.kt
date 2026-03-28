package app.rydd.ui.list

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.rydd.R
import app.rydd.calendar.CalendarEvent
import app.rydd.ui.components.Text
import app.rydd.ui.format.timeLabel
import app.rydd.ui.theme.PreviewSurface
import app.rydd.ui.theme.Rydd
import app.rydd.ui.theme.ThemePreviews
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun EventLines(events: List<CalendarEvent>, onOpen: (CalendarEvent) -> Unit, modifier: Modifier = Modifier) {
    val now = Instant.now()
    val zone = ZoneId.systemDefault()
    Column(modifier.fillMaxWidth()) {
        for (event in events) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onOpen(event) }
                    .heightIn(min = 30.dp)
                    .graphicsLayer { alpha = if (event.end < now) 0.45f else 1f },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .width(3.dp)
                        .height(16.dp)
                        .background(Color(event.color), RoundedCornerShape(2.dp)),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    if (event.allDay) stringResource(R.string.event_all_day) else timeLabel(event.begin.atZone(zone).toLocalTime()),
                    style = Rydd.type.caption,
                    color = Rydd.colors.inkSecondary,
                    modifier = Modifier.widthIn(min = 68.dp).padding(end = 8.dp),
                )
                Text(event.title.ifBlank { stringResource(R.string.event_untitled) }, style = Rydd.type.secondary, maxLines = 1)
            }
        }
    }
}

@ThemePreviews
@Composable
private fun EventLinesPreview() {
    val nine = LocalDate.now().atTime(9, 0).atZone(ZoneId.systemDefault()).toInstant()
    val events = listOf(
        CalendarEvent(1, "Standup", nine, nine.plusSeconds(15 * 60), allDay = false, color = 0xFF4A90D9.toInt()),
        CalendarEvent(2, "Mum's birthday", nine, nine, allDay = true, color = 0xFFE0745B.toInt()),
    )
    PreviewSurface {
        EventLines(events = events, onOpen = {}, modifier = Modifier.padding(16.dp))
    }
}
