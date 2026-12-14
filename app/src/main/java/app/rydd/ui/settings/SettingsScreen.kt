package app.rydd.ui.settings

import android.Manifest
import android.app.AlarmManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.text.format.DateUtils
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.getSystemService
import androidx.core.net.toUri
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.rydd.BuildConfig
import app.rydd.R
import app.rydd.calendar.CalendarEvents
import app.rydd.data.BackupFile
import app.rydd.data.Store
import app.rydd.data.Tag
import app.rydd.settings.Appearance
import app.rydd.settings.Logging
import app.rydd.settings.Settings
import app.rydd.settings.SyncKind
import app.rydd.sync.Sync
import app.rydd.sync.SyncError
import app.rydd.sync.webDavFolder
import app.rydd.ui.components.Confirm
import app.rydd.ui.components.Icon
import app.rydd.ui.components.InlineField
import app.rydd.ui.components.Overlay
import app.rydd.ui.components.RyddIcons
import app.rydd.ui.components.Segmented
import app.rydd.ui.components.Text
import app.rydd.ui.list.ListHeader
import app.rydd.ui.list.TopBar
import app.rydd.ui.list.TopBarHeight
import app.rydd.ui.theme.PreviewSurface
import app.rydd.ui.theme.Rydd
import app.rydd.ui.theme.ThemePreviews
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import android.provider.Settings as SystemSettings

private const val PrivacyPolicy = "https://github.com/bassepeder/rydd/blob/main/PRIVACY.md"

