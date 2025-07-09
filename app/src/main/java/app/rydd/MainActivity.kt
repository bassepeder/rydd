package app.rydd

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.rydd.ui.list.InboxScreen
import app.rydd.ui.theme.RyddTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val store = (application as RyddApp).store
        setContent {
            RyddTheme {
                InboxScreen(store)
            }
        }
    }
}
