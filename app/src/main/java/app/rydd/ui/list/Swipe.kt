package app.rydd.ui.list

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import app.rydd.ui.components.Icon
import app.rydd.ui.components.RyddIcons
import app.rydd.ui.components.rememberHaptics
import app.rydd.ui.theme.Rydd
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

private val Threshold = 76.dp

// nothing destructive, no need to confirm
@Composable
fun SwipeRow(
    enabled: Boolean,
    onSwipeRight: () -> Unit,
    onSwipeLeft: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = Rydd.colors
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    val threshold = with(LocalDensity.current) { Threshold.toPx() }
    var armed by remember { mutableIntStateOf(0) }
    val right by rememberUpdatedState(onSwipeRight)
    val left by rememberUpdatedState(onSwipeLeft)
    val reveal by animateFloatAsState(if (armed != 0) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = 900f))

    Box(
        modifier
            .fillMaxWidth()
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                var raw = 0f
                detectHorizontalDragGestures(
                    onDragStart = { raw = 0f },
                    onHorizontalDrag = { change, delta ->
                        change.consume()
                        raw += delta
                        val shown = if (abs(raw) <= threshold) raw else sign(raw) * (threshold + (abs(raw) - threshold) * 0.3f)
                        val now = when {
                            raw > threshold -> 1
                            raw < -threshold -> -1
                            else -> 0
                        }
                        if (now != armed) {
                            armed = now
                            if (now != 0) haptics.tick()
                        }
                        scope.launch { offset.snapTo(shown) }
                    },
                    onDragEnd = {
                        when (armed) {
                            1 -> right()
                            -1 -> left()
                        }
                        armed = 0
                        scope.launch { offset.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = 420f)) }
                    },
                    onDragCancel = {
                        armed = 0
                        scope.launch { offset.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 500f)) }
                    },
                )
            },
    ) {
        val value = offset.value
        if (value != 0f) {
            val progress = (abs(value) / threshold).coerceIn(0f, 1f)
            val tint = if (value > 0) colors.today else colors.accent
            Box(
                Modifier
                    .matchParentSize()
                    .drawBehind {
                        val width = abs(value)
                        val left = if (value > 0) 0f else size.width - width
                        drawRect(tint.copy(alpha = 0.10f + 0.08f * reveal), topLeft = Offset(left, 0f), size = Size(width, size.height))
                    },
            ) {
                Icon(
                    if (value > 0) RyddIcons.Upcoming else RyddIcons.Logbook,
                    tint = tint.copy(alpha = 0.45f + 0.55f * progress),
                    size = 22.dp,
                    modifier = Modifier
                        .align(if (value > 0) Alignment.CenterStart else Alignment.CenterEnd)
                        .padding(horizontal = 26.dp)
                        .graphicsLayer {
                            val scale = 0.7f + 0.3f * progress + 0.15f * reveal
                            scaleX = scale
                            scaleY = scale
                        },
                )
            }
        }
        Box(Modifier.graphicsLayer { translationX = value }, content = content)
    }
}
