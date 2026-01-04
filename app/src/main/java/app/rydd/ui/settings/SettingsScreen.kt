package app.rydd.ui.settings

import android.app.AlarmManager
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.getSystemService
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.rydd.BuildConfig
import app.rydd.R
import app.rydd.settings.Appearance
import app.rydd.settings.Logging
import app.rydd.settings.Settings
import app.rydd.ui.components.RyddIcons
import app.rydd.ui.components.Segmented
import app.rydd.ui.components.Text
import app.rydd.ui.list.ListHeader
import app.rydd.ui.list.TopBar
import app.rydd.ui.list.TopBarHeight
import app.rydd.ui.theme.PreviewSurface
import app.rydd.ui.theme.Rydd
import app.rydd.ui.theme.ThemePreviews
import java.time.DayOfWeek
import java.time.format.TextStyle
import android.provider.Settings as SystemSettings

@Composable
fun SettingsScreen(settings: Settings, onBack: () -> Unit) {
    val colors = Rydd.colors
    val context = LocalContext.current
    val locale = context.resources.configuration.locales[0]
    val prefs by settings.prefs.collectAsStateWithLifecycle()
    val alarms = remember { context.getSystemService<AlarmManager>()!! }
    var exact by remember { mutableStateOf(alarms.canScheduleExactAlarms()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { exact = alarms.canScheduleExactAlarms() }

    Box(Modifier.fillMaxSize().background(colors.canvas)) {
        val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + TopBarHeight
        val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        LazyColumn(contentPadding = PaddingValues(top = top, bottom = bottom + 40.dp)) {
            item { ListHeader(stringResource(R.string.settings_title), RyddIcons.Settings, colors.inkSecondary) }

            item { Section(stringResource(R.string.settings_appearance)) }
            item {
                Segmented(
                    options = listOf(
                        stringResource(R.string.settings_appearance_system),
                        stringResource(R.string.settings_appearance_light),
                        stringResource(R.string.settings_appearance_dark),
                    ),
                    selected = prefs.appearance.ordinal,
                    onSelect = { settings.setAppearance(Appearance.entries[it]) },
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }

            item { Section(stringResource(R.string.settings_week_start)) }
            item {
                val choices = listOf(null, DayOfWeek.MONDAY, DayOfWeek.SUNDAY)
                Segmented(
                    options = choices.map { day ->
                        day?.getDisplayName(TextStyle.FULL_STANDALONE, locale) ?: stringResource(R.string.settings_week_start_auto)
                    },
                    selected = choices.indexOf(prefs.weekStart).coerceAtLeast(0),
                    onSelect = { settings.setWeekStart(choices[it]) },
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }

            item { Section(stringResource(R.string.settings_logging)) }
            item {
                Choice(stringResource(R.string.settings_logging_immediately), prefs.logging == Logging.IMMEDIATELY) {
                    settings.setLogging(Logging.IMMEDIATELY)
                }
            }
            item {
                Choice(stringResource(R.string.settings_logging_daily), prefs.logging == Logging.DAILY) {
                    settings.setLogging(Logging.DAILY)
                }
            }

            item { Section(stringResource(R.string.settings_reminders)) }
            item {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !exact) {
                            context.startActivity(
                                Intent(SystemSettings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")),
                            )
                        }
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                ) {
                    Text(stringResource(if (exact) R.string.settings_exact_on else R.string.settings_exact_off))
                    if (!exact) {
                        Text(stringResource(R.string.settings_exact_hint), style = Rydd.type.secondary, color = colors.inkTertiary)
                    }
                }
            }

            item { Section(stringResource(R.string.settings_about)) }
            item {
                Text(
                    stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                    color = colors.inkSecondary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                )
            }
        }
        TopBar(stringResource(R.string.settings_title), collapsed = false, onBack = onBack)
    }
}

@Composable
private fun Section(title: String) {
    Text(
        title,
        style = Rydd.type.caption,
        color = Rydd.colors.inkTertiary,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 26.dp, bottom = 10.dp),
    )
}

@Composable
private fun Choice(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = Rydd.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, modifier = Modifier.weight(1f))
        Box(
            Modifier
                .size(20.dp)
                .drawBehind {
                    drawCircle(if (selected) colors.accent else colors.checkbox, style = Stroke(1.6.dp.toPx()))
                    if (selected) drawCircle(colors.accent, radius = size.minDimension / 4)
                },
        )
    }
}

@ThemePreviews
@Composable
private fun SettingsRowsPreview() {
    PreviewSurface {
        Column {
            Section(title = stringResource(R.string.settings_logging))
            Choice(
                label = stringResource(R.string.settings_logging_immediately),
                selected = true,
                onClick = {},
            )
            Choice(
                label = stringResource(R.string.settings_logging_daily),
                selected = false,
                onClick = {},
            )
        }
    }
}
