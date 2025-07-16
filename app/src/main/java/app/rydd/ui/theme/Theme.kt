package app.rydd.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.DrawModifierNode
import kotlinx.coroutines.launch

val LocalRyddColors = staticCompositionLocalOf { LightColors }
val LocalRyddType = staticCompositionLocalOf { RyddType() }

object Rydd {
    val colors: RyddColors
        @Composable @ReadOnlyComposable get() = LocalRyddColors.current
    val type: RyddType
        @Composable @ReadOnlyComposable get() = LocalRyddType.current
}

@Composable
fun RyddTheme(
    dark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (dark) DarkColors else LightColors
    CompositionLocalProvider(
        LocalRyddColors provides colors,
        LocalRyddType provides RyddType(),
        LocalIndication provides PressHighlight(colors.pressed),
        LocalTextSelectionColors provides TextSelectionColors(
            handleColor = colors.accent,
            backgroundColor = colors.accent.copy(alpha = 0.25f),
        ),
        content = content,
    )
}

// Ripples get noisy in long lists.
private class PressHighlight(private val color: Color) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource) = Node(interactionSource, color)

    override fun equals(other: Any?) = other is PressHighlight && other.color == color
    override fun hashCode() = color.hashCode()

    class Node(
        private val source: InteractionSource,
        private val color: Color,
    ) : Modifier.Node(), DrawModifierNode {
        private val alpha = Animatable(0f)

        override fun onAttach() {
            coroutineScope.launch {
                source.interactions.collect { interaction ->
                    when (interaction) {
                        is PressInteraction.Press -> launch { alpha.animateTo(1f, tween(60)) }
                        is PressInteraction.Release, is PressInteraction.Cancel ->
                            launch { alpha.animateTo(0f, tween(260)) }
                    }
                }
            }
        }

        override fun ContentDrawScope.draw() {
            if (alpha.value > 0f) drawRect(color.copy(alpha = color.alpha * alpha.value))
            drawContent()
        }
    }
}
