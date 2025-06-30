package app.rydd

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.rydd.ui.components.Text
import app.rydd.ui.theme.Rydd
import app.rydd.ui.theme.RyddTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            RyddTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Rydd.colors.canvas),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Rydd", style = Rydd.type.largeTitle)
                }
            }
        }
    }
}