@Composable
fun SettingsScreen(settings: Settings, store: Store, calendar: CalendarEvents, sync: Sync, onBack: () -> Unit) {
    val colors = Rydd.colors
    val context = LocalContext.current
    val resources = LocalResources.current
    val locale = LocalConfiguration.current.locales[0]
    val prefs by settings.prefs.collectAsStateWithLifecycle()
    val snapshot by store.snapshot.collectAsStateWithLifecycle()
    val tags = snapshot?.tags.orEmpty()
    var deletingTag by remember { mutableStateOf<Tag?>(null) }
    val focus = LocalFocusManager.current
    val alarms = remember { context.getSystemService<AlarmManager>()!! }
    var exact by remember { mutableStateOf(alarms.canScheduleExactAlarms()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { exact = alarms.canScheduleExactAlarms() }
    val scope = rememberCoroutineScope()
    val calendarPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        settings.setShowCalendar(granted)
    }
    var message by remember { mutableStateOf<String?>(null) }
    var pending by remember { mutableStateOf<BackupFile?>(null) }
    var webdav by remember { mutableStateOf(false) }
    var joining by remember { mutableStateOf<(() -> Unit)?>(null) }

    suspend fun join(probe: Sync.Probe, connect: () -> Unit): SyncError? {
        if (probe.error != null) return probe.error
        if (probe.others && !store.isEmpty()) joining = connect else connect()
        return null
    }

    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val ok = runCatching {
                val json = store.export()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)!!.use { it.write(json.toByteArray()) }
                }
            }.isSuccess
            message = resources.getString(if (ok) R.string.backup_exported else R.string.backup_failed)
        }
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val json = withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() } }.getOrNull()
            }
            val file = json?.let(store::parseBackup)
            if (file == null) message = resources.getString(R.string.backup_unreadable) else pending = file
        }
    }
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        scope.launch {
            join(sync.probe(uri)) { settings.syncWithFolder(uri.toString()) }?.let { message = resources.getString(syncErrorText(it)) }
        }
    }

    Box(Modifier.fillMaxSize().background(colors.canvas)) {
        val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + TopBarHeight
        val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val listState = rememberLazyListState()
        val collapsed by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 40 } }
        LazyColumn(state = listState, contentPadding = PaddingValues(top = top, bottom = bottom + 40.dp)) {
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

            item {
                SwitchRow(
                    stringResource(R.string.settings_black),
                    stringResource(R.string.settings_black_hint),
                    checked = prefs.black,
                ) { settings.setBlack(it) }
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

            item { Section(stringResource(R.string.settings_calendar)) }
            item {
                SwitchRow(
                    stringResource(R.string.settings_calendar_show),
                    stringResource(R.string.settings_calendar_hint),
                    checked = prefs.showCalendar && calendar.allowed(),
                ) { on ->
                    when {
                        !on -> settings.setShowCalendar(false)
                        calendar.allowed() -> settings.setShowCalendar(true)
                        else -> calendarPermission.launch(Manifest.permission.READ_CALENDAR)
                    }
                }
            }

            if (tags.isNotEmpty()) {
                item { Section(stringResource(R.string.tags_title)) }
                items(tags, key = { "tag${it.id}" }) { tag ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = 20.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(RyddIcons.Tag, tint = colors.inkSecondary, size = 18.dp)
                        InlineField(
                            value = tag.title,
                            onValueChange = { store.renameTag(tag.id, it) },
                            placeholder = tag.title,
                            style = Rydd.type.body,
                            modifier = Modifier.weight(1f).padding(start = 14.dp),
                        )
                        Box(
                            Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .clickable(onClickLabel = stringResource(R.string.action_delete)) {
                                    focus.clearFocus()
                                    deletingTag = tag
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(RyddIcons.Trash, tint = colors.inkTertiary, size = 18.dp)
                        }
                    }
                }
            }

            item { Section(stringResource(R.string.settings_reminders)) }
            item {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !exact) {
                            context.startActivity(
                                Intent(SystemSettings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, "package:${context.packageName}".toUri()),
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

            item { Section(stringResource(R.string.settings_sync)) }
            val setup = prefs.sync
            if (setup == null) {
                item { Action(stringResource(R.string.sync_webdav), stringResource(R.string.sync_webdav_hint)) { webdav = true } }
                item {
                    Action(stringResource(R.string.sync_folder), stringResource(R.string.sync_folder_hint)) { folderPicker.launch(null) }
                }
            } else {
                item {
                    val title = when (setup.kind) {
                        SyncKind.FOLDER -> {
                            val folder = remember(setup.folder) {
                                setup.folder?.let { DocumentFile.fromTreeUri(context, it.toUri())?.name }.orEmpty()
                            }
                            stringResource(R.string.sync_with_folder, folder)
                        }
                        SyncKind.WEBDAV -> stringResource(R.string.sync_with_server, setup.url?.let(::webDavFolder)?.host.orEmpty())
                    }
                    SyncStatus(title, prefs.lastSync, prefs.syncError)
                }
                item {
                    Action(stringResource(R.string.sync_now), stringResource(R.string.sync_now_hint)) { scope.launch { sync.run() } }
                }
                item { Action(stringResource(R.string.sync_stop), stringResource(R.string.sync_stop_hint)) { settings.stopSync() } }
            }

            item { Section(stringResource(R.string.settings_data)) }
            item {
                Action(stringResource(R.string.backup_export), stringResource(R.string.backup_export_hint)) {
                    exporter.launch("rydd-${LocalDate.now()}.json")
                }
            }
            item {
                Action(stringResource(R.string.backup_restore), stringResource(R.string.backup_restore_hint)) {
                    importer.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
                }
            }
            message?.let { text ->
                item {
                    Text(text, style = Rydd.type.secondary, color = colors.accent, modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
                }
            }

            item { Section(stringResource(R.string.settings_about)) }
            item {
                Action(stringResource(R.string.settings_privacy), stringResource(R.string.settings_privacy_hint)) {
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, PrivacyPolicy.toUri()))
                    } catch (e: ActivityNotFoundException) {
                        // no browser installed
                    }
                }
            }
            item {
                Text(
                    stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                    color = colors.inkSecondary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                )
            }
        }
        TopBar(stringResource(R.string.settings_title), collapsed = collapsed, onBack = onBack)

        Overlay(visible = deletingTag != null, onDismiss = { deletingTag = null }) {
            val tag = deletingTag ?: return@Overlay
            Confirm(
                message = stringResource(R.string.confirm_delete_tag, tag.title),
                confirm = stringResource(R.string.action_delete),
                cancel = stringResource(R.string.action_cancel),
                onConfirm = {
                    deletingTag = null
                    store.deleteTag(tag.id)
                },
                onCancel = { deletingTag = null },
            )
        }

        Overlay(visible = webdav, onDismiss = { webdav = false }) {
            WebDavForm(
                onConnect = { url, user, password ->
                    join(sync.probe(url, user, password)) { settings.syncWithWebDav(url, user, password) }.also {
                        if (it == null) webdav = false
                    }
                },
                onCancel = { webdav = false },
            )
        }

        Overlay(visible = joining != null, onDismiss = { joining = null }) {
            val connect = joining ?: return@Overlay
            Confirm(
                message = stringResource(R.string.sync_join),
                confirm = stringResource(R.string.sync_join_add),
                cancel = stringResource(R.string.sync_join_replace),
                onConfirm = {
                    joining = null
                    connect()
                },
                onCancel = {
                    joining = null
                    scope.launch {
                        store.clear()
                        connect()
                    }
                },
                destructive = false,
            )
        }

        Overlay(visible = pending != null, onDismiss = { pending = null }) {
            val file = pending ?: return@Overlay
            Confirm(
                message = stringResource(R.string.backup_confirm, file.tasks.size, file.projects.size),
                confirm = stringResource(R.string.backup_restore_confirm),
                cancel = stringResource(R.string.action_cancel),
                onConfirm = {
                    pending = null
                    scope.launch {
                        store.restore(file)
                        message = resources.getString(R.string.backup_restored)
                    }
                },
                onCancel = { pending = null },
            )
        }
    }
}

