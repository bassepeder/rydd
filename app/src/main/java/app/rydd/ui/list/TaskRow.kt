package app.rydd.ui.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import app.rydd.R
import app.rydd.data.Task
import app.rydd.data.TaskStatus
import app.rydd.ui.components.CheckState
import app.rydd.ui.components.Checkbox
import app.rydd.ui.components.Text
import app.rydd.ui.theme.PreviewSurface
import app.rydd.ui.theme.Rydd
import app.rydd.ui.theme.ThemePreviews
import java.time.LocalDate

@Composable
fun TaskRow(
    task: Task,
    subtitle: String?,
    editing: Boolean,
    dashed: Boolean,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit,
    onRename: (String) -> Unit,
    onDoneEditing: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 46.dp)
            .clickable(enabled = !editing, onClick = onClick)
            .padding(start = 6.dp, end = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            state = when (task.status) {
                TaskStatus.OPEN -> CheckState.Open
                TaskStatus.COMPLETED -> CheckState.Checked
                TaskStatus.CANCELED -> CheckState.Canceled
            },
            onToggle = onToggle,
            dashed = dashed,
        )
        Column(Modifier.weight(1f).padding(vertical = 12.dp)) {
            if (editing) {
                TitleField(task.title, onRename, onDoneEditing, Modifier.fillMaxWidth())
            } else {
                Text(
                    text = task.title.ifEmpty { stringResource(R.string.task_untitled) },
                    color = if (task.title.isEmpty() || !task.isOpen) Rydd.colors.inkTertiary else Rydd.colors.ink,
                )
            }
            if (!subtitle.isNullOrEmpty()) {
                Text(subtitle, style = Rydd.type.secondary, color = Rydd.colors.inkTertiary, maxLines = 1)
            }
        }
    }
}

@Composable
private fun TitleField(title: String, onRename: (String) -> Unit, onDone: () -> Unit, modifier: Modifier) {
    var value by remember { mutableStateOf(TextFieldValue(title, TextRange(title.length))) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    BasicTextField(
        value = value,
        onValueChange = {
            value = it
            onRename(it.text)
        },
        modifier = modifier.focusRequester(focus),
        textStyle = Rydd.type.body.copy(color = Rydd.colors.ink),
        cursorBrush = SolidColor(Rydd.colors.accent),
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
    )
}

@ThemePreviews
@Composable
private fun TaskRowPreview() {
    PreviewSurface {
        Column {
            TaskRow(
                task = Task(id = 1, title = "Buy milk"),
                subtitle = null,
                editing = false,
                dashed = false,
                onToggle = {},
                onClick = {},
                onRename = {},
                onDoneEditing = {},
            )
            TaskRow(
                task = Task(id = 2, title = "Call the dentist", notes = "Ask for a morning slot", deadline = LocalDate.now().plusDays(2)),
                subtitle = null,
                editing = false,
                dashed = false,
                onToggle = {},
                onClick = {},
                onRename = {},
                onDoneEditing = {},
            )
            TaskRow(
                task = Task(id = 3, title = "Book flights to Bergen", status = TaskStatus.COMPLETED),
                subtitle = null,
                editing = false,
                dashed = false,
                onToggle = {},
                onClick = {},
                onRename = {},
                onDoneEditing = {},
            )
        }
    }
}
