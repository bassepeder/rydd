package app.rydd.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.rydd.R
import app.rydd.ui.theme.PreviewSurface
import app.rydd.ui.theme.Rydd
import app.rydd.ui.theme.ThemePreviews
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

interface PlusDrag {
    fun start(at: Offset)
    fun move(at: Offset)
    fun end(at: Offset)
    fun cancel()
}

// Drag positions are in root coordinates.
@Composable
fun PlusButton(onClick: () -> Unit, modifier: Modifier = Modifier, drag: PlusDrag? = null) {
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    var pressed by remember { mutableStateOf(false) }
    var lifted by remember { mutableStateOf(false) }
    var home by remember { mutableStateOf(Offset.Zero) }
    val click by rememberUpdatedState(onClick)
    val newLabel = stringResource(R.string.action_new_task)
    val target by rememberUpdatedState(drag)
    val scale by animateFloatAsState(
        when {
            lifted -> 1.12f
            pressed -> 0.92f
            else -> 1f
        },
        spring(dampingRatio = 0.5f, stiffness = 700f),
    )

    Box(
        modifier = modifier
            .onGloballyPositioned { home = it.boundsInRoot().center }
            // Before the offset, so drag positions are measured from where the button rests.
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    pressed = true
                    var moved = Offset.Zero
                    var dragging = false
                    val finished = drag(down.id) { change ->
                        moved = change.position - down.position
                        if (!dragging && target != null && moved.getDistance() > viewConfiguration.touchSlop) {
                            dragging = true
                            lifted = true
                            haptics.lift()
                            target?.start(home + moved)
                        }
                        if (dragging) {
                            change.consume()
                            scope.launch { offset.snapTo(moved) }
                            target?.move(home + moved)
                        }
                    }
                    pressed = false
                    if (dragging) {
                        lifted = false
                        if (finished) target?.end(home + moved) else target?.cancel()
                        scope.launch { offset.animateTo(Offset.Zero, spring(dampingRatio = 0.62f, stiffness = 380f)) }
                    } else if (finished) {
                        click()
                    }
                }
            }
            .offset { IntOffset(offset.value.x.roundToInt(), offset.value.y.roundToInt()) }
            .size(56.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(if (lifted) 18.dp else 10.dp, CircleShape, ambientColor = Rydd.colors.accent, spotColor = Rydd.colors.accent)
            .background(Rydd.colors.accent, CircleShape)
            .semantics {
                contentDescription = newLabel
                role = Role.Button
                onClick(label = newLabel) { click(); true }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(RyddIcons.Plus, tint = Rydd.colors.onAccent, size = 26.dp)
    }
}

@ThemePreviews
@Composable
private fun PlusButtonPreview() {
    PreviewSurface {
        Box(Modifier.padding(16.dp)) {
            PlusButton(onClick = {})
        }
    }
}
