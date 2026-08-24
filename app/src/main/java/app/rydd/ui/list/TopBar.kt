package app.rydd.ui.list

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.rydd.R
import app.rydd.ui.components.Icon
import app.rydd.ui.components.RyddIcons
import app.rydd.ui.components.Text
import app.rydd.ui.theme.PreviewSurface
import app.rydd.ui.theme.Rydd
import app.rydd.ui.theme.ThemePreviews

val TopBarHeight = 52.dp

@Composable
fun TopBar(
    title: String,
    collapsed: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    background: (() -> Color)? = null,
    actions: @Composable BoxScope.() -> Unit = {},
) {
    val colors = Rydd.colors
    val progress by animateFloatAsState(if (collapsed) 1f else 0f, tween(180))
    Box(
        modifier
            .fillMaxWidth()
            .drawBehind {
                drawRect(background?.invoke() ?: colors.canvas)
                if (progress > 0f) {
                    drawLine(
                        colors.separator.copy(alpha = progress),
                        Offset(0f, size.height),
                        Offset(size.width, size.height),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
            }
            .statusBarsPadding()
            .height(TopBarHeight),
    ) {
        BarButton(RyddIcons.Back, stringResource(R.string.a11y_back), onBack, Modifier.align(Alignment.CenterStart).padding(start = 6.dp))
        Text(
            title,
            style = Rydd.type.title,
            maxLines = 1,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 64.dp)
                .graphicsLayer {
                    alpha = progress
                    translationY = (1 - progress) * 6.dp.toPx()
                },
        )
        actions()
    }
}

@Composable
fun BarButton(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(onClickLabel = label, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, tint = Rydd.colors.accent, size = 24.dp)
    }
}

@ThemePreviews
@Composable
private fun TopBarPreview() {
    PreviewSurface {
        Column {
            TopBar(title = "Garden shed", collapsed = false, onBack = {})
            TopBar(title = "Garden shed", collapsed = true, onBack = {})
        }
    }
}
