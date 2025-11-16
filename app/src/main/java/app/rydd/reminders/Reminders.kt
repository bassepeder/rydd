package app.rydd.reminders

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.content.getSystemService
import app.rydd.R
import app.rydd.data.Snapshot
import app.rydd.data.Store
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.ZoneId

const val ReminderChannel = "reminders"

// Remembers what's scheduled in memory only. After a force stop, or a restore onto another phone,
// no alarms are left and a new process has to set them all again.
class Reminders(private val context: Context, private val store: Store, private val scope: CoroutineScope) {
    private val alarms = context.getSystemService<AlarmManager>()!!
    private val scheduled = mutableMapOf<Long, Long>()

    fun start() {
        createChannel()
        scope.launch {
            store.snapshot.filterNotNull()
                .map(::due)
                .distinctUntilChanged()
                .collect(::sync)
        }
    }

    // Alarms don't survive a reboot or a clock change. Inexact ones should also turn exact once that's allowed.
    fun rescheduleAll() {
        store.snapshot.value?.let { sync(due(it), all = true) }
    }

    private fun due(s: Snapshot): Map<Long, Long> {
        val now = System.currentTimeMillis()
        return s.tasks
            .filter { it.isOpen && it.reminder != null && it.startDate != null }
            .associate { task ->
                task.id to task.startDate!!.atTime(task.reminder).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            }
            .filterValues { it > now - 60_000 }
    }

    @Synchronized
    private fun sync(wanted: Map<Long, Long>, all: Boolean = false) {
        for (id in scheduled.keys - wanted.keys) alarms.cancel(pendingIntent(id))
        for ((id, at) in wanted) {
            if (!all && scheduled[id] == at) continue
            if (alarms.canScheduleExactAlarms()) {
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pendingIntent(id))
            } else {
                alarms.setWindow(AlarmManager.RTC_WAKEUP, at, 60_000, pendingIntent(id))
            }
        }
        scheduled.clear()
        scheduled.putAll(wanted)
    }

    private fun pendingIntent(id: Long): PendingIntent = PendingIntent.getBroadcast(
        context,
        id.toInt(),
        Intent(context, ReminderReceiver::class.java).setAction(ReminderReceiver.Fire).putExtra(ReminderReceiver.TaskId, id),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun createChannel() {
        val channel = NotificationChannel(ReminderChannel, context.getString(R.string.notification_channel), NotificationManager.IMPORTANCE_HIGH)
        context.getSystemService<NotificationManager>()!!.createNotificationChannel(channel)
    }
}
