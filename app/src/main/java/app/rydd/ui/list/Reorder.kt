package app.rydd.ui.list

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import app.rydd.data.Entry
import app.rydd.data.ListSection

sealed interface ListRow {
    val key: String
    val section: ListSection

    data class Header(override val section: ListSection) : ListRow {
        override val key get() = "h-${section.key}"
    }

    data class Item(override val section: ListSection, val entry: Entry) : ListRow {
        override val key get() = entry.key
    }

    data class Gap(override val section: ListSection) : ListRow {
        override val key get() = "gap"
    }
}

// Rows above the first header belong to the first section, if it has none.
fun sectionFor(rows: List<ListRow>, index: Int, first: ListSection?): ListSection? {
    for (i in index - 1 downTo 0) {
        when (val row = rows[i]) {
            is ListRow.Header -> return row.section
            is ListRow.Item, is ListRow.Gap -> if (row.section.header == null) return row.section
        }
    }
    return first?.takeIf { it.header == null }
}

fun neighbourTask(rows: List<ListRow>, index: Int, step: Int): Entry.TaskEntry? {
    var i = index + step
    while (i in rows.indices) {
        when (val row = rows[i]) {
            is ListRow.Header -> return null
            is ListRow.Item -> return row.entry as? Entry.TaskEntry
            is ListRow.Gap -> {}
        }
        i += step
    }
    return null
}

fun rowsOf(sections: List<ListSection>): List<ListRow> = sections.flatMap { section ->
    listOfNotNull(section.header?.let { ListRow.Header(section) }) + section.entries.map { ListRow.Item(section, it) }
}

data class Drop(val taskKey: String, val section: ListSection, val above: Entry.TaskEntry?, val below: Entry.TaskEntry?)

class ReorderState(
    private val listState: LazyListState,
    private val canDrop: (from: ListSection, to: ListSection) -> Boolean,
) {
    var rows by mutableStateOf<List<ListRow>?>(null)
        private set
    var dragging by mutableStateOf<String?>(null)
        private set
    private var origin: ListSection? = null
    private var firstSection: ListSection? = null
    private var startOffset = 0
    private var delta by mutableFloatStateOf(0f)
    var pointerY = 0f
        private set

    val draggingOffset: Float
        get() {
            val info = itemInfo(dragging ?: return 0f) ?: return 0f
            return startOffset + delta - info.offset
        }

    private fun itemInfo(key: String): LazyListItemInfo? =
        listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }

    fun start(source: List<ListRow>, first: ListSection?, at: Offset): Boolean {
        // item offsets don't include the top content padding, pointer positions do
        val y = at.y.toInt() + listState.layoutInfo.viewportStartOffset
        val hit = listState.layoutInfo.visibleItemsInfo.firstOrNull { y in it.offset..(it.offset + it.size) }
            ?: return false
        val row = source.firstOrNull { it.key == hit.key } as? ListRow.Item ?: return false
        if (row.entry !is Entry.TaskEntry || !row.entry.task.isOpen) return false
        rows = source
        firstSection = first
        dragging = row.key
        origin = row.section
        startOffset = hit.offset
        delta = 0f
        pointerY = at.y
        return true
    }

    fun drag(dy: Float, y: Float) {
        val key = dragging ?: return
        val current = rows ?: return
        delta += dy
        pointerY = y
        val info = itemInfo(key) ?: return
        val middle = info.offset + draggingOffset + info.size / 2f
        val target = listState.layoutInfo.visibleItemsInfo.firstOrNull { other ->
            other.key != key && middle.toInt() in other.offset..(other.offset + other.size) &&
                current.any { it.key == other.key }
        } ?: return
        val from = current.indexOfFirst { it.key == key }
        val to = current.indexOfFirst { it.key == target.key }
        if (from < 0 || to < 0) return
        val passedMiddle = if (to > from) middle > target.offset + target.size / 2f else middle < target.offset + target.size / 2f
        if (!passedMiddle) return
        val moved = current.toMutableList().apply { add(to, removeAt(from)) }
        val section = sectionFor(moved, to, firstSection) ?: return
        if (!canDrop(origin ?: return, section)) return
        rows = moved
        onMoved?.invoke()
    }

    var onMoved: (() -> Unit)? = null

    fun drop(): Drop? {
        val key = dragging ?: return null
        val current = rows ?: return null
        val index = current.indexOfFirst { it.key == key }
        val section = sectionFor(current, index, firstSection)
        dragging = null
        if (section == null) {
            rows = null
            return null
        }
        return Drop(key, section, neighbourTask(current, index, -1), neighbourTask(current, index, 1))
    }

    // Wait for the list to reload after a drop, or the row flickers back for a frame.
    fun settle() {
        if (dragging == null) rows = null
    }

    fun cancel() {
        dragging = null
        rows = null
    }
}

fun Modifier.reorderable(
    state: ReorderState,
    rows: () -> Pair<List<ListRow>, ListSection?>,
    enabled: Boolean,
    onStart: () -> Unit,
    onDrop: (Drop) -> Unit,
): Modifier = pointerInput(enabled) {
    if (!enabled) return@pointerInput
    detectDragGesturesAfterLongPress(
        onDragStart = { offset ->
            // Long press on the checkbox opens its status menu.
            val (source, first) = rows()
            if (offset.x > 56f * density && state.start(source, first, offset)) onStart()
        },
        onDrag = { change, amount ->
            if (state.dragging != null) {
                change.consume()
                state.drag(amount.y, change.position.y)
            }
        },
        onDragEnd = { state.drop()?.let(onDrop) },
        onDragCancel = { state.cancel() },
    )
}
