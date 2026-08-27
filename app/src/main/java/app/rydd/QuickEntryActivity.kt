package app.rydd

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import app.rydd.data.Start
import app.rydd.data.Task
import app.rydd.settings.Appearance
import app.rydd.ui.list.QuickEntry
import app.rydd.ui.theme.Rydd
import app.rydd.ui.theme.RyddTheme
import kotlinx.coroutines.launch

class QuickEntryActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val app = application as RyddApp
        val (title, notes) = shared(intent)
        setContent {
            val prefs by app.settings.prefs.collectAsStateWithLifecycle()
            val dark = when (prefs.appearance) {
                Appearance.SYSTEM -> isSystemInDarkTheme()
                Appearance.LIGHT -> false
                Appearance.DARK -> true
            }
            RyddTheme(dark = dark, black = prefs.black, weekStart = prefs.weekStart) {
                val shown = remember { MutableTransitionState(false).apply { targetState = true } }
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Rydd.colors.scrim)
                        .clickable(remember { MutableInteractionSource() }, indication = null) { finish() },
                ) {
                    AnimatedVisibility(
                        shown,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .systemBarsPadding()
                            .imePadding()
                            .padding(16.dp),
                        enter = fadeIn(tween(160)) +
                            scaleIn(spring(dampingRatio = 0.8f, stiffness = 600f), initialScale = 0.92f) +
                            slideInVertically(spring(dampingRatio = 0.85f, stiffness = 500f)) { it / 8 },
                    ) {
                        QuickEntry(initialTitle = title, initialNotes = notes) { newTitle, newNotes ->
                            if (newTitle.isBlank()) {
                                finish()
                                return@QuickEntry
                            }
                            lifecycleScope.launch {
                                app.store.add(Task(start = Start.INBOX, title = newTitle.trim(), notes = newNotes.trim()))
                                finish()
                            }
                        }
                    }
                }
            }
        }
    }

    // Links usually come with the page title as the subject.
    private fun shared(intent: Intent): Pair<String, String> {
        if (intent.action != Intent.ACTION_SEND) return "" to ""
        val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT)?.trim().orEmpty()
        val text = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
        return when {
            subject.isNotEmpty() -> subject to text
            '\n' !in text && text.length <= 120 -> text to ""
            else -> text.lineSequence().first().take(120) to text
        }
    }
}
