package app.rydd.ui.nav

import android.os.Parcelable
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import app.rydd.ui.theme.Rydd
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.parcelize.Parcelize

sealed interface Screen : Parcelable {
    @Parcelize data object Home : Screen
    @Parcelize data object Inbox : Screen
    @Parcelize data object Today : Screen
    @Parcelize data object Upcoming : Screen
    @Parcelize data object Anytime : Screen
    @Parcelize data object Someday : Screen
    @Parcelize data object Logbook : Screen
    @Parcelize data object Trash : Screen
    @Parcelize data object Settings : Screen
    @Parcelize data object Deadlines : Screen
    @Parcelize data object Repeating : Screen
    @Parcelize data class Project(val id: Long) : Screen
    @Parcelize data class Area(val id: Long) : Screen
    @Parcelize data class Tag(val id: Long) : Screen
}

private val Screen.key get() = toString()

private val PushEasing = CubicBezierEasing(0.2f, 0.85f, 0.25f, 1f)

class Navigator(initial: List<Screen>) {
    val stack = mutableStateListOf<Screen>().apply { addAll(initial) }

    // How far the top screen has slid off to the right, 0 to 1.
    internal val offset = Animatable(0f)
    internal lateinit var scope: CoroutineScope
    private var animating = false

    val top: Screen get() = stack.last()
    val canPop: Boolean get() = stack.size > 1

    fun push(screen: Screen) {
        if (animating) return
        animate {
            offset.snapTo(1f)
            stack.add(screen)
            // compose it first, the first frame would eat the start of the slide
            withFrameNanos {}
            offset.animateTo(0f, tween(340, easing = PushEasing))
        }
    }

    fun pop() {
        if (animating || !canPop) return
        animate { finishPop() }
    }

    internal suspend fun finishPop() {
        offset.animateTo(1f, tween((260 * (1 - offset.value)).toInt().coerceAtLeast(120), easing = PushEasing))
        stack.removeAt(stack.lastIndex)
        offset.snapTo(0f)
    }

    private fun animate(block: suspend () -> Unit) {
        animating = true
        scope.launch {
            try {
                block()
            } finally {
                animating = false
            }
        }
    }
}

@Composable
fun rememberNavigator(): Navigator {
    val navigator = rememberSaveable(
        saver = listSaver(save = { it.stack.toList() }, restore = { Navigator(it) }),
    ) { Navigator(listOf(Screen.Home)) }
    navigator.scope = rememberCoroutineScope()
    return navigator
}

@Composable
fun StackHost(navigator: Navigator, content: @Composable (Screen) -> Unit) {
    val holder = rememberSaveableStateHolder()
    val scrim = Rydd.colors.scrim

    PredictiveBackHandler(enabled = navigator.canPop) { progress ->
        try {
            progress.collect { navigator.offset.snapTo(it.progress * 0.9f) }
            navigator.finishPop()
        } catch (e: CancellationException) {
            navigator.offset.animateTo(0f, tween(180))
            throw e
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val width = constraints.maxWidth.toFloat()
        val offset = navigator.offset.value
        val stack = navigator.stack
        val top = stack.last()
        val under = stack.getOrNull(stack.lastIndex - 1)
        val visible = if (under != null && offset > 0f) listOf(under, top) else listOf(top)

        for (screen in visible) {
            key(screen.key) {
                val isTop = screen == top
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            translationX = if (isTop) offset * width else -0.28f * width * (1 - offset)
                        }
                        .drawBehind {
                            if (isTop && offset > 0f) {
                                val shadow = 14.dp.toPx()
                                drawRect(
                                    brush = Brush.horizontalGradient(
                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.08f * (1 - offset))),
                                        startX = -shadow,
                                        endX = 0f,
                                    ),
                                    topLeft = Offset(-shadow, 0f),
                                    size = Size(shadow, size.height),
                                )
                            }
                        },
                ) {
                    holder.SaveableStateProvider(screen.key) { content(screen) }
                    if (!isTop) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .graphicsLayer { alpha = 1 - offset }
                                .background(scrim.copy(alpha = scrim.alpha * 0.6f)),
                        )
                    }
                }
            }
        }
    }
}
