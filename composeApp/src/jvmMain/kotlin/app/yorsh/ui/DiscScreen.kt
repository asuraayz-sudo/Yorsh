package app.yorsh.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.yorsh.Disc
import app.yorsh.DiscType
import app.yorsh.Track
import app.yorsh.data.YorshStore
import app.yorsh.rememberAudioPicker
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun DiscScreen(
    store: YorshStore,
    discId: String,
    onBack: () -> Unit
) {
    val disc = store.disc(discId)
    if (disc == null) {
        Column(Modifier.fillMaxSize()) {
            TopBar("Disco", onBack = onBack)
            EmptyState("Disco não encontrado", "Ele pode ter sido excluído.")
        }
        return
    }
    val folder = store.folder(disc.folderId)
    val tracks = store.tracksOfDisc(disc.id)
    var renaming by remember { mutableStateOf<Track?>(null) }
    var deleting by remember { mutableStateOf<Track?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val addAudio = rememberAudioPicker { paths ->
        if (paths.isNotEmpty()) {
            var added = 0
            paths.forEach { path ->
                if (store.addTrack(disc.id, path) != null) added++
            }
            message = if (added > 0) "$added faixa(s) adicionada(s)" else "Não foi possível adicionar"
            if (added > 0 && store.sync.connected) {
                scope.launch { store.sync.fullSync() }
            }
        }
    }

    LaunchedEffect(message) {
        if (message != null) {
            delay(2600)
            message = null
        }
    }

    val listState = rememberLazyListState()
    val hazeState = rememberFrostedState()
    val collapse = rememberHeaderCollapse(listState)

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().frostSource(hazeState)) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = HeaderContentTopPadding,
                    bottom = 30.dp
                )
            ) {
                item {
                    DiscHero(store, disc, tracks.size, onPlay = {
                        if (tracks.isNotEmpty()) store.player.play(tracks.first(), tracks)
                    })
                }
                item {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(YorshColors.TextPrimary)
                            .pressable { addAudio() }
                            .padding(vertical = 13.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Add, null, tint = YorshColors.Bg, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Adicionar faixas", color = YorshColors.Bg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                item {
                    Spacer(Modifier.height(14.dp))
                    SectionHeader("Faixas") {
                        MonoLabel("${tracks.size}")
                    }
                }
                if (tracks.isEmpty()) {
                    item {
                        EmptyState(
                            title = "Nenhuma faixa",
                            subtitle = "Adicione arquivos de áudio deste dispositivo. Eles também podem chegar pela sincronização.",
                            action = {
                                Row(
                                    Modifier
                                        .clip(CircleShape)
                                        .background(YorshColors.TextPrimary)
                                        .pressable { addAudio() }
                                        .padding(horizontal = 18.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Escolher arquivos", color = YorshColors.Bg, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                }
                            }
                        )
                    }
                }
                itemsIndexed(tracks, key = { _, track -> track.id }) { index, track ->
                    TrackRow(
                        store = store,
                        disc = disc,
                        track = track,
                        index = index,
                        onPlay = { store.player.play(track, tracks) },
                        onRename = { renaming = track },
                        onDelete = { deleting = track }
                    )
                }
            }
        }
        YorshScreenHeader(
            title = disc.name,
            subtitle = "${disc.type.name} • ${tracks.size} FAIXA${if (tracks.size == 1) "" else "S"}${folder?.let { " • ${it.name}" }.orEmpty()}",
            hazeState = hazeState,
            collapse = collapse,
            onBack = onBack,
            trailing = {
                CircleButton(Icons.Rounded.Add, { addAudio() }, size = 42.dp, filled = true)
            }
        )

        if (message != null) {
            MessagePill(message!!, Modifier.align(Alignment.BottomCenter).padding(bottom = 26.dp))
        }
    }

    renaming?.let { track ->
        var title by remember(track.id) { mutableStateOf(track.title) }
        YorshDialog("Renomear faixa", { renaming = null }) {
            YorshTextField(title, { if (it.length <= 80) title = it }, "Título")
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                YorshButton("Cancelar", { renaming = null }, filled = false)
                Spacer(Modifier.width(10.dp))
                YorshButton("Salvar", {
                    store.renameTrack(track.id, title)
                    renaming = null
                }, enabled = title.isNotBlank())
            }
        }
    }
    deleting?.let { track ->
        YorshDialog("Excluir faixa?", { deleting = null }) {
            Text(
                "\"${track.title}\" será apagada deste dispositivo.",
                color = YorshColors.TextSecondary,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
            Spacer(Modifier.height(22.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                YorshButton("Cancelar", { deleting = null }, filled = false)
                Spacer(Modifier.width(10.dp))
                YorshButton("Excluir", { store.deleteTrack(track.id); deleting = null })
            }
        }
    }
}

@Composable
private fun DiscHero(store: YorshStore, disc: Disc, trackCount: Int, onPlay: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(118.dp)
                .clip(RoundedCornerShape(30.dp))
                .background(YorshColors.Surface)
                .border(1.dp, YorshColors.StrokeStrong, RoundedCornerShape(30.dp))
        ) {
            if (disc.image != null) {
                DataImage(disc.image, Modifier.fillMaxSize())
            } else {
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.linearGradient(listOf(YorshColors.SurfaceSoft, YorshColors.Surface))
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    YorshMark(38.dp, YorshColors.TextPrimary.copy(alpha = 0.45f))
                }
            }
        }
        Spacer(Modifier.width(18.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TypeBadge(disc.type)
                if (disc.type == DiscType.WORK) {
                    Spacer(Modifier.width(6.dp))
                    MonoLabel("TAKES")
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                disc.name,
                color = YorshColors.TextPrimary,
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.7).sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(9.dp))
            MonoLabel("$trackCount FAIXA${if (trackCount == 1) "" else "S"}")
        }
    }
}

