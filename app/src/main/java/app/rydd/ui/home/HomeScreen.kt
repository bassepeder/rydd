package app.rydd.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.rydd.R
import app.rydd.data.Lists
import app.rydd.data.Store
import app.rydd.data.Task
import app.rydd.ui.AppState
import app.rydd.ui.components.Icon
import app.rydd.ui.components.PlusButton
import app.rydd.ui.components.RyddIcons
import app.rydd.ui.components.Text
import app.rydd.ui.nav.Screen
import app.rydd.ui.theme.PreviewSurface
import app.rydd.ui.theme.Rydd
import app.rydd.ui.theme.ThemePreviews
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(store: Store, app: AppState, open: (Screen) -> Unit) {
    val active by store.active.collectAsStateWithLifecycle()
    val today by store.today.collectAsStateWithLifecycle()
    val tasks = active.orEmpty()
    val colors = Rydd.colors
    val scope = rememberCoroutineScope()

    Box(
        Modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
        val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        LazyColumn(contentPadding = PaddingValues(top = top + 24.dp, bottom = 140.dp)) {
            item { HomeRow(stringResource(R.string.list_inbox), RyddIcons.Inbox, colors.accent, Lists.inbox(tasks).size) { open(Screen.Inbox) } }
            item { Spacer(Modifier.height(18.dp)) }
            item {
                val count = Lists.today(tasks, today).sumOf { it.tasks.size }
                HomeRow(stringResource(R.string.list_today), RyddIcons.Today, colors.today, count) { open(Screen.Today) }
            }
            item { HomeRow(stringResource(R.string.list_upcoming), RyddIcons.Upcoming, colors.upcoming) { open(Screen.Upcoming) } }
            item { HomeRow(stringResource(R.string.list_anytime), RyddIcons.Anytime, colors.anytime) { open(Screen.Anytime) } }
            item { HomeRow(stringResource(R.string.list_someday), RyddIcons.Someday, colors.someday) { open(Screen.Someday) } }
            item { Spacer(Modifier.height(18.dp)) }
            item { HomeRow(stringResource(R.string.list_logbook), RyddIcons.Logbook, colors.logbook) { open(Screen.Logbook) } }
        }
        PlusButton(
            onClick = {
                scope.launch {
                    app.pendingOpen = store.add(Task())
                    open(Screen.Inbox)
                }
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(20.dp),
        )
    }
}

@Composable
private fun HomeRow(title: String, icon: ImageVector, tint: Color, count: Int = 0, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, tint = tint, size = 22.dp)
        Spacer(Modifier.width(14.dp))
        Text(title, style = Rydd.type.bodyStrong, modifier = Modifier.weight(1f))
        if (count > 0) Text(count.toString(), style = Rydd.type.secondary, color = Rydd.colors.inkTertiary)
    }
}

@ThemePreviews
@Composable
private fun HomeScreenPreview() {
    PreviewSurface {
        Column(Modifier.padding(vertical = 12.dp)) {
            HomeRow(
                title = stringResource(R.string.list_inbox),
                icon = RyddIcons.Inbox,
                tint = Rydd.colors.accent,
                count = 3,
                onClick = {},
            )
            Spacer(Modifier.height(18.dp))
            HomeRow(
                title = stringResource(R.string.list_today),
                icon = RyddIcons.Today,
                tint = Rydd.colors.today,
                count = 4,
                onClick = {},
            )
            HomeRow(
                title = stringResource(R.string.list_upcoming),
                icon = RyddIcons.Upcoming,
                tint = Rydd.colors.upcoming,
                onClick = {},
            )
            HomeRow(
                title = stringResource(R.string.list_anytime),
                icon = RyddIcons.Anytime,
                tint = Rydd.colors.anytime,
                onClick = {},
            )
            HomeRow(
                title = stringResource(R.string.list_someday),
                icon = RyddIcons.Someday,
                tint = Rydd.colors.someday,
                onClick = {},
            )
            Spacer(Modifier.height(18.dp))
            HomeRow(
                title = stringResource(R.string.list_logbook),
                icon = RyddIcons.Logbook,
                tint = Rydd.colors.logbook,
                onClick = {},
            )
        }
    }
}
