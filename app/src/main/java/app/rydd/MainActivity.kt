package app.rydd

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.rydd.reminders.ReminderReceiver
import app.rydd.ui.RyddRoot
import app.rydd.ui.theme.RyddTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val store = (application as RyddApp).store
        handle(intent)
        setContent {
            RyddTheme {
                RyddRoot(store, (application as RyddApp).openTask)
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
