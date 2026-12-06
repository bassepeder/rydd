package app.rydd.calendar

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

data class CalendarEvent(
    val id: Long,
    val title: String,
    val begin: Instant,
    val end: Instant,
    val allDay: Boolean,
    val color: Int,
) {
    // All-day events are stored at midnight UTC, whatever the time zone they were made in.
    fun day(zone: ZoneId): LocalDate =
        if (allDay) begin.atZone(ZoneOffset.UTC).toLocalDate() else begin.atZone(zone).toLocalDate()
}

class CalendarEvents(private val context: Context) {
    fun allowed() = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    fun observe(from: LocalDate, days: Long): Flow<List<CalendarEvent>> = callbackFlow {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        if (allowed()) context.contentResolver.registerContentObserver(CalendarContract.Events.CONTENT_URI, true, observer)
        trySend(Unit)
        awaitClose { context.contentResolver.unregisterContentObserver(observer) }
    }
        .conflate()
        .map { query(from, days) }
        .flowOn(Dispatchers.IO)

    fun open(event: CalendarEvent) {
        val intent = Intent(Intent.ACTION_VIEW, ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, event.id))
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, event.begin.toEpochMilli())
            .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, event.end.toEpochMilli())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            // no calendar app
        }
    }

    private fun query(from: LocalDate, days: Long): List<CalendarEvent> {
        if (!allowed()) return emptyList()
        val zone = ZoneId.systemDefault()
        val begin = from.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = from.plusDays(days).atStartOfDay(zone).toInstant().toEpochMilli()
        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.DISPLAY_COLOR,
            CalendarContract.Instances.VISIBLE,
        )
        val events = mutableListOf<CalendarEvent>()
        try {
            CalendarContract.Instances.query(context.contentResolver, projection, begin, end)?.use { cursor ->
                while (cursor.moveToNext()) {
                    if (cursor.getInt(6) == 0) continue
                    events += CalendarEvent(
                        id = cursor.getLong(0),
                        title = cursor.getString(1).orEmpty(),
                        begin = Instant.ofEpochMilli(cursor.getLong(2)),
                        end = Instant.ofEpochMilli(cursor.getLong(3)),
                        allDay = cursor.getInt(4) == 1,
                        color = cursor.getInt(5),
                    )
                }
            }
        } catch (e: SecurityException) {
            // access was revoked after the check above
        }
        return events.sortedWith(compareByDescending<CalendarEvent> { it.allDay }.thenBy { it.begin })
    }
}
