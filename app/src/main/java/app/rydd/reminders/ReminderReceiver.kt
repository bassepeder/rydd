package app.rydd.reminders

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.content.getSystemService
import app.rydd.MainActivity
import app.rydd.R
import app.rydd.RyddApp
import app.rydd.data.TaskStatus
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as RyddApp
        val id = intent.getLongExtra(TaskId, -1)
        val pending = goAsync()
        app.scope.launch {
            try {
                when (intent.action) {
                    Fire -> show(context, app, id)
                    Complete -> {
                        app.store.setStatus(listOf(id), TaskStatus.COMPLETED)
                        dismiss(context, id)
                    }
                    SnoozeHour -> {
                        val at = LocalDateTime.now().plusHours(1).truncatedTo(ChronoUnit.MINUTES)
                        app.store.snooze(id, at.toLocalDate(), at.toLocalTime())
                        dismiss(context, id)
                    }
                    SnoozeTomorrow -> {
                        app.store.snooze(id, LocalDate.now().plusDays(1), null)
                        dismiss(context, id)
                    }
                    Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED,
                    AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED ->
                        app.reminders.rescheduleAll()
                }
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun show(context: Context, app: RyddApp, id: Long) {
        val task = app.store.task(id) ?: return
        if (!task.isOpen || task.trashedAt != null) return
        val open = PendingIntent.getActivity(
            context,
            id.toInt(),
            Intent(context, MainActivity::class.java).putExtra(TaskId, id).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, ReminderChannel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(task.title.ifBlank { context.getString(R.string.task_untitled) })
            .setContentText(task.notes.lineSequence().firstOrNull { it.isNotBlank() })
            .setStyle(NotificationCompat.BigTextStyle().bigText(task.notes.ifBlank { null }))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setColor(context.getColor(R.color.launcher_background))
            .addAction(0, context.getString(R.string.notification_complete), action(context, Complete, 1, id))
            .addAction(0, context.getString(R.string.notification_snooze_hour), action(context, SnoozeHour, 2, id))
            .addAction(0, context.getString(R.string.notification_snooze_tomorrow), action(context, SnoozeTomorrow, 3, id))
            .build()
        try {
            context.getSystemService<NotificationManager>()!!.notify(id.toInt(), notification)
        } catch (e: SecurityException) {
            // notifications are off
        }
    }

    private fun action(context: Context, action: String, slot: Int, id: Long): PendingIntent = PendingIntent.getBroadcast(
        context,
        (id * 4 + slot).toInt(),
        Intent(context, ReminderReceiver::class.java).setAction(action).putExtra(TaskId, id),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun dismiss(context: Context, id: Long) {
        context.getSystemService<NotificationManager>()!!.cancel(id.toInt())
    }

    companion object {
        const val TaskId = "task"
        const val Fire = "app.rydd.reminder.FIRE"
        const val Complete = "app.rydd.reminder.COMPLETE"
        const val SnoozeHour = "app.rydd.reminder.SNOOZE_HOUR"
        const val SnoozeTomorrow = "app.rydd.reminder.SNOOZE_TOMORROW"
    }
}
