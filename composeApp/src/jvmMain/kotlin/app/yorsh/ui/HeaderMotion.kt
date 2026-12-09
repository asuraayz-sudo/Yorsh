package app.yorsh.ui

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource

@Composable
fun rememberFrostedState(): HazeState = remember { HazeState() }

@Composable
fun Modifier.frostSource(state: HazeState): Modifier = hazeSource(state)

private val HeaderCollapseEasing = CubicBezierEasing(0.57f, 0.53f, 0f, 1f)
private const val HeaderCollapseDurationMs = 700

@Composable
fun rememberHeaderCollapse(state: LazyListState): Float {
    val enterPx = with(LocalDensity.current) { 24.dp.toPx() }
    val exitPx = with(LocalDensity.current) { 6.dp.toPx() }
    val latch = remember(state) { booleanArrayOf(false) }
    val collapsed by remember(state, enterPx, exitPx) {
        derivedStateOf {
            val offset = state.firstVisibleItemScrollOffset.toFloat()
            val next = when {
                state.firstVisibleItemIndex > 0 -> true
                offset > enterPx -> true
                offset < exitPx -> false
                else -> latch[0]
            }
            latch[0] = next
            next
        }
    }
    return animateFloatAsState(
        targetValue = if (collapsed) 1f else 0f,
        animationSpec = tween(durationMillis = HeaderCollapseDurationMs, easing = HeaderCollapseEasing),
        label = "headerCollapse"
    ).value
}

@Composable
fun rememberHeaderCollapse(state: LazyGridState): Float {
    val enterPx = with(LocalDensity.current) { 24.dp.toPx() }
    val exitPx = with(LocalDensity.current) { 6.dp.toPx() }
    val latch = remember(state) { booleanArrayOf(false) }
    val collapsed by remember(state, enterPx, exitPx) {
        derivedStateOf {
            val offset = state.firstVisibleItemScrollOffset.toFloat()
            val next = when {
                state.firstVisibleItemIndex > 0 -> true
                offset > enterPx -> true
                offset < exitPx -> false
                else -> latch[0]
            }
            latch[0] = next
            next
        }
    }
    return animateFloatAsState(
        targetValue = if (collapsed) 1f else 0f,
        animationSpec = tween(durationMillis = HeaderCollapseDurationMs, easing = HeaderCollapseEasing),
        label = "headerCollapse"
    ).value
}

@Composable
fun YorshScreenHeader(
    title: String,
    hazeState: HazeState,
    collapse: Float,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    val c = collapse.coerceIn(0f, 1f)
    val logoSize = 42.dp - 6.dp * c
    val blockHeight = (if (subtitle.isNullOrBlank()) 72.dp else 108.dp) * (1f - c)

    Box(modifier.fillMaxWidth().zIndex(1f)) {
        Box(
            Modifier
                .matchParentSize()
                .hazeEffect(
                    state = hazeState,
                    style = HazeStyle(
                        backgroundColor = Color.Transparent,
                        tints = emptyList(),
                        blurRadius = 34.dp,
                        noiseFactor = 0f
                    )
                ) {
                    blurEnabled = true
                    tints = listOf(HazeTint(YorshColors.Bg.copy(alpha = 0.14f)))
                    progressive = HazeProgressive.verticalGradient(
                        startIntensity = 1f,
                        endIntensity = 0f
                    )
                }
        )

        Column(Modifier.fillMaxWidth().reveal(0)) {
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) {
                    CircleButton(Icons.Rounded.ArrowBack, onBack, size = 42.dp, filled = true)
                } else {
                    YorshMark(logoSize)
                }
                Text(
                    text = title,
                    modifier = Modifier.weight(1f).alpha(c).padding(start = 12.dp, end = 8.dp),
                    color = YorshColors.TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                trailing?.invoke(this)
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .height(blockHeight)
                    .clipToBounds()
            ) {
                Spacer(Modifier.height(26.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.displayMedium,
                    color = YorshColors.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.graphicsLayer {
                        alpha = 1f - c
                        translationY = -18.dp.toPx() * c
                    }
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = subtitle,
                        color = YorshColors.TextSecondary,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.alpha(1f - c)
                    )
                }
            }
        }
    }
}

val HeaderContentTopPadding = 184.dp
