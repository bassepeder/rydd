package app.rydd.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.rydd.data.Home
import app.rydd.data.Store
import app.rydd.data.home
import app.rydd.ui.components.UndoBar
import app.rydd.ui.home.HomeScreen
import app.rydd.ui.list.ListScreen
import app.rydd.ui.nav.Screen
import app.rydd.ui.nav.StackHost
import app.rydd.ui.nav.rememberNavigator
import app.rydd.ui.search.QuickFind

@Composable
fun RyddRoot(store: Store) {
    val navigator = rememberNavigator()
    val app = remember { AppState() }
    LaunchedEffect(navigator.top) { app.visited(navigator.top) }
    Box(Modifier.fillMaxSize()) {
        StackHost(navigator) { screen ->
            when (screen) {
                Screen.Home -> HomeScreen(store, app, open = navigator::push)
                else -> ListScreen(screen, store, app, open = navigator::push, onBack = navigator::pop)
            }
        }
        QuickFind(
            visible = app.quickFind,
            store = store,
            recent = app.recent.filter { it != navigator.top },
            onOpen = { screen ->
                app.quickFind = false
                if (screen != navigator.top) navigator.push(screen)
            },
            onOpenTask = { task ->
                app.quickFind = false
                app.pendingOpen = task.id
                val screen = screenFor(task.home(store.today.value))
                if (screen != navigator.top) navigator.push(screen)
            },
            onDismiss = { app.quickFind = false },
        )
        UndoBar(
            app,
            Modifier
                .align(Alignment.BottomStart)
                .navigationBarsPadding()
                .imePadding()
                .padding(start = 16.dp, end = 96.dp, bottom = 24.dp),
        )
    }
}

private fun screenFor(home: Home): Screen = when (home) {
    Home.Inbox -> Screen.Inbox
    Home.Today -> Screen.Today
    Home.Upcoming -> Screen.Upcoming
    Home.Anytime -> Screen.Anytime
    Home.Someday -> Screen.Someday
    Home.Logbook -> Screen.Logbook
    is Home.Project -> Screen.Project(home.id)
    is Home.Area -> Screen.Area(home.id)
}
