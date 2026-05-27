package app.rydd.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.rydd.ui.nav.Screen

class Undo(val message: String, val undo: () -> Unit)

class AppState {
    // a to-do just made from home, for its list to open
    var pendingOpen by mutableStateOf<Long?>(null)

    // Focus its title once it shows up.
    var pendingHeading by mutableStateOf<Long?>(null)

    var quickFind by mutableStateOf(false)

    // null on screens without shortcuts
    var onShortcut: ((Shortcut) -> Unit)? = null

    // Ask for notifications the first time a reminder is set.
    var askNotifications by mutableStateOf(false)

    val recent = mutableStateListOf<Screen>()

    fun visited(screen: Screen) {
        if (screen == Screen.Home) return
        recent.remove(screen)
        recent.add(0, screen)
        while (recent.size > 6) recent.removeAt(recent.lastIndex)
    }

    var undo by mutableStateOf<Undo?>(null)
        private set

    fun offerUndo(message: String, undo: () -> Unit) {
        this.undo = Undo(message, undo)
    }

    fun dismissUndo(which: Undo) {
        if (undo === which) undo = null
    }
}
