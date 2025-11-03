package app.rydd.ui.schedule

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import app.rydd.ui.components.Text
import app.rydd.ui.components.rememberHaptics
import app.rydd.ui.theme.PreviewSurface
import app.rydd.ui.theme.Rydd
import app.rydd.ui.theme.ThemePreviews
import kotlinx.coroutines.flow.distinctUntilChanged
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.abs

private val RowHeight = 40.dp
private const val Visible = 5

@Composable
fun TimeWheel(time: LocalTime, onChange: (LocalTime) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val twentyFour = remember { DateFormat.is24HourFormat(context) }
    val hourFormat = remember(locale, twentyFour) { DateTimeFormatter.ofPattern(if (twentyFour) "HH" else "h a", locale) }
    val current by rememberUpdatedState(time)
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(RowHeight)
                .background(Rydd.colors.sunken, RoundedCornerShape(10.dp)),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Wheel(
                count = 24,
                initial = time.hour,
                label = { LocalTime.of(it, 0).format(hourFormat) },
                onSelect = { onChange(current.withHour(it)) },
                modifier = Modifier.width(96.dp),
            )
            Text(":", style = Rydd.type.title, modifier = Modifier.padding(horizontal = 4.dp))
            Wheel(
                count = 12,
                initial = time.minute / 5,
                label = { "%02d".format(it * 5) },
                onSelect = { onChange(current.withMinute(it * 5)) },
                modifier = Modifier.width(72.dp),
            )
        }
    }
}

@Composable
private fun Wheel(count: Int, initial: Int, label: (Int) -> String, onSelect: (Int) -> Unit, modifier: Modifier) {
    val haptics = rememberHaptics()
    val state = rememberLazyListState(initialFirstVisibleItemIndex = initial)
    val rowPx = with(LocalDensity.current) { RowHeight.toPx() }
    val select by rememberUpdatedState(onSelect)
    LaunchedEffect(state) {
        var first = true
        snapshotFlow { centred(state, rowPx) }.distinctUntilChanged().collect {
            if (!first) haptics.tick()
            first = false
            select(it.coerceIn(0, count - 1))
        }
    }
    LazyColumn(
        state = state,
        flingBehavior = rememberSnapFlingBehavior(state),
        contentPadding = PaddingValues(vertical = RowHeight * (Visible / 2)),
        modifier = modifier.height(RowHeight * Visible),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        items(count) { index ->
            val distance by remember { derivedStateOf { abs(index - fractionalCentre(state, rowPx)) } }
            Box(
                Modifier
                    .height(RowHeight)
                    .graphicsLayer {
                        alpha = (1f - distance * 0.32f).coerceIn(0.15f, 1f)
                        val scale = 1f - (distance * 0.06f).coerceAtMost(0.2f)
                        scaleX = scale
                        scaleY = scale
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(label(index), style = Rydd.type.title)
            }
        }
    }
}

private fun fractionalCentre(state: LazyListState, rowPx: Float): Float =
    state.firstVisibleItemIndex + state.firstVisibleItemScrollOffset / rowPx

private fun centred(state: LazyListState, rowPx: Float): Int =
    (fractionalCentre(state, rowPx) + 0.5f).toInt()

@ThemePreviews
@Composable
private fun TimeWheelPreview() {
    PreviewSurface {
        TimeWheel(time = LocalTime.of(9, 30), onChange = {}, modifier = Modifier.padding(16.dp))
    }
}
