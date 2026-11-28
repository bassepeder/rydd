package app.rydd.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.rydd.calendar.CalendarEvents
import app.rydd.data.Home
import app.rydd.data.Store
import app.rydd.data.home
import app.rydd.settings.Settings
import app.rydd.sync.Sync
import app.rydd.ui.components.UndoBar
import app.rydd.ui.home.HomeScreen
import app.rydd.ui.list.ListScreen
import app.rydd.ui.nav.Screen
import app.rydd.ui.nav.StackHost
import app.rydd.ui.nav.rememberNavigator
import app.rydd.ui.search.QuickFind
import app.rydd.ui.settings.SettingsScreen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow

@Composable
fun RyddRoot(
    store: Store,
    settings: Settings,
    calendar: CalendarEvents,
    sync: Sync,
    openTask: MutableStateFlow<Long?>,
    openToday: MutableStateFlow<Boolean>,
    shortcuts: SharedFlow<Shortcut>,
) {
    val navigator = rememberNavigator()
    val app = remember { AppState() }
    LaunchedEffect(navigator.top) { app.visited(navigator.top) }

    val requested by openTask.collectAsStateWithLifecycle()
    LaunchedEffect(requested) {
        val id = requested ?: return@LaunchedEffect
        openTask.value = null
        val task = store.task(id) ?: return@LaunchedEffect
        app.quickFind = false
        app.pendingOpen = id
        val screen = screenFor(task.home(store.today.value))
        if (screen != navigator.top) navigator.push(screen)
    }

    val todayRequested by openToday.collectAsStateWithLifecycle()
    LaunchedEffect(todayRequested) {
        if (!todayRequested) return@LaunchedEffect
        openToday.value = false
        if (navigator.top != Screen.Today) navigator.push(Screen.Today)
    }

    LaunchedEffect(shortcuts) {
        shortcuts.collect { shortcut ->
            when {
                shortcut == Shortcut.Find -> app.quickFind = true
                app.quickFind -> {}
                else -> app.onShortcut?.invoke(shortcut)
            }
        }
    }

    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(app.askNotifications) {
        if (!app.askNotifications) return@LaunchedEffect
        app.askNotifications = false
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (Build.VERSION.SDK_INT >= 33 && !granted) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    Box(Modifier.fillMaxSize()) {
        StackHost(navigator) { screen ->
            when (screen) {
                Screen.Home -> HomeScreen(store, app, open = navigator::push)
                Screen.Settings -> SettingsScreen(settings, store, calendar, sync, onBack = navigator::pop)
                else -> ListScreen(screen, store, settings, calendar, app, open = navigator::push, onBack = navigator::pop)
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
