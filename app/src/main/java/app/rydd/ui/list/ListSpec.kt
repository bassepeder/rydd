package app.rydd.ui.list

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import app.rydd.R
import app.rydd.data.Start
import app.rydd.data.Task
import app.rydd.ui.components.RyddIcons
import app.rydd.ui.nav.Screen
import app.rydd.ui.theme.Rydd
import java.time.LocalDate

data class ListSpec(
    @StringRes val title: Int?,
    val icon: ImageVector,
    val tint: @Composable () -> Color,
    @StringRes val empty: Int,
    val newTask: ((LocalDate) -> Task)? = null,
    val dashed: Boolean = false,
    val showWhen: Boolean = true,
)

fun specFor(screen: Screen): ListSpec = when (screen) {
    Screen.Inbox -> ListSpec(
        R.string.list_inbox, RyddIcons.Inbox, { Rydd.colors.accent }, R.string.empty_inbox,
        { Task(start = Start.INBOX) },
    )
    Screen.Today -> ListSpec(
        R.string.list_today, RyddIcons.Today, { Rydd.colors.today }, R.string.empty_today,
        { Task(start = Start.ANYTIME, startDate = it) }, showWhen = false,
    )
    Screen.Upcoming -> ListSpec(
        R.string.list_upcoming, RyddIcons.Upcoming, { Rydd.colors.upcoming }, R.string.empty_upcoming,
        { Task(start = Start.ANYTIME, startDate = it.plusDays(1)) }, showWhen = false,
    )
    Screen.Anytime -> ListSpec(
        R.string.list_anytime, RyddIcons.Anytime, { Rydd.colors.anytime }, R.string.empty_anytime,
        { Task(start = Start.ANYTIME) },
    )
    Screen.Someday -> ListSpec(
        R.string.list_someday, RyddIcons.Someday, { Rydd.colors.someday }, R.string.empty_someday,
        { Task(start = Start.SOMEDAY) }, dashed = true,
    )
    Screen.Logbook -> ListSpec(
        R.string.list_logbook, RyddIcons.Logbook, { Rydd.colors.logbook }, R.string.empty_logbook, showWhen = false,
    )
    Screen.Trash -> ListSpec(R.string.list_trash, RyddIcons.Trash, { Rydd.colors.trash }, R.string.empty_trash, showWhen = false)
    is Screen.Project -> ListSpec(
        null, RyddIcons.Project, { Rydd.colors.accent }, R.string.empty_project,
        { Task(start = Start.ANYTIME, projectId = screen.id) },
    )
    is Screen.Area -> ListSpec(
        null, RyddIcons.Area, { Rydd.colors.inkSecondary }, R.string.empty_area,
        { Task(start = Start.ANYTIME, areaId = screen.id) },
    )
    is Screen.Tag -> ListSpec(
        null, RyddIcons.Tag, { Rydd.colors.tag }, R.string.empty_tag,
        { Task(start = Start.ANYTIME) },
    )
    Screen.Deadlines -> ListSpec(R.string.list_deadlines, RyddIcons.DeadlineFilled, { Rydd.colors.deadline }, R.string.empty_deadlines)
    Screen.Repeating -> ListSpec(R.string.list_repeating, RyddIcons.Repeat, { Rydd.colors.inkSecondary }, R.string.empty_repeating)
    Screen.Home, Screen.Settings -> error("$screen isn't a list")
}
