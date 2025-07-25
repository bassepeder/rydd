package app.rydd.ui.list

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.rydd.R
import app.rydd.data.Task
import app.rydd.data.TaskStatus
import app.rydd.ui.components.CheckState
import app.rydd.ui.components.Checkbox
import app.rydd.ui.components.Icon
import app.rydd.ui.components.InlineField
import app.rydd.ui.components.RyddIcons
import app.rydd.ui.components.Text
import app.rydd.ui.theme.PreviewSurface
import app.rydd.ui.theme.Rydd
import app.rydd.ui.theme.ThemePreviews
import java.time.LocalDate

private val OpenSpring = spring<Float>(dampingRatio = 0.86f, stiffness = 420f)

@Composable
fun TaskRow(
    task: Task,
    subtitle: String?,
    open: Boolean,
    dimmed: Float,
    dashed: Boolean,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit,
    onTitle: (String) -> Unit,
    onNotes: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Rydd.colors
    val progress by animateFloatAsState(if (open) 1f else 0f, OpenSpring)
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = (10 * progress).dp, vertical = (10 * progress).dp)
            .graphicsLayer {
                alpha = 1f - 0.62f * dimmed
                shadowElevation = 18.dp.toPx() * progress
                shape = RoundedCornerShape((14 * progress).dp)
                ambientShadowColor = colors.scrim
                spotShadowColor = colors.scrim
            }
            .drawBehind {
                if (progress > 0f) {
                    drawRoundRect(colors.surface, cornerRadius = CornerRadius((14 * progress).dp.toPx()), alpha = progress)
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = if (open) null else androidx.compose.foundation.LocalIndication.current,
                enabled = !open,
                onClick = onClick,
            ),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 46.dp)
                .padding(start = (6 - 4 * progress).dp, end = 20.dp),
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
                if (open) {
                    InlineField(
                        value = task.title,
                        onValueChange = onTitle,
                        placeholder = stringResource(R.string.task_untitled),
                        style = Rydd.type.body,
                        autoFocus = task.title.isEmpty(),
                        onDone = onClose,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = task.title.ifEmpty { stringResource(R.string.task_untitled) },
                            color = if (task.title.isEmpty() || !task.isOpen) colors.inkTertiary else colors.ink,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (task.notes.isNotBlank()) {
                            Icon(RyddIcons.Notes, tint = colors.inkTertiary, size = 14.dp, modifier = Modifier.padding(start = 6.dp))
                        }
                    }
                }
                if (!subtitle.isNullOrEmpty() && !open) {
                    Text(subtitle, style = Rydd.type.secondary, color = colors.inkTertiary, maxLines = 1)
                }
            }
        }
        AnimatedVisibility(
            visible = open,
            enter = expandVertically(spring(dampingRatio = 0.86f, stiffness = 420f), expandFrom = Alignment.Top) +
                fadeIn(tween(220, delayMillis = 60)),
            exit = shrinkVertically(spring(dampingRatio = 1f, stiffness = 600f), shrinkTowards = Alignment.Top) +
                fadeOut(tween(100)),
        ) {
            Column(Modifier.padding(start = 46.dp, end = 20.dp)) {
                InlineField(
                    value = task.notes,
                    onValueChange = onNotes,
                    placeholder = stringResource(R.string.notes_placeholder),
                    style = Rydd.type.notes,
                    color = colors.inkSecondary,
                    singleLine = false,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                )
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}

@ThemePreviews
@Composable
private fun TaskRowPreview() {
    PreviewSurface {
        Column {
            TaskRow(
                task = Task(id = 1, title = "Buy milk"),
                subtitle = null,
                open = false,
                dimmed = 0f,
                dashed = false,
                onToggle = {},
                onClick = {},
                onTitle = {},
                onNotes = {},
                onClose = {},
            )
            TaskRow(
                task = Task(id = 2, title = "Call the dentist", notes = "Ask for a morning slot", deadline = LocalDate.now().plusDays(2)),
                subtitle = null,
                open = false,
                dimmed = 0f,
                dashed = false,
                onToggle = {},
                onClick = {},
                onTitle = {},
                onNotes = {},
                onClose = {},
            )
            TaskRow(
                task = Task(id = 3, title = "Book flights to Bergen", status = TaskStatus.COMPLETED),
                subtitle = null,
                open = false,
                dimmed = 0f,
                dashed = false,
                onToggle = {},
                onClick = {},
                onTitle = {},
                onNotes = {},
                onClose = {},
            )
        }
    }
}

@ThemePreviews
@Composable
private fun OpenTaskPreview() {
    PreviewSurface {
        TaskRow(
            task = Task(id = 1, title = "Fix the garden gate", notes = "The bottom hinge is loose. Longer screws from the hardware store."),
            subtitle = null,
            open = true,
            dimmed = 0f,
            dashed = false,
            onToggle = {},
            onClick = {},
            onTitle = {},
            onNotes = {},
            onClose = {},
        )
    }
}
