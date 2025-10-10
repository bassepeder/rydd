package app.rydd.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.rydd.data.Store
import app.rydd.ui.components.UndoBar
import app.rydd.ui.home.HomeScreen
import app.rydd.ui.list.ListScreen
import app.rydd.ui.nav.Screen
import app.rydd.ui.nav.StackHost
import app.rydd.ui.nav.rememberNavigator

@Composable
fun RyddRoot(store: Store) {
    val navigator = rememberNavigator()
    val app = remember { AppState() }
    Box(Modifier.fillMaxSize()) {
        StackHost(navigator) { screen ->
            when (screen) {
                Screen.Home -> HomeScreen(store, app, open = navigator::push)
                else -> ListScreen(screen, store, app, open = navigator::push, onBack = navigator::pop)
            }
        }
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
