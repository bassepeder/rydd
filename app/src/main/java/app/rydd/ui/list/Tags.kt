package app.rydd.ui.list

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import app.rydd.R
import app.rydd.data.Tag
import app.rydd.ui.components.Icon
import app.rydd.ui.components.RyddIcons
import app.rydd.ui.components.Text
import app.rydd.ui.theme.PreviewSurface
import app.rydd.ui.theme.Rydd
import app.rydd.ui.theme.ThemePreviews

@Composable
fun TagPill(title: String, modifier: Modifier = Modifier, selected: Boolean = false) {
    val colors = Rydd.colors
    val background by animateColorAsState(if (selected) colors.accent else colors.sunken, tween(160))
    val ink by animateColorAsState(if (selected) colors.onAccent else colors.inkSecondary, tween(160))
    Text(
        title,
        style = Rydd.type.caption,
        color = ink,
        maxLines = 1,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(background)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

@Composable
fun TagFilterBar(tags: List<Tag>, active: Set<Long>, onToggle: (Tag) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        for (tag in tags) {
            TagPill(
                tag.title,
                selected = tag.id in active,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { onToggle(tag) }
                    .padding(vertical = 4.dp),
            )
        }
    }
}

@Composable
fun TagPicker(
    tags: List<Tag>,
    selected: Set<Long>,
    onToggle: (Tag, Boolean) -> Unit,
    onCreate: (String) -> Unit,
    onDone: () -> Unit,
) {
    val colors = Rydd.colors
    var query by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    val shown = tags.filter { it.title.contains(query.trim(), ignoreCase = true) }
    val exact = tags.any { it.title.equals(query.trim(), ignoreCase = true) }
    val shape = RoundedCornerShape(18.dp)

    Column(
        Modifier
            .widthIn(max = 360.dp)
            .fillMaxWidth()
            .shadow(24.dp, shape, ambientColor = colors.scrim, spotColor = colors.scrim)
            .clip(shape)
            .background(colors.surface)
            .padding(vertical = 14.dp),
    ) {
        Text(stringResource(R.string.tags_title), style = Rydd.type.title, modifier = Modifier.align(Alignment.CenterHorizontally))
        Row(
            Modifier
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(colors.sunken)
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(RyddIcons.Tag, tint = colors.inkTertiary, size = 17.dp)
            Spacer(Modifier.width(8.dp))
            BasicTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                textStyle = Rydd.type.body.copy(color = colors.ink),
                cursorBrush = SolidColor(colors.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    if (query.isNotBlank() && !exact) onCreate(query)
                    query = ""
                }),
                modifier = Modifier.weight(1f).focusRequester(focus),
                decorationBox = { inner ->
                    Box {
                        if (query.isEmpty()) Text(stringResource(R.string.tags_search), color = colors.inkTertiary)
                        inner()
                    }
                },
            )
        }
        LazyColumn(Modifier.heightIn(max = 300.dp)) {
            if (query.isNotBlank() && !exact) {
                item(key = "create") {
                    PickerRow(RyddIcons.Plus, stringResource(R.string.tags_create, query.trim()), checked = false) {
                        onCreate(query)
                        query = ""
                    }
                }
            }
            items(shown, key = { it.id }) { tag ->
                val checked = tag.id in selected
                PickerRow(RyddIcons.Tag, tag.title, checked) { onToggle(tag, !checked) }
            }
        }
        Box(
            Modifier
                .padding(start = 14.dp, end = 14.dp, top = 8.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(colors.accent)
                .clickable(onClick = onDone)
                .padding(vertical = 11.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(stringResource(R.string.tags_done), style = Rydd.type.bodyStrong, color = colors.onAccent)
        }
    }
}

@Composable
private fun PickerRow(icon: ImageVector, label: String, checked: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 46.dp)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, tint = Rydd.colors.inkSecondary, size = 18.dp)
        Spacer(Modifier.width(12.dp))
        Text(label, modifier = Modifier.weight(1f), maxLines = 1)
        if (checked) Icon(RyddIcons.Check, tint = Rydd.colors.accent, size = 20.dp)
    }
}

@ThemePreviews
@Composable
private fun TagsPreview() {
    val tags = listOf(Tag(id = 1, title = "Errand"), Tag(id = 2, title = "Phone"), Tag(id = 3, title = "Waiting"))
    PreviewSurface {
        Column {
            TagFilterBar(tags = tags, active = setOf(1L), onToggle = {})
            TagPicker(
                tags = tags,
                selected = setOf(2L),
                onToggle = { _, _ -> },
                onCreate = {},
                onDone = {},
            )
        }
    }
}
