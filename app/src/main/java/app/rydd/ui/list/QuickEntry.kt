package app.rydd.ui.list

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.rydd.R
import app.rydd.ui.components.CheckState
import app.rydd.ui.components.Checkbox
import app.rydd.ui.components.Icon
import app.rydd.ui.components.InlineField
import app.rydd.ui.components.RyddIcons
import app.rydd.ui.components.Text
import app.rydd.ui.theme.PreviewSurface
import app.rydd.ui.theme.Rydd
import app.rydd.ui.theme.ThemePreviews

@Composable
fun QuickEntry(initialTitle: String = "", initialNotes: String = "", onSave: (title: String, notes: String) -> Unit) {
    val colors = Rydd.colors
    var title by rememberSaveable { mutableStateOf(initialTitle) }
    var notes by rememberSaveable { mutableStateOf(initialNotes) }
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .shadow(24.dp, shape, ambientColor = colors.scrim, spotColor = colors.scrim)
            .clip(shape)
            .background(colors.surface)
            .padding(start = 4.dp, end = 16.dp, top = 6.dp, bottom = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(CheckState.Open, onToggle = {})
            InlineField(
                value = title,
                onValueChange = { title = it },
                placeholder = stringResource(R.string.task_untitled),
                style = Rydd.type.body,
                autoFocus = true,
                onDone = { onSave(title, notes) },
                modifier = Modifier.weight(1f),
            )
        }
        InlineField(
            value = notes,
            onValueChange = { notes = it },
            placeholder = stringResource(R.string.notes_placeholder),
            style = Rydd.type.notes,
            color = colors.inkSecondary,
            singleLine = false,
            modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp).padding(start = 40.dp),
        )
        Row(Modifier.fillMaxWidth().padding(start = 12.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(RyddIcons.Inbox, tint = colors.accent, size = 16.dp)
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.list_inbox), style = Rydd.type.secondary, color = colors.inkSecondary, modifier = Modifier.weight(1f))
            Text(
                stringResource(R.string.quick_entry_save),
                style = Rydd.type.bodyStrong,
                color = if (title.isBlank()) colors.inkTertiary else colors.accent,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(enabled = title.isNotBlank()) { onSave(title, notes) }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }
}

@ThemePreviews
@Composable
private fun QuickEntryPreview() {
    PreviewSurface {
        QuickEntry(initialTitle = "Water the plants", onSave = { _, _ -> })
    }
}
