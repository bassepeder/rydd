package app.rydd.ui.list

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.rydd.R
import app.rydd.ui.components.Menu
import app.rydd.ui.components.MenuItem
import app.rydd.ui.components.RyddIcons
import app.rydd.ui.components.Text
import app.rydd.ui.theme.PreviewSurface
import app.rydd.ui.theme.Rydd
import app.rydd.ui.theme.ThemePreviews

@Composable
fun CardToolbar(
    onMove: () -> Unit,
    onDelete: () -> Unit,
    onDuplicate: () -> Unit,
    onRepeat: () -> Unit,
    onShare: () -> Unit,
    onConvert: (() -> Unit)?,
) {
    var more by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .shadow(16.dp, shape, ambientColor = Rydd.colors.scrim, spotColor = Rydd.colors.scrim)
            .background(Rydd.colors.surface, shape)
            .navigationBarsPadding()
            .height(56.dp)
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            BarButton(RyddIcons.Move, stringResource(R.string.action_move), onMove)
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            BarButton(RyddIcons.Trash, stringResource(R.string.action_delete), onDelete)
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            BarButton(RyddIcons.More, stringResource(R.string.a11y_more), onClick = { more = true })
            Menu(
                expanded = more,
                onDismiss = { more = false },
                alignment = Alignment.BottomCenter,
                offset = IntOffset(0, -150),
                origin = TransformOrigin(0.5f, 1f),
                items = listOfNotNull(
                    MenuItem(stringResource(R.string.action_repeat), RyddIcons.Repeat, onClick = onRepeat),
                    MenuItem(stringResource(R.string.action_duplicate), RyddIcons.Duplicate, onClick = onDuplicate),
                    MenuItem(stringResource(R.string.action_share), RyddIcons.Share, onClick = onShare),
                    onConvert?.let { MenuItem(stringResource(R.string.action_convert_project), RyddIcons.Project, onClick = it) },
                ),
            )
        }
    }
}

@Composable
fun SelectionToolbar(
    count: Int,
    onClear: () -> Unit,
    onWhen: () -> Unit,
    onMove: () -> Unit,
    onDeadline: () -> Unit,
    onComplete: () -> Unit,
    onDuplicate: () -> Unit,
    onTags: () -> Unit,
    onDelete: () -> Unit,
) {
    var more by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .shadow(16.dp, shape, ambientColor = Rydd.colors.scrim, spotColor = Rydd.colors.scrim)
            .background(Rydd.colors.surface, shape)
            .navigationBarsPadding()
            .height(56.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BarButton(RyddIcons.Close, stringResource(R.string.a11y_clear_selection), onClear)
        Text(
            pluralStringResource(R.plurals.selection_count, count, count),
            style = Rydd.type.bodyStrong,
            modifier = Modifier.weight(1f).padding(start = 4.dp),
        )
        BarButton(RyddIcons.Upcoming, stringResource(R.string.action_when), onWhen)
        BarButton(RyddIcons.Move, stringResource(R.string.action_move), onMove)
        BarButton(RyddIcons.Trash, stringResource(R.string.action_delete), onDelete)
        Box {
            BarButton(RyddIcons.More, stringResource(R.string.a11y_more), onClick = { more = true })
            Menu(
                expanded = more,
                onDismiss = { more = false },
                alignment = Alignment.BottomEnd,
                offset = IntOffset(0, -150),
                origin = TransformOrigin(1f, 1f),
                items = listOf(
                    MenuItem(stringResource(R.string.action_complete), RyddIcons.Check, onClick = onComplete),
                    MenuItem(stringResource(R.string.action_deadline), RyddIcons.Deadline, onClick = onDeadline),
                    MenuItem(stringResource(R.string.tags_title), RyddIcons.Tag, onClick = onTags),
                    MenuItem(stringResource(R.string.action_duplicate), RyddIcons.Duplicate, onClick = onDuplicate),
                ),
            )
        }
    }
}

@Composable
fun TrashToolbar(onRestore: () -> Unit, onDelete: () -> Unit) {
    val shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .shadow(16.dp, shape, ambientColor = Rydd.colors.scrim, spotColor = Rydd.colors.scrim)
            .background(Rydd.colors.surface, shape)
            .navigationBarsPadding()
            .height(56.dp)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.action_restore),
            style = Rydd.type.bodyStrong,
            color = Rydd.colors.accent,
            modifier = Modifier.weight(1f).clickable(onClick = onRestore).padding(vertical = 12.dp),
        )
        Text(
            stringResource(R.string.action_delete_forever),
            style = Rydd.type.bodyStrong,
            color = Rydd.colors.deadline,
            modifier = Modifier.clickable(onClick = onDelete).padding(vertical = 12.dp),
        )
    }
}

@ThemePreviews
@Composable
private fun ToolbarsPreview() {
    PreviewSurface {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CardToolbar(
                onMove = {},
                onDelete = {},
                onDuplicate = {},
                onRepeat = {},
                onShare = {},
                onConvert = null,
            )
            SelectionToolbar(
                count = 3,
                onClear = {},
                onWhen = {},
                onMove = {},
                onDeadline = {},
                onComplete = {},
                onDuplicate = {},
                onTags = {},
                onDelete = {},
            )
            TrashToolbar(onRestore = {}, onDelete = {})
        }
    }
}
