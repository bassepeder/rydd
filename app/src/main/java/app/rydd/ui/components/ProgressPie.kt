package app.rydd.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.rydd.ui.theme.PreviewSurface
import app.rydd.ui.theme.Rydd
import app.rydd.ui.theme.ThemePreviews

@Composable
fun ProgressPie(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
    color: Color = Rydd.colors.accent,
) {
    val sweep by animateFloatAsState(progress.coerceIn(0f, 1f) * 360f, spring(dampingRatio = 0.9f, stiffness = 180f))
    Canvas(modifier.size(size)) {
        val stroke = (this.size.minDimension * 0.09f).coerceAtLeast(1.4.dp.toPx())
        drawCircle(color, radius = this.size.minDimension / 2 - stroke / 2, style = Stroke(stroke))
        if (sweep > 0f) {
            val inset = stroke * 2.2f
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = true,
                topLeft = Offset(inset, inset),
                size = Size(this.size.width - inset * 2, this.size.height - inset * 2),
            )
        }
    }
}

@ThemePreviews
@Composable
private fun ProgressPiePreview() {
    PreviewSurface {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for (progress in listOf(0f, 0.25f, 0.6f, 1f)) {
                ProgressPie(progress = progress)
            }
        }
    }
}
