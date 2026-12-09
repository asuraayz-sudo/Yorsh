package app.yorsh.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.yorsh.Track
import app.yorsh.data.YorshStore

@Composable
fun TopBar(
    title: String? = null,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            CircleButton(Icons.Rounded.ArrowBack, onBack, size = 42.dp, filled = true)
            Spacer(Modifier.width(12.dp))
        } else {
            YorshMark(28.dp)
            Spacer(Modifier.width(10.dp))
        }
        Column(Modifier.weight(1f)) {
            if (title != null) {
                Text(
                    title,
                    color = YorshColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                MonoLabel(subtitle)
            }
        }
        actions()
    }
}

@Composable
fun MiniPlayerBar(store: YorshStore, onOpen: () -> Unit) {
    val track = store.player.current ?: return
    val disc = store.disc(track.discId)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 5.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(YorshColors.SurfaceElevated.copy(alpha = 0.94f))
            .border(1.dp, YorshColors.StrokeStrong, RoundedCornerShape(22.dp))
            .pressable(onClick = onOpen)
            .padding(7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp))) {
            DataImage(disc?.image, Modifier.fillMaxWidth().height(42.dp))
            if (disc?.image == null) {
                Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                    YorshMark(16.dp, YorshColors.TextTertiary)
                }
            }
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(
                track.title,
                color = YorshColors.TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(1.dp))
            Text(
                track.artist.ifBlank { disc?.name.orEmpty() },
                color = YorshColors.TextTertiary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        CircleButton(
            icon = if (store.player.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            onClick = { store.player.togglePlay() },
            size = 38.dp,
            filled = true
        )
    }
}

@Composable
fun BottomBar(current: String, onSelect: (String) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(YorshColors.Stroke))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomBarItem("home", "Biblioteca", Icons.Rounded.Home, current, onSelect, Modifier.weight(1f))
            BottomBarItem("sync", "Sincronizar", Icons.Rounded.Sync, current, onSelect, Modifier.weight(1f))
            BottomBarItem("settings", "Ajustes", Icons.Rounded.Settings, current, onSelect, Modifier.weight(1f))
        }
    }
}

@Composable
private fun BottomBarItem(
    key: String,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    current: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val selected = current == key
    Column(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .pressable { onSelect(key) }
            .padding(vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            icon,
            label,
            tint = if (selected) YorshColors.TextPrimary else YorshColors.TextTertiary,
            modifier = Modifier.size(21.dp)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            label,
            color = if (selected) YorshColors.TextPrimary else YorshColors.TextTertiary,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
fun MessagePill(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(CircleShape)
            .background(YorshColors.TextPrimary)
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        Text(text, color = YorshColors.Bg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun SquareImagePicker(
    image: String?,
    size: androidx.compose.ui.unit.Dp = 90.dp,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        Modifier
            .size(size)
            .clip(shape)
            .background(YorshColors.SurfaceSoft)
            .border(1.dp, YorshColors.StrokeStrong, shape)
            .pressable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (image != null) {
            DataImage(image, Modifier.fillMaxWidth().height(size))
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Rounded.Image,
                    null,
                    tint = YorshColors.TextTertiary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.height(5.dp))
                MonoLabel("IMAGEM", color = YorshColors.TextTertiary)
            }
        }
    }
}

@Composable
fun TrackArt(track: Track, discImage: String?, size: androidx.compose.ui.unit.Dp = 52.dp, corner: androidx.compose.ui.unit.Dp = 14.dp) {
    Box(Modifier.size(size).clip(RoundedCornerShape(corner))) {
        if (discImage != null) {
            DataImage(discImage, Modifier.fillMaxWidth().height(size))
        } else {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(size)
                    .background(YorshColors.SurfaceSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.MusicNote,
                    null,
                    tint = YorshColors.TextTertiary,
                    modifier = Modifier.size(size * 0.4f)
                )
            }
        }
    }
}

@Composable
fun StatusDot(active: Boolean, color: Color = if (active) YorshColors.Green else YorshColors.TextTertiary) {
    Box(Modifier.size(7.dp).clip(CircleShape).background(color))
}
