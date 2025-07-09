package app.rydd.ui.list

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.rydd.R
import app.rydd.data.Start
import app.rydd.data.Store
import app.rydd.data.Task
import app.rydd.ui.components.PlusButton
import app.rydd.ui.components.RyddIcons
import app.rydd.ui.theme.Rydd
import kotlinx.coroutines.launch

@Composable
fun InboxScreen(store: Store) {
    val active by store.active.collectAsStateWithLifecycle()
    val inbox = active.orEmpty().filter { it.isOpen && it.start == Start.INBOX }
    var editing by rememberSaveable { mutableStateOf<Long?>(null) }
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current

    fun stopEditing() {
        val id = editing ?: return
        editing = null
        focus.clearFocus()
        if (inbox.firstOrNull { it.id == id }?.title?.isBlank() == true) store.delete(id)
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Rydd.colors.canvas)
            .imePadding(),
    ) {
        val insets = WindowInsets.systemBars.asPaddingValues()
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = insets.calculateTopPadding(), bottom = 120.dp),
        ) {
            item { ListHeader(stringResource(R.string.list_inbox), RyddIcons.Inbox, Rydd.colors.accent) }
            items(inbox, key = { it.id }) { task ->
                TaskRow(
                    task = task,
                    editing = editing == task.id,
                    onToggle = { store.setCompleted(task.id, it) },
                    onClick = {
                        stopEditing()
                        editing = task.id
                    },
                    onRename = { store.rename(task.id, it) },
                    onDoneEditing = ::stopEditing,
                    modifier = Modifier.animateItem(),
                )
            }
        }
        PlusButton(
            onClick = {
                stopEditing()
                scope.launch { editing = store.add(Task()) }
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(20.dp),
        )
    }
}
