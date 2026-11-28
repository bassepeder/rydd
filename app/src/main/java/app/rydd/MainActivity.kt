package app.rydd

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.rydd.reminders.ReminderReceiver
import app.rydd.settings.Appearance
import app.rydd.ui.RyddRoot
import app.rydd.ui.shortcutFor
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
            DisposableEffect(dark) {
                val bars = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
                onDispose {}
            }
            RyddTheme(dark = dark, black = prefs.black, weekStart = prefs.weekStart) {
                RyddRoot(app.store, app.settings, app.calendar, app.sync, app.openTask, app.openToday, app.shortcuts)
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val shortcut = shortcutFor(keyCode, event) ?: return super.onKeyDown(keyCode, event)
        return (application as RyddApp).shortcuts.tryEmit(shortcut)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(intent: Intent) {
        val app = application as RyddApp
        val id = intent.getLongExtra(ReminderReceiver.TaskId, -1)
        if (id > 0) app.openTask.value = id
        if (intent.getStringExtra("screen") == "today") app.openToday.value = true
    }
}
