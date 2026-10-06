package app.rydd.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import app.rydd.data.Project
import app.rydd.ui.theme.PreviewSurface
import app.rydd.ui.theme.Rydd
import app.rydd.ui.theme.ThemePreviews

// Keeps its own copy of the text so writes echoing back from the database don't move the cursor.
@Composable
fun InlineField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Rydd.colors.ink,
    singleLine: Boolean = true,
    autoFocus: Boolean = false,
    onDone: () -> Unit = {},
    // Wraps, but Enter still finishes it.
    wrap: Boolean = false,
    onFocused: () -> Unit = {},
    onBlur: (String) -> Unit = {},
) {
    var field by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    var focused by rememberSaveable { mutableStateOf(false) }
    // A closing menu still holds window focus and swallows the request.
    val windowFocused = LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(autoFocus, windowFocused) { if (autoFocus && windowFocused) focus.requestFocus() }
    BasicTextField(
        value = field,
        onValueChange = {
            if (wrap && '\n' in it.text) {
                focusManager.clearFocus()
                onDone()
                return@BasicTextField
            }
            field = it
            if (it.text != value) onValueChange(it.text)
        },
        modifier = modifier
            .focusRequester(focus)
            .onFocusChanged {
                if (it.isFocused && !focused) onFocused()
                if (!it.isFocused && focused) onBlur(field.text)
                focused = it.isFocused
            },
        textStyle = style.copy(color = color),
        cursorBrush = SolidColor(Rydd.colors.accent),
        singleLine = singleLine && !wrap,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = if (singleLine || wrap) ImeAction.Done else ImeAction.Default,
        ),
        keyboardActions = KeyboardActions(onDone = {
            focusManager.clearFocus()
            onDone()
        }),
        decorationBox = { inner ->
            Box {
                if (field.text.isEmpty()) Text(placeholder, style = style, color = Rydd.colors.inkTertiary)
                inner()
            }
        },
    )
}

@ThemePreviews
@Composable
private fun InlineFieldPreview() {
    PreviewSurface {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            InlineField(
                value = "Garden shed",
                onValueChange = {},
                placeholder = "New Project",
                style = Rydd.type.title,
            )
            InlineField(
                value = "",
                onValueChange = {},
                placeholder = "Notes",
                style = Rydd.type.notes,
                singleLine = false,
            )
        }
    }
}
