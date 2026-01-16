package app.rydd

import android.app.Application
import app.rydd.data.RyddDatabase
import app.rydd.data.Store
import app.rydd.reminders.Reminders
import app.rydd.settings.Settings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow

class RyddApp : Application() {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val store by lazy { Store(RyddDatabase.create(this), scope) }
    val reminders by lazy { Reminders(this, store, scope) }
    val settings by lazy { Settings(this, scope) }

    // From tapping a reminder.
    val openTask = MutableStateFlow<Long?>(null)
    val openToday = MutableStateFlow(false)

    override fun onCreate() {
        super.onCreate()
        reminders.start()
    }
}
