package app.rydd.ui

import android.view.KeyEvent

enum class Shortcut { New, Find, Today, Evening, Someday, Delete }

// Ctrl only, plain keys are for typing
fun shortcutFor(keyCode: Int, event: KeyEvent): Shortcut? {
    if (!event.isCtrlPressed || event.repeatCount > 0) return null
    return when (keyCode) {
        KeyEvent.KEYCODE_N -> Shortcut.New
        KeyEvent.KEYCODE_F -> Shortcut.Find
        KeyEvent.KEYCODE_T -> Shortcut.Today
        KeyEvent.KEYCODE_E -> Shortcut.Evening
        KeyEvent.KEYCODE_O -> Shortcut.Someday
        KeyEvent.KEYCODE_DEL, KeyEvent.KEYCODE_FORWARD_DEL -> Shortcut.Delete
        else -> null
    }
}
