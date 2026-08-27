package app.rydd.settings

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek

enum class Appearance { SYSTEM, LIGHT, DARK }

enum class Logging { IMMEDIATELY, DAILY }

data class Prefs(
    val appearance: Appearance = Appearance.SYSTEM,
    val weekStart: DayOfWeek? = null,
    val logging: Logging = Logging.IMMEDIATELY,
    // null until Today has been opened once
    val seenToday: Set<Long>? = null,
    val showCalendar: Boolean = false,
    val black: Boolean = false,
)

private val Context.dataStore by preferencesDataStore("settings")

class Settings(private val context: Context, private val scope: CoroutineScope) {
    private val appearanceKey = stringPreferencesKey("appearance")
    private val weekStartKey = stringPreferencesKey("week_start")
    private val loggingKey = stringPreferencesKey("logging")
    private val seenTodayKey = stringSetPreferencesKey("seen_today")
    private val calendarKey = booleanPreferencesKey("show_calendar")
    private val welcomedKey = booleanPreferencesKey("welcomed")
    private val blackKey = booleanPreferencesKey("black")

    // true only the first time on a fresh install
    suspend fun firstLaunch(): Boolean {
        var first = false
        context.dataStore.edit {
            first = it[welcomedKey] != true
            it[welcomedKey] = true
        }
        return first
    }

    val prefs: StateFlow<Prefs> = context.dataStore.data
        .map { stored ->
            Prefs(
                appearance = stored[appearanceKey]?.let { runCatching { Appearance.valueOf(it) }.getOrNull() } ?: Appearance.SYSTEM,
                weekStart = stored[weekStartKey]?.let { runCatching { DayOfWeek.valueOf(it) }.getOrNull() },
                logging = stored[loggingKey]?.let { runCatching { Logging.valueOf(it) }.getOrNull() } ?: Logging.IMMEDIATELY,
                seenToday = stored[seenTodayKey]?.mapNotNull { it.toLongOrNull() }?.toSet(),
                showCalendar = stored[calendarKey] ?: false,
                black = stored[blackKey] ?: false,
            )
        }
        .stateIn(scope, SharingStarted.Eagerly, Prefs())

    fun setAppearance(value: Appearance) = put { it[appearanceKey] = value.name }

    fun setWeekStart(value: DayOfWeek?) = put { if (value == null) it.remove(weekStartKey) else it[weekStartKey] = value.name }

    fun setLogging(value: Logging) = put { it[loggingKey] = value.name }

    fun setBlack(value: Boolean) = put { it[blackKey] = value }

    fun setShowCalendar(value: Boolean) = put { it[calendarKey] = value }

    fun setSeenToday(ids: Set<Long>) = put { it[seenTodayKey] = ids.map(Long::toString).toSet() }

    private fun put(change: (MutablePreferences) -> Unit) {
        scope.launch { context.dataStore.edit(change) }
    }
}