@Composable
private fun SwitchRow(title: String, hint: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = Rydd.colors
    val knob by animateFloatAsState(if (checked) 1f else 0f, spring(dampingRatio = 0.7f, stiffness = 700f))
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title)
            Text(hint, style = Rydd.type.secondary, color = colors.inkTertiary)
        }
        Box(
            Modifier
                .padding(start = 12.dp)
                .size(width = 44.dp, height = 26.dp)
                .drawBehind {
                    val radius = size.height / 2
                    drawRoundRect(lerp(colors.separator, colors.accent, knob), cornerRadius = CornerRadius(radius))
                    val inset = 3.dp.toPx()
                    val knobRadius = radius - inset
                    val x = inset + knobRadius + (size.width - 2 * (inset + knobRadius)) * knob
                    drawCircle(Color.White, knobRadius, Offset(x, radius))
                },
        )
    }
}

@Composable
private fun Action(title: String, hint: String, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Text(title)
        Text(hint, style = Rydd.type.secondary, color = Rydd.colors.inkTertiary)
    }
}

@Composable
private fun SyncStatus(title: String, lastSync: Long?, error: SyncError?) {
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            delay(30_000)
            value = System.currentTimeMillis()
        }
    }
    val status = when {
        error != null -> stringResource(syncErrorText(error))
        lastSync == null -> stringResource(R.string.sync_not_yet)
        now - lastSync < 60_000 -> stringResource(R.string.sync_just_now)
        else -> stringResource(R.string.sync_last, DateUtils.getRelativeTimeSpanString(lastSync, now, DateUtils.MINUTE_IN_MILLIS))
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
        Text(title)
        Text(status, style = Rydd.type.secondary, color = if (error != null) Rydd.colors.deadline else Rydd.colors.inkTertiary)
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
            Section(title = stringResource(R.string.settings_calendar))
            SwitchRow(
                title = stringResource(R.string.settings_calendar_show),
                hint = stringResource(R.string.settings_calendar_hint),
                checked = true,
                onChange = {},
            )
            Section(title = stringResource(R.string.settings_sync))
            SyncStatus(
                title = stringResource(R.string.sync_with_folder, "Rydd"),
                lastSync = System.currentTimeMillis() - 5 * 60_000,
                error = null,
            )
            Section(title = stringResource(R.string.settings_data))
            Action(
                title = stringResource(R.string.backup_export),
                hint = stringResource(R.string.backup_export_hint),
                onClick = {},
            )
        }
    }
}
