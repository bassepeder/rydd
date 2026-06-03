package app.rydd

import android.app.Application
import app.rydd.calendar.CalendarEvents
import app.rydd.data.Lists
import app.rydd.data.RyddDatabase
import app.rydd.data.Store
import app.rydd.reminders.Reminders
import app.rydd.settings.Settings
import app.rydd.ui.Shortcut
import app.rydd.widget.refreshWidgets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

class RyddApp : Application() {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val store by lazy { Store(RyddDatabase.create(this), scope) }
    val reminders by lazy { Reminders(this, store, scope) }
    val settings by lazy { Settings(this, scope) }
    val calendar by lazy { CalendarEvents(this) }

    // From tapping a reminder.
    val openTask = MutableStateFlow<Long?>(null)
    val openToday = MutableStateFlow(false)
    val shortcuts = MutableSharedFlow<Shortcut>(extraBufferCapacity = 4)

    @OptIn(FlowPreview::class)
    override fun onCreate() {
        super.onCreate()
        reminders.start()
        scope.launch { if (settings.firstLaunch()) store.welcome(this@RyddApp) }
        scope.launch {
            combine(store.snapshot.filterNotNull(), store.today, settings.prefs) { snapshot, today, prefs ->
                Lists.today(snapshot, today) to prefs.logging
            }
                .distinctUntilChanged()
                .debounce(400)
                .collect { refreshWidgets(this@RyddApp) }
        }
    }
}
