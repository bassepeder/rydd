package app.rydd.ui.list

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import app.rydd.data.ListSection
import app.rydd.ui.components.Icon
import app.rydd.ui.components.RyddIcons
import app.rydd.ui.theme.PreviewSurface
import app.rydd.ui.theme.Rydd
import app.rydd.ui.theme.ThemePreviews

class PlusDropState(private val listState: LazyListState) {
    var active by mutableStateOf(false)
    var gap by mutableStateOf<Int?>(null)
        private set
    var overInbox by mutableStateOf(false)
        private set
    // Far enough left in a project it makes a heading instead.
    var headingMode by mutableStateOf(false)
        private set
    var listLeft = 0f
    var pointerY = 0f
        private set
    var listTop = 0f
    var inboxCenter = Offset.Zero
    var inboxRadius = 0f

    fun update(
        at: Offset,
        rows: List<ListRow>,
        first: ListSection?,
        headingEdge: Float?,
        allowed: (ListSection) -> Boolean,
    ): Boolean {
        pointerY = at.y - listTop
        val wasInbox = overInbox
        val wasHeading = headingMode
        val before = gap
        overInbox = (at - inboxCenter).getDistance() < inboxRadius
        headingMode = !overInbox && headingEdge != null && at.x - listLeft < headingEdge
        gap = if (overInbox) null else slotAt(at.y - listTop, rows, first, allowed)
        return gap != before || overInbox != wasInbox || headingMode != wasHeading
    }

    fun reset() {
        active = false
        gap = null
        overInbox = false
        headingMode = false
    }

    private fun slotAt(y: Float, rows: List<ListRow>, first: ListSection?, allowed: (ListSection) -> Boolean): Int? {
        val info = listState.layoutInfo
        val itemY = y + info.viewportStartOffset
        val keys = rows.map { it.key }
        val visible = info.visibleItemsInfo.filter { it.key in keys }
        val wanted = visible.firstOrNull { it.offset + it.size / 2 > itemY }?.let { keys.indexOf(it.key) }
            ?: visible.lastOrNull()?.let { keys.indexOf(it.key) + 1 }
            ?: rows.size
        fun ok(index: Int) = sectionFor(rows, index, first)?.let(allowed) == true
        if (ok(wanted)) return wanted
        for (distance in 1..rows.size) {
            if (wanted - distance >= 0 && ok(wanted - distance)) return wanted - distance
            if (wanted + distance <= rows.size && ok(wanted + distance)) return wanted + distance
        }
        return null
    }
}

@Composable
fun GapRow(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(horizontal = 12.dp, vertical = 5.dp)
            .background(Rydd.colors.accentSoft, RoundedCornerShape(10.dp)),
    )
}

@Composable
fun InboxTarget(highlighted: Boolean, modifier: Modifier = Modifier) {
    val colors = Rydd.colors
    val scale by animateFloatAsState(if (highlighted) 1.18f else 1f, spring(dampingRatio = 0.5f, stiffness = 700f))
    Box(
        modifier
            .size(56.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(10.dp, CircleShape, ambientColor = colors.scrim, spotColor = colors.scrim)
            .background(if (highlighted) colors.accent else colors.surface, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(RyddIcons.Inbox, tint = if (highlighted) colors.onAccent else colors.accent, size = 24.dp)
    }
}

@ThemePreviews
@Composable
private fun InboxTargetPreview() {
    PreviewSurface {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            InboxTarget(highlighted = false)
            InboxTarget(highlighted = true)
        }
    }
}
