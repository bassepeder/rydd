package app.rydd.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.getSystemService
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import app.rydd.MainActivity
import app.rydd.QuickEntryActivity
import app.rydd.R
import app.rydd.RyddApp
import app.rydd.data.Lists
import app.rydd.data.Snapshot
import app.rydd.data.Task
import app.rydd.data.TaskStatus
import app.rydd.reminders.ReminderReceiver
import app.rydd.settings.Logging
import app.rydd.ui.theme.DarkColors
import app.rydd.ui.theme.LightColors
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.ZoneId

private val Canvas = ColorProvider(day = LightColors.canvas, night = DarkColors.surface)
private val Ink = ColorProvider(day = LightColors.ink, night = DarkColors.ink)
private val Faint = ColorProvider(day = LightColors.inkTertiary, night = DarkColors.inkTertiary)
private val Box = ColorProvider(day = LightColors.checkbox, night = DarkColors.checkbox)
private val Accent = ColorProvider(day = LightColors.accent, night = DarkColors.accent)
private val Sun = ColorProvider(day = LightColors.today, night = DarkColors.today)
private val Moon = ColorProvider(day = LightColors.evening, night = DarkColors.evening)
private val Due = ColorProvider(day = LightColors.deadline, night = DarkColors.deadline)
private val OnAccent = ColorProvider(day = LightColors.onAccent, night = DarkColors.onAccent)

class TodayWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as RyddApp
        val store = app.store
        store.snapshot.filterNotNull().first()
        provideContent {
            // Read inside the composition so a running widget session picks up changes by itself.
            val snapshot by store.snapshot.collectAsState()
            val today by store.today.collectAsState()
            val prefs by app.settings.prefs.collectAsState()
            // Same as the app: with daily logging, what was done today stays, ticked.
            val s = (snapshot ?: Snapshot.Empty).let { s ->
                if (prefs.logging != Logging.DAILY) {
                    s
                } else {
                    s.copy(kept = s.tasks.filter { it.completedAt?.atZone(ZoneId.systemDefault())?.toLocalDate() == today }.mapTo(HashSet()) { it.id })
                }
            }
            val sections = Lists.today(s, today)
            val day = sections.firstOrNull { it.header == null }?.tasks.orEmpty()
            val evening = sections.firstOrNull { it.header != null }?.tasks.orEmpty()
            Content(context, day, evening, today)
        }
    }

    @Composable
    private fun Content(context: Context, day: List<Task>, evening: List<Task>, today: LocalDate) {
        Column(
            GlanceModifier
                .fillMaxSize()
                .background(Canvas)
                .cornerRadius(22.dp)
                .padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 6.dp),
        ) {
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    GlanceModifier.defaultWeight().clickable(actionStartActivity(openToday(context))),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(ImageProvider(R.drawable.ic_widget_today), null, GlanceModifier.size(20.dp), colorFilter = ColorFilter.tint(Sun))
                    Spacer(GlanceModifier.width(8.dp))
                    Text(context.getString(R.string.list_today), style = TextStyle(color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold))
                    Spacer(GlanceModifier.width(8.dp))
                    Text((day + evening).count { it.isOpen }.toString(), style = TextStyle(color = Faint, fontSize = 14.sp))
                }
                Box(
                    GlanceModifier
                        .size(32.dp)
                        .cornerRadius(16.dp)
                        .background(Accent)
                        .clickable(actionStartActivity(Intent(context, QuickEntryActivity::class.java))),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(ImageProvider(R.drawable.ic_widget_plus), null, GlanceModifier.size(18.dp))
                }
            }
            Spacer(GlanceModifier.height(6.dp))
            if (day.isEmpty() && evening.isEmpty()) {
                Box(GlanceModifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(context.getString(R.string.empty_today), style = TextStyle(color = Faint, fontSize = 13.sp))
                }
                return@Column
            }
            LazyColumn {
                items(day, itemId = { it.id }) { task -> TaskLine(context, task, today) }
                if (evening.isNotEmpty()) {
                    item(itemId = -1L) {
                        Row(GlanceModifier.padding(top = 10.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                            Image(ImageProvider(R.drawable.ic_widget_evening), null, GlanceModifier.size(13.dp), colorFilter = ColorFilter.tint(Moon))
                            Spacer(GlanceModifier.width(6.dp))
                            Text(
                                context.getString(R.string.section_evening),
                                style = TextStyle(color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                            )
                        }
                    }
                    items(evening, itemId = { it.id }) { task -> TaskLine(context, task, today) }
                }
            }
        }
    }

    @Composable
    private fun TaskLine(context: Context, task: Task, today: LocalDate) {
        Row(GlanceModifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
            if (task.isOpen) {
                Image(
                    ImageProvider(R.drawable.ic_widget_box),
                    context.getString(R.string.notification_complete),
                    GlanceModifier.size(20.dp).clickable(actionRunCallback<CompleteTask>(actionParametersOf(TaskKey to task.id))),
                    colorFilter = ColorFilter.tint(Box),
                )
            } else {
                Box(
                    GlanceModifier.size(20.dp).clickable(actionRunCallback<ReopenTask>(actionParametersOf(TaskKey to task.id))),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        ImageProvider(R.drawable.ic_widget_box_filled),
                        context.getString(R.string.action_reopen),
                        GlanceModifier.size(20.dp),
                        colorFilter = ColorFilter.tint(if (task.status == TaskStatus.COMPLETED) Accent else Faint),
                    )
                    Image(ImageProvider(R.drawable.ic_widget_check), null, GlanceModifier.size(14.dp), colorFilter = ColorFilter.tint(OnAccent))
                }
            }
            Spacer(GlanceModifier.width(10.dp))
            Text(
                task.title.ifBlank { context.getString(R.string.task_untitled) },
                style = TextStyle(color = if (task.isOpen) Ink else Faint, fontSize = 14.sp),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight().clickable(actionStartActivity(openTask(context, task.id))),
            )
            if (task.deadline != null && task.deadline <= today) {
                Image(ImageProvider(R.drawable.ic_widget_flag), null, GlanceModifier.size(12.dp), colorFilter = ColorFilter.tint(Due))
            }
        }
    }

    private fun openToday(context: Context) =
        Intent(context, MainActivity::class.java).putExtra("screen", "today").addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)

    private fun openTask(context: Context, id: Long) =
        Intent(context, MainActivity::class.java).putExtra(ReminderReceiver.TaskId, id).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
}

