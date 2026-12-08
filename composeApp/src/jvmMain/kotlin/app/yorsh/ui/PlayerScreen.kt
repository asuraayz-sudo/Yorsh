package app.yorsh.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.yorsh.DiscType
import app.yorsh.data.YorshStore

@Composable
fun PlayerScreen(store: YorshStore, visible: Boolean) {
    val player = store.player
    val track = player.current
    val disc = store.disc(track?.discId)
    val art = disc?.image

    AnimatedVisibility(
        visible = visible && track != null,
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(tween(260)),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(tween(220))
    ) {
        if (track == null) return@AnimatedVisibility
        val zoomTransition = rememberInfiniteTransition(label = "art")
        val zoom by zoomTransition.animateFloat(
            initialValue = 1.06f,
            targetValue = 1.16f,
            animationSpec = infiniteRepeatable(tween(20000, easing = LinearEasing), RepeatMode.Reverse),
            label = "zoom"
        )

        Box(Modifier.fillMaxSize().background(YorshColors.Bg)) {
            if (art != null) {
                DataImage(
                    art,
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { scaleX = zoom; scaleY = zoom }
                        .blur(70.dp),
                    contentScale = ContentScale.Crop
                )
            } else {
                DottedBackground()
                LineTexture()
            }
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0f to YorshColors.Bg.copy(alpha = 0.55f),
                        0.45f to YorshColors.Bg.copy(alpha = 0.72f),
                        1f to YorshColors.Bg
                    )
                )
            )

            BoxWithConstraints(Modifier.fillMaxSize()) {
                val coverSize = minOf(maxWidth - 80.dp, maxHeight * 0.40f)
                Column(
                    Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircleButton(Icons.Rounded.KeyboardArrowDown, { player.closePlayer() }, size = 42.dp, filled = true)
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            MonoLabel("TOCANDO AGORA")
                            Spacer(Modifier.height(3.dp))
                            Text(
                                disc?.name.orEmpty(),
                                color = YorshColors.TextSecondary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(Modifier.size(42.dp))
                    }

                    Spacer(Modifier.weight(0.10f))
                    Box(
                        Modifier
                            .size(coverSize)
                            .clip(RoundedCornerShape(34.dp))
                            .background(YorshColors.Surface)
                            .border(1.dp, YorshColors.StrokeStrong, RoundedCornerShape(34.dp))
                    ) {
                        if (art != null) {
                            DataImage(art, Modifier.fillMaxSize())
                        } else {
                            Box(
                                Modifier.fillMaxSize().background(
                                    Brush.linearGradient(listOf(YorshColors.SurfaceSoft, YorshColors.Bg))
                                ),
                                contentAlignment = Alignment.Center
                            ) {
                                YorshMark(coverSize * 0.3f, YorshColors.TextPrimary.copy(alpha = 0.4f))
                            }
                        }
                        Box(
                            Modifier.fillMaxSize().background(
                                Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    0.65f to Color.Transparent,
                                    1f to YorshColors.Bg.copy(alpha = 0.35f)
                                )
                            )
                        )
                    }
                    Spacer(Modifier.weight(0.12f))

                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                track.title,
                                color = YorshColors.TextPrimary,
                                fontSize = 23.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.5).sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(5.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    track.artist.ifBlank { "Yorsh" },
                                    color = YorshColors.TextSecondary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (disc?.type == DiscType.WORK) {
                                    Text("  ·  ", color = YorshColors.TextTertiary, fontSize = 11.sp)
                                    Text(
                                        "TAKE ${track.take}",
                                        color = YorshColors.TextTertiary,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 9.sp
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        TypeBadge(disc?.type ?: DiscType.SINGLE)
                    }

                    Spacer(Modifier.height(16.dp))
                    val duration = if (player.durationMs > 0) player.durationMs else track.durationMs
                    val fraction = if (duration > 0) (player.positionMs.toFloat() / duration).coerceIn(0f, 1f) else 0f
                    Slider(
                        value = fraction,
                        onValueChange = { value ->
                            if (duration > 0) player.seekTo((value * duration).toLong())
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = SliderDefaults.colors(
                            thumbColor = YorshColors.TextPrimary,
                            activeTrackColor = YorshColors.TextPrimary,
                            inactiveTrackColor = YorshColors.TextPrimary.copy(alpha = 0.16f)
                        )
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(formatTime(player.positionMs), color = YorshColors.TextTertiary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                        Text(formatTime(duration), color = YorshColors.TextTertiary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircleButton(
                            Icons.Rounded.Shuffle,
                            { player.shuffle = !player.shuffle },
                            size = 42.dp,
                            tint = if (player.shuffle) YorshColors.TextPrimary else YorshColors.TextTertiary
                        )
                        CircleButton(Icons.Rounded.SkipPrevious, { player.previous() }, size = 54.dp, tint = YorshColors.TextPrimary)
                        Box(
                            Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(YorshColors.TextPrimary)
                                .pressable { player.togglePlay() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (player.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                null,
                                tint = YorshColors.Bg,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        CircleButton(Icons.Rounded.SkipNext, { player.next() }, size = 54.dp, tint = YorshColors.TextPrimary)
                        CircleButton(
                            if (player.repeatOne) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                            { player.repeatOne = !player.repeatOne },
                            size = 42.dp,
                            tint = if (player.repeatOne) YorshColors.TextPrimary else YorshColors.TextTertiary
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        MonoLabel("A SEGUIR")
                        Spacer(Modifier.weight(1f))
                        MonoLabel("${player.queue.size} NA FILA")
                    }
                    Spacer(Modifier.height(4.dp))
                    LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
                        itemsIndexed(player.queue, key = { _, item -> item.id }) { index, item ->
                            val current = item.id == track.id
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(15.dp))
                                    .background(if (current) YorshColors.TextPrimary.copy(alpha = 0.07f) else Color.Transparent)
                                    .pressable { player.play(item, player.queue) }
                                    .padding(horizontal = 8.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    (index + 1).toString().padStart(2, '0'),
                                    color = YorshColors.TextTertiary,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    modifier = Modifier.width(24.dp)
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        item.title,
                                        color = if (current) YorshColors.TextPrimary else YorshColors.TextSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = if (current) FontWeight.SemiBold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    formatDuration(item.durationMs),
                                    color = YorshColors.TextTertiary,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
