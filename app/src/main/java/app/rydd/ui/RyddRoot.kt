package app.rydd.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import app.rydd.data.Store
import app.rydd.ui.home.HomeScreen
import app.rydd.ui.list.ListScreen
import app.rydd.ui.nav.Screen
import app.rydd.ui.nav.StackHost
import app.rydd.ui.nav.rememberNavigator

@Composable
fun RyddRoot(store: Store) {
    val navigator = rememberNavigator()
    val app = remember { AppState() }
    StackHost(navigator) { screen ->
        when (screen) {
            Screen.Home -> HomeScreen(store, app, open = navigator::push)
            else -> ListScreen(screen, store, app, open = navigator::push, onBack = navigator::pop)
        }
    }
}
