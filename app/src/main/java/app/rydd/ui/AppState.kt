package app.rydd.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class AppState {
    // a to-do just made from home, for its list to open
    var pendingOpen by mutableStateOf<Long?>(null)
}
