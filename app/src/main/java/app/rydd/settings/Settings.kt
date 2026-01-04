package app.rydd.settings

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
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
)

private val Context.dataStore by preferencesDataStore("settings")

class Settings(private val context: Context, private val scope: CoroutineScope) {
    private val appearanceKey = stringPreferencesKey("appearance")
    private val weekStartKey = stringPreferencesKey("week_start")
    private val loggingKey = stringPreferencesKey("logging")

    val prefs: StateFlow<Prefs> = context.dataStore.data
        .map { stored ->
            Prefs(
                appearance = stored[appearanceKey]?.let { runCatching { Appearance.valueOf(it) }.getOrNull() } ?: Appearance.SYSTEM,
                weekStart = stored[weekStartKey]?.let { runCatching { DayOfWeek.valueOf(it) }.getOrNull() },
                logging = stored[loggingKey]?.let { runCatching { Logging.valueOf(it) }.getOrNull() } ?: Logging.IMMEDIATELY,
            )
        }
        .stateIn(scope, SharingStarted.Eagerly, Prefs())

    fun setAppearance(value: Appearance) = put { it[appearanceKey] = value.name }

    fun setWeekStart(value: DayOfWeek?) = put { if (value == null) it.remove(weekStartKey) else it[weekStartKey] = value.name }

    fun setLogging(value: Logging) = put { it[loggingKey] = value.name }

    private fun put(change: (MutablePreferences) -> Unit) {
        scope.launch { context.dataStore.edit(change) }
    }
}
