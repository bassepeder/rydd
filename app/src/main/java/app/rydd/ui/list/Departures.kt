package app.rydd.ui.list

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import app.rydd.data.Entry
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class DepartingRows(val rows: List<ListRow>, val leaving: Set<String>)

private class Departure(val row: ListRow, val after: String?, val index: Int, val until: Long)

private class Departures {
    var previous: List<ListRow> = emptyList()
    val pending = mutableListOf<Departure>()
}

// Keeps a row that left the list (moved, scheduled, deleted) in place long enough to shrink away.
// has to happen during composition, a frame later it flashes
@Composable
fun departingRows(rows: List<ListRow>, millis: Long): DepartingRows {
    val holder = remember { Departures() }
    var expired by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    return remember(rows, expired) {
        val now = SystemClock.uptimeMillis()
        val present = rows.mapTo(HashSet()) { it.key }
        holder.pending.removeAll { now >= it.until || it.row.key in present }
        val departing = holder.pending.mapTo(HashSet()) { it.row.key }

        holder.previous.forEachIndexed { index, row ->
            if (row !is ListRow.Item || row.entry !is Entry.TaskEntry) return@forEachIndexed
            if (row.key in present || row.key in departing) return@forEachIndexed
            val after = holder.previous.subList(0, index).lastOrNull { it.key in present || it.key in departing }?.key
            holder.pending += Departure(row, after, index, now + millis)
            departing += row.key
            scope.launch {
                delay(millis)
                expired++
            }
        }

        val merged = rows.toMutableList()
        holder.pending.sortedBy { it.index }.forEach { departure ->
            val at = departure.after?.let { key -> merged.indexOfFirst { it.key == key } }
            merged.add(
                when {
                    at == null -> 0
                    at < 0 -> departure.index.coerceAtMost(merged.size)
                    else -> at + 1
                },
                departure.row,
            )
        }
        holder.previous = merged
        DepartingRows(merged, departing)
    }
}
