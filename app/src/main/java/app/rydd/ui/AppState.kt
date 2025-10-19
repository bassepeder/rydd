package app.rydd.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class Undo(val message: String, val undo: () -> Unit)

class AppState {
    // a to-do just made from home, for its list to open
    var pendingOpen by mutableStateOf<Long?>(null)

    // Focus its title once it shows up.
    var pendingHeading by mutableStateOf<Long?>(null)

    var undo by mutableStateOf<Undo?>(null)
        private set

    fun offerUndo(message: String, undo: () -> Unit) {
        this.undo = Undo(message, undo)
    }

    fun dismissUndo(which: Undo) {
        if (undo === which) undo = null
    }
}