private val TaskKey = ActionParameters.Key<Long>("task")

class CompleteTask : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val id = parameters[TaskKey] ?: return
        (context.applicationContext as RyddApp).store.setStatus(listOf(id), TaskStatus.COMPLETED)
    }
}

class ReopenTask : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val id = parameters[TaskKey] ?: return
        (context.applicationContext as RyddApp).store.setStatus(listOf(id), TaskStatus.OPEN)
    }
}

class TodayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = TodayWidget()

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        refreshAtMidnight(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        context.getSystemService<AlarmManager>()!!.cancel(midnight(context, intArrayOf()))
    }
}

suspend fun refreshWidgets(context: Context) {
    refreshAtMidnight(context)
    TodayWidget().updateAll(context)
}

// Nothing else wakes the widget when the day changes, so it would show yesterday until the app runs.
private fun refreshAtMidnight(context: Context) {
    val ids = AppWidgetManager.getInstance(context).getAppWidgetIds(ComponentName(context, TodayWidgetReceiver::class.java))
    if (ids.isEmpty()) return
    val at = LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    context.getSystemService<AlarmManager>()!!.setWindow(AlarmManager.RTC, at, 10 * 60_000L, midnight(context, ids))
}

private fun midnight(context: Context, ids: IntArray): PendingIntent = PendingIntent.getBroadcast(
    context,
    0,
    Intent(context, TodayWidgetReceiver::class.java)
        .setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids),
    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
)
