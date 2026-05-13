package app.rydd.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.rydd.ui.theme.PreviewSurface
import app.rydd.ui.theme.Rydd
import app.rydd.ui.theme.ThemePreviews
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

enum class CheckState { Open, Checked, Canceled }

@Composable
fun Checkbox(
    state: CheckState,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    dashed: Boolean = false,
    color: Color = Rydd.colors.accent,
    onLongPress: (() -> Unit)? = null,
) {
    val colors = Rydd.colors
    val fill = remember { Animatable(if (state == CheckState.Open) 0f else 1f) }
    val mark = remember { Animatable(if (state == CheckState.Open) 0f else 1f) }
    val pop = remember { Animatable(1f) }

    LaunchedEffect(state) {
        if (state == CheckState.Open) {
            mark.snapTo(0f)
            fill.animateTo(0f, tween(140))
        } else if (fill.value < 1f) {
            pop.snapTo(0.82f)
            coroutineScope {
                launch { pop.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMediumLow)) }
                launch { fill.animateTo(1f, tween(120)) }
                launch { mark.animateTo(1f, tween(220, delayMillis = 60)) }
            }
        }
    }

    Box(
        modifier = modifier
            .size(size + 24.dp)
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Checkbox,
                onLongClick = onLongPress,
                onClick = { onToggle(state == CheckState.Open) },
            )
            .semantics {
                toggleableState = if (state == CheckState.Open) ToggleableState.Off else ToggleableState.On
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(size)) {
            val tint = if (state == CheckState.Canceled) colors.inkTertiary else color
            scale(pop.value) {
                drawBox(colors.checkbox, fill.value, tint, dashed)
                if (state == CheckState.Canceled) drawCross(colors.surface, mark.value)
                else drawCheck(colors.onAccent, mark.value)
            }
        }
    }
}

private fun DrawScope.drawBox(outline: Color, fill: Float, tint: Color, dashed: Boolean) {
    val radius = CornerRadius(size.minDimension * 0.27f)
    val stroke = 1.6.dp.toPx()
    if (fill < 1f) {
        drawRoundRect(
            color = outline,
            topLeft = Offset(stroke / 2, stroke / 2),
            size = Size(size.width - stroke, size.height - stroke),
            cornerRadius = radius,
            style = Stroke(
                width = stroke,
                pathEffect = if (dashed) {
                    PathEffect.dashPathEffect(floatArrayOf(2.6.dp.toPx(), 2.2.dp.toPx()))
                } else {
                    null
                },
            ),
        )
    }
    if (fill > 0f) drawRoundRect(color = tint, cornerRadius = radius, alpha = fill)
}

private fun DrawScope.drawCheck(color: Color, progress: Float) {
    if (progress <= 0f) return
    val w = size.width
    val path = Path().apply {
        moveTo(w * 0.27f, w * 0.52f)
        lineTo(w * 0.43f, w * 0.68f)
        lineTo(w * 0.74f, w * 0.35f)
    }
    drawPartial(path, color, progress, 2.dp.toPx())
}

private fun DrawScope.drawCross(color: Color, progress: Float) {
    if (progress <= 0f) return
    val w = size.width
    val a = Path().apply { moveTo(w * 0.32f, w * 0.32f); lineTo(w * 0.68f, w * 0.68f) }
    val b = Path().apply { moveTo(w * 0.68f, w * 0.32f); lineTo(w * 0.32f, w * 0.68f) }
    drawPartial(a, color, (progress * 2).coerceAtMost(1f), 1.8.dp.toPx())
    drawPartial(b, color, (progress * 2 - 1).coerceAtLeast(0f), 1.8.dp.toPx())
}

private fun DrawScope.drawPartial(path: Path, color: Color, progress: Float, width: Float) {
    if (progress <= 0f) return
    val measure = PathMeasure().apply { setPath(path, false) }
    val partial = Path()
    measure.getSegment(0f, measure.length * progress, partial, true)
    drawPath(partial, color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

@ThemePreviews
@Composable
private fun CheckboxPreview() {
    PreviewSurface {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Checkbox(state = CheckState.Open, onToggle = {})
            Checkbox(state = CheckState.Checked, onToggle = {})
            Checkbox(state = CheckState.Canceled, onToggle = {})
            Checkbox(state = CheckState.Open, onToggle = {}, dashed = true)
        }
    }
}
