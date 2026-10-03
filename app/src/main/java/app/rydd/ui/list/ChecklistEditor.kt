package app.rydd.ui.list

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import app.rydd.data.ChecklistItem
import app.rydd.data.checklistLines
import app.rydd.ui.components.Icon
import app.rydd.ui.components.RyddIcons
import app.rydd.ui.components.rememberHaptics
import app.rydd.ui.theme.PreviewSurface
import app.rydd.ui.theme.Rydd
import app.rydd.ui.theme.ThemePreviews

@Composable
fun ChecklistEditor(
    items: List<ChecklistItem>,
    focusId: Long?,
    onFocusTaken: () -> Unit,
    onToggle: (ChecklistItem) -> Unit,
    onTitle: (ChecklistItem, String) -> Unit,
    onAddAfter: (ChecklistItem) -> Unit,
    onPasteAfter: (ChecklistItem, List<String>) -> Unit,
    onDelete: (ChecklistItem, focusAfter: ChecklistItem?) -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        items.forEachIndexed { index, item ->
            key(item.id) {
                ChecklistRow(
                    item = item,
                    focus = item.id == focusId,
                    onFocusTaken = onFocusTaken,
                    onToggle = { onToggle(item) },
                    onTitle = { onTitle(item, it) },
                    onEnter = { onAddAfter(item) },
                    onPasteLines = { onPasteAfter(item, it) },
                    onBackspaceEmpty = { onDelete(item, items.getOrNull(index - 1)) },
                )
            }
        }
    }
}

@Composable
private fun ChecklistRow(
    item: ChecklistItem,
    focus: Boolean,
    onFocusTaken: () -> Unit,
    onToggle: () -> Unit,
    onTitle: (String) -> Unit,
    onEnter: () -> Unit,
    onPasteLines: (List<String>) -> Unit,
    onBackspaceEmpty: () -> Unit,
) {
    val colors = Rydd.colors
    val requester = remember { FocusRequester() }
    var field by remember { mutableStateOf(TextFieldValue(item.title, TextRange(item.title.length))) }
    LaunchedEffect(focus) {
        if (focus) {
            requester.requestFocus()
            onFocusTaken()
        }
    }
    val ink by animateColorAsState(if (item.done) colors.inkTertiary else colors.ink, tween(200))
    Row(Modifier.fillMaxWidth().heightIn(min = 36.dp), verticalAlignment = Alignment.CenterVertically) {
        RoundCheck(item.done, onToggle)
        BasicTextField(
            value = field,
            onValueChange = { value ->
                val lines = checklistLines(value.text)
                if (lines.size > 1) {
                    val first = lines.first()
                    field = TextFieldValue(first, TextRange(first.length))
                    onTitle(first)
                    onPasteLines(lines.drop(1))
                } else {
                    field = value
                    if (value.text != item.title) onTitle(value.text)
                }
            },
            modifier = Modifier
                .weight(1f)
                .padding(start = 6.dp)
                .focusRequester(requester)
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown && event.key == Key.Backspace && field.text.isEmpty()) {
                        onBackspaceEmpty()
                        true
                    } else {
                        false
                    }
                },
            textStyle = Rydd.type.notes.copy(
                color = ink,
                textDecoration = if (item.done) TextDecoration.LineThrough else null,
            ),
            cursorBrush = SolidColor(colors.accent),
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { onEnter() }),
        )
    }
}

@Composable
fun RoundCheck(done: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val colors = Rydd.colors
    val haptics = rememberHaptics()
    val fill by animateFloatAsState(if (done) 1f else 0f, spring(dampingRatio = 0.55f, stiffness = 800f))
    Box(
        modifier
            .size(32.dp)
            .clickable(remember { MutableInteractionSource() }, indication = null) {
                if (!done) haptics.confirm()
                onToggle()
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(16.dp)
                .drawBehind {
                    val radius = size.minDimension / 2
                    if (fill < 1f) drawCircle(colors.checkbox, radius - 0.7.dp.toPx(), style = Stroke(1.4.dp.toPx()))
                    if (fill > 0f) drawCircle(colors.accent, radius * fill.coerceIn(0f, 1.1f))
                },
            contentAlignment = Alignment.Center,
        ) {
            if (done) Icon(RyddIcons.Check, tint = colors.onAccent, size = 11.dp)
        }
    }
}

@ThemePreviews
@Composable
private fun ChecklistEditorPreview() {
    val items = listOf(
        ChecklistItem(id = 1, taskId = 1, title = "Passport", done = true),
        ChecklistItem(id = 2, taskId = 1, title = "Charger"),
        ChecklistItem(id = 3, taskId = 1, title = "Rain jacket"),
    )
    PreviewSurface {
        ChecklistEditor(
            items = items,
            focusId = null,
            onFocusTaken = {},
            onToggle = {},
            onTitle = { _, _ -> },
            onAddAfter = {},
            onPasteAfter = { _, _ -> },
            onDelete = { _, _ -> },
        )
    }
}
