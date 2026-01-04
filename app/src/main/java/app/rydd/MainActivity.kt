package app.rydd

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.rydd.reminders.ReminderReceiver
import app.rydd.settings.Appearance
import app.rydd.ui.RyddRoot
import app.rydd.ui.theme.RyddTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val app = application as RyddApp
        handle(intent)
        setContent {
            val prefs by app.settings.prefs.collectAsStateWithLifecycle()
            val dark = when (prefs.appearance) {
                Appearance.SYSTEM -> isSystemInDarkTheme()
                Appearance.LIGHT -> false
                Appearance.DARK -> true
            }
            RyddTheme(dark = dark, weekStart = prefs.weekStart) {
                RyddRoot(app.store, app.settings, app.openTask)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(intent: Intent) {
        val id = intent.getLongExtra(ReminderReceiver.TaskId, -1)
        if (id > 0) (application as RyddApp).openTask.value = id
    }
}
