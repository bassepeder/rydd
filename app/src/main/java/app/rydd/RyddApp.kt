package app.rydd

import android.app.Application
import app.rydd.data.RyddDatabase
import app.rydd.data.Store
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class RyddApp : Application() {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val store by lazy { Store(RyddDatabase.create(this), scope) }
}
