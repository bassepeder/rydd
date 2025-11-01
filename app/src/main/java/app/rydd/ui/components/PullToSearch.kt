package app.rydd.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import app.rydd.R
import app.rydd.ui.theme.Rydd
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class PullToSearch(
    private val threshold: Float,
    private val scope: CoroutineScope,
    private val onPassThreshold: () -> Unit,
    private val onTrigger: () -> Unit,
) : NestedScrollConnection {
    private val offset = Animatable(0f)
    var armed by mutableStateOf(false)
        private set
    val pull: Float get() = offset.value
    val progress: Float get() = (offset.value / threshold).coerceIn(0f, 1f)

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (offset.value > 0f && available.y < 0f) {
            val used = maxOf(available.y, -offset.value)
            set(offset.value + used)
            return Offset(0f, used)
        }
        return Offset.Zero
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source == NestedScrollSource.UserInput && available.y > 0f) {
            val resistance = 0.6f - 0.3f * progress
            set(offset.value + available.y * resistance)
            return Offset(0f, available.y)
        }
        return Offset.Zero
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        if (offset.value <= 0f) return Velocity.Zero
        if (armed) onTrigger()
        armed = false
        offset.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 500f))
        return available
    }

    private fun set(value: Float) {
        scope.launch { offset.snapTo(value.coerceAtLeast(0f)) }
        val nowArmed = value >= threshold
        if (nowArmed && !armed) onPassThreshold()
        armed = nowArmed
    }
}

@Composable
fun rememberPullToSearch(onTrigger: () -> Unit): PullToSearch {
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    val threshold = with(LocalDensity.current) { 68.dp.toPx() }
    val trigger by rememberUpdatedState(onTrigger)
    return remember { PullToSearch(threshold, scope, onPassThreshold = { haptics.tick() }, onTrigger = { trigger() }) }
}

@Composable
fun PullIndicator(state: PullToSearch, modifier: Modifier = Modifier) {
    if (state.pull <= 0f) return
    val colors = Rydd.colors
    Box(
        modifier.graphicsLayer {
            alpha = state.progress
            val scale = 0.85f + 0.15f * state.progress
            scaleX = scale
            scaleY = scale
            translationY = state.pull / 2 - 24.dp.toPx()
        },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier
                .background(if (state.armed) colors.accent else colors.sunken, RoundedCornerShape(50))
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(RyddIcons.Search, tint = if (state.armed) colors.onAccent else colors.inkSecondary, size = 16.dp)
            Spacer(Modifier.width(6.dp))
            Text(
                stringResource(R.string.search_placeholder),
                style = Rydd.type.caption,
                color = if (state.armed) colors.onAccent else colors.inkSecondary,
            )
        }
    }
}
