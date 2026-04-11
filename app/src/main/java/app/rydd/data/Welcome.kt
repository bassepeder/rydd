package app.rydd.data

import android.content.Context
import androidx.room.withTransaction
import app.rydd.R
import java.time.LocalDate

suspend fun RyddDatabase.welcome(context: Context, today: LocalDate) = withTransaction {
    val projectId = projects().insert(
        Project(title = context.getString(R.string.welcome_project), notes = context.getString(R.string.welcome_notes), sortOrder = 1.0),
    )
    val steps = listOf(
        R.string.welcome_open to R.string.welcome_open_notes,
        R.string.welcome_schedule to null,
        R.string.welcome_select to null,
        R.string.welcome_move to null,
        R.string.welcome_plus to null,
        R.string.welcome_search to null,
        R.string.welcome_cancel to null,
        R.string.welcome_dates to null,
    )
    steps.forEachIndexed { index, (title, notes) ->
        tasks().insert(
            Task(
                title = context.getString(title),
                notes = notes?.let(context::getString).orEmpty(),
                start = Start.ANYTIME,
                startDate = if (index == 0) today else null,
                projectId = projectId,
                sortOrder = index.toDouble(),
                todayOrder = index.toDouble(),
            ),
        )
    }
    tasks().insert(Task(title = context.getString(R.string.welcome_inbox), start = Start.INBOX, sortOrder = -1.0))
}
