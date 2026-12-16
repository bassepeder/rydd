package app.rydd.settings

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.rydd.sync.SyncError
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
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
    val sync: SyncSetup? = null,
    val lastSync: Long? = null,
    val syncError: SyncError? = null,
)

enum class SyncKind { FOLDER, WEBDAV }

data class SyncSetup(val kind: SyncKind, val folder: String? = null, val url: String? = null, val user: String? = null)

private val Context.dataStore by preferencesDataStore("settings")

class Settings(private val context: Context, private val scope: CoroutineScope) {
    private val appearanceKey = stringPreferencesKey("appearance")
    private val weekStartKey = stringPreferencesKey("week_start")
    private val loggingKey = stringPreferencesKey("logging")
    private val seenTodayKey = stringSetPreferencesKey("seen_today")
    private val calendarKey = booleanPreferencesKey("show_calendar")
    private val welcomedKey = booleanPreferencesKey("welcomed")
    private val blackKey = booleanPreferencesKey("black")
    private val syncKindKey = stringPreferencesKey("sync_kind")
    private val syncFolderKey = stringPreferencesKey("sync_folder")
    private val syncUrlKey = stringPreferencesKey("sync_url")
    private val syncUserKey = stringPreferencesKey("sync_user")
    private val syncPasswordKey = stringPreferencesKey("sync_password")
    private val syncLastKey = longPreferencesKey("sync_last")
    private val syncErrorKey = stringPreferencesKey("sync_error")
    private val syncWrittenKey = stringPreferencesKey("sync_written")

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
                sync = stored[syncKindKey]?.let { kind ->
                    runCatching { SyncKind.valueOf(kind) }.getOrNull()?.let { SyncSetup(it, stored[syncFolderKey], stored[syncUrlKey], stored[syncUserKey]) }
                },
                lastSync = stored[syncLastKey],
                syncError = stored[syncErrorKey]?.let { runCatching { SyncError.valueOf(it) }.getOrNull() },
            )
        }
        .stateIn(scope, SharingStarted.Eagerly, Prefs())

    fun setAppearance(value: Appearance) = put { it[appearanceKey] = value.name }

    fun setWeekStart(value: DayOfWeek?) = put { if (value == null) it.remove(weekStartKey) else it[weekStartKey] = value.name }

    fun setLogging(value: Logging) = put { it[loggingKey] = value.name }

    fun setBlack(value: Boolean) = put { it[blackKey] = value }

    fun setShowCalendar(value: Boolean) = put { it[calendarKey] = value }

    fun setSeenToday(ids: Set<Long>) = put { it[seenTodayKey] = ids.map(Long::toString).toSet() }

    fun syncWithFolder(uri: String) = put {
        clearSync(it)
        it[syncKindKey] = SyncKind.FOLDER.name
        it[syncFolderKey] = uri
    }

    fun syncWithWebDav(url: String, user: String, password: String) = put {
        clearSync(it)
        it[syncKindKey] = SyncKind.WEBDAV.name
        it[syncUrlKey] = url
        it[syncUserKey] = user
        it[syncPasswordKey] = Secret.seal(password)
    }

    suspend fun syncPassword(): String? = context.dataStore.data.first()[syncPasswordKey]?.let(Secret::open)

    fun stopSync() = put(::clearSync)

    suspend fun synced(at: Long, written: String?, error: SyncError?) {
        context.dataStore.edit {
            it[syncLastKey] = at
            if (error != null) it[syncErrorKey] = error.name else it.remove(syncErrorKey)
            if (written != null) it[syncWrittenKey] = "$written:$at"
        }
    }

    suspend fun syncFailed(error: SyncError) {
        context.dataStore.edit { it[syncErrorKey] = error.name }
    }

    // the hash of what this phone last wrote, and when
    suspend fun lastWritten(): Pair<String, Long>? {
        val value = context.dataStore.data.first()[syncWrittenKey] ?: return null
        val (hash, at) = value.split(":", limit = 2).takeIf { it.size == 2 } ?: return null
        return at.toLongOrNull()?.let { hash to it }
    }

    private fun clearSync(prefs: MutablePreferences) {
        listOf(syncKindKey, syncFolderKey, syncUrlKey, syncUserKey, syncPasswordKey, syncErrorKey, syncWrittenKey).forEach { prefs.remove(it) }
        prefs.remove(syncLastKey)
    }

    private fun put(change: (MutablePreferences) -> Unit) {
        scope.launch { context.dataStore.edit(change) }
    }
}