@Composable
private fun TrackRow(
    store: YorshStore,
    disc: Disc,
    track: Track,
    index: Int,
    onPlay: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val isCurrent = store.player.current?.id == track.id
    val playing = isCurrent && store.player.isPlaying
    var menu by remember { mutableStateOf(false) }

    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .pressable(onClick = onPlay)
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(contentAlignment = Alignment.Center) {
            TrackArt(track, disc.image, size = 48.dp, corner = 13.dp)
            if (isCurrent) {
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(YorshColors.Bg.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        null,
                        tint = YorshColors.TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                track.title,
                color = if (isCurrent) YorshColors.TextPrimary else YorshColors.TextPrimary.copy(alpha = 0.92f),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (track.artist.isNotBlank()) {
                    Text(track.artist, color = YorshColors.TextTertiary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(" · ", color = YorshColors.TextTertiary, fontSize = 11.sp)
                }
                Text(formatDuration(track.durationMs), color = YorshColors.TextTertiary, fontSize = 11.sp)
                if (disc.type == DiscType.WORK) {
                    Text(" · TAKE ${track.take}", color = YorshColors.TextTertiary, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, fontSize = 10.sp)
                }
            }
        }
        Spacer(Modifier.width(6.dp))
        Box {
            CircleButton(Icons.Rounded.MoreVert, { menu = true }, size = 34.dp, tint = YorshColors.TextTertiary)
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(
                    text = { Text("Renomear", color = YorshColors.TextPrimary, fontSize = 14.sp) },
                    leadingIcon = { Icon(Icons.Rounded.Edit, null, tint = YorshColors.TextSecondary) },
                    onClick = { menu = false; onRename() }
                )
                DropdownMenuItem(
                    text = { Text("Excluir", color = YorshColors.Red, fontSize = 14.sp) },
                    leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = YorshColors.Red) },
                    onClick = { menu = false; onDelete() }
                )
            }
        }
    }
}
