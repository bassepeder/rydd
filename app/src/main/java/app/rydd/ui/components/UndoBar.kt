package app.rydd.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.rydd.R
import app.rydd.ui.AppState
import app.rydd.ui.theme.PreviewSurface
import app.rydd.ui.theme.Rydd
import app.rydd.ui.theme.ThemePreviews
import kotlinx.coroutines.delay

@Composable
fun UndoBar(app: AppState, modifier: Modifier = Modifier) {
    AnimatedContent(
        targetState = app.undo,
        transitionSpec = {
            (slideInVertically(spring(dampingRatio = 0.8f, stiffness = 500f)) { it } + fadeIn()) togetherWith
                (slideOutVertically(tween(180)) { it / 2 } + fadeOut(tween(160)))
        },
        modifier = modifier,
        label = "undo",
    ) { undo ->
        if (undo == null) {
            Box(Modifier)
            return@AnimatedContent
        }
        LaunchedEffect(undo) {
            delay(4_500)
            app.dismissUndo(undo)
        }
        val shape = RoundedCornerShape(14.dp)
        Row(
            Modifier
                .shadow(14.dp, shape, ambientColor = Rydd.colors.scrim, spotColor = Rydd.colors.scrim)
                .clip(shape)
                .background(if (Rydd.colors.isDark) Rydd.colors.surface else Rydd.colors.ink)
                .heightIn(min = 48.dp)
                .padding(start = 16.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                undo.message,
                style = Rydd.type.body,
                color = if (Rydd.colors.isDark) Rydd.colors.ink else Rydd.colors.canvas,
                maxLines = 1,
            )
            Spacer(Modifier.width(12.dp))
            Text(
                stringResource(R.string.undo),
                style = Rydd.type.bodyStrong,
                color = Rydd.colors.accent,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                        undo.undo()
                        app.dismissUndo(undo)
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            )
        }
    }
}

@ThemePreviews
@Composable
private fun UndoBarPreview() {
    val app = remember { AppState().apply { offerUndo("Moved to the Trash") {} } }
    PreviewSurface {
        UndoBar(app = app, modifier = Modifier.padding(16.dp))
    }
}
