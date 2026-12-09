package app.yorsh.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import app.yorsh.Folder
import app.yorsh.data.YorshStore
import app.yorsh.imageToDataUrl
import app.yorsh.rememberImagePicker

@Composable
fun FolderScreen(
    store: YorshStore,
    folderId: String,
    onBack: () -> Unit,
    onOpenDisc: (String) -> Unit
) {
    val folder = store.folder(folderId)
    if (folder == null) {
        Column(Modifier.fillMaxSize()) {
            TopBar("Pasta", onBack = onBack)
            EmptyState("Pasta não encontrada", "Ela pode ter sido excluída.")
        }
        return
    }
    val discs = store.discsOfFolder(folder.id)
    var creating by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Disc?>(null) }
    var deleting by remember { mutableStateOf<Disc?>(null) }

    val listState = rememberLazyGridState()
    val hazeState = rememberFrostedState()
    val collapse = rememberHeaderCollapse(listState)

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().frostSource(hazeState)) {
        LazyVerticalGrid(
            state = listState,
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = HeaderContentTopPadding, bottom = 26.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                FolderHero(folder, discs.size) { editing = null }
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                SectionHeader("Discos") {
                    Row(
                        Modifier
                            .clip(CircleShape)
                            .pressable { creating = true }
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Add, null, tint = YorshColors.TextSecondary, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("novo", color = YorshColors.TextSecondary, fontSize = 13.sp)
                    }
                }
            }
            if (discs.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyState(
                        title = "Nenhum disco aqui",
                        subtitle = "Crie um EP, single, álbum ou um Work para começar a subir faixas.",
                        action = {
                            Row(
                                Modifier
                                    .clip(CircleShape)
                                    .background(YorshColors.TextPrimary)
                                    .pressable { creating = true }
                                    .padding(horizontal = 18.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Criar disco", color = YorshColors.Bg, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                        }
                    )
                }
            }
            itemsIndexed(discs, key = { _, disc -> disc.id }) { index, disc ->
                DiscCard(
                    store = store,
                    disc = disc,
                    index = index,
                    onOpen = { onOpenDisc(disc.id) },
                    onEdit = { editing = disc },
                    onDelete = { deleting = disc }
                )
            }
            item {
                AddDiscCard { creating = true }
            }
        }
        }
        YorshScreenHeader(
            title = folder.name,
            subtitle = "${discs.size} DISCO${if (discs.size == 1) "" else "S"} • ${folderCreatedText(folder)}",
            hazeState = hazeState,
            collapse = collapse,
            onBack = onBack,
            trailing = {
                CircleButton(Icons.Rounded.Add, { creating = true }, size = 42.dp, filled = true)
            }
        )
    }

    if (creating) DiscEditorDialog(store, folder.id, null) { creating = false }
    editing?.let { disc -> DiscEditorDialog(store, folder.id, disc) { editing = null } }
    deleting?.let { disc ->
        YorshDialog("Excluir disco?", { deleting = null }) {
            Text(
                "O disco \"${disc.name}\" e suas faixas serão apagados deste dispositivo.",
                color = YorshColors.TextSecondary,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
            Spacer(Modifier.height(22.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                YorshButton("Cancelar", { deleting = null }, filled = false)
                Spacer(Modifier.width(10.dp))
                YorshButton("Excluir", { store.deleteDisc(disc.id); deleting = null })
            }
        }
    }
}

@Composable
private fun FolderHero(folder: Folder, discCount: Int, onCoverClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(108.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(YorshColors.Surface)
                .border(1.dp, YorshColors.StrokeStrong, RoundedCornerShape(28.dp))
                .pressable(onClick = onCoverClick)
        ) {
            if (folder.image != null) {
                DataImage(folder.image, Modifier.fillMaxSize())
            } else {
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.linearGradient(listOf(YorshColors.SurfaceSoft, YorshColors.Surface))
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Album, null, tint = YorshColors.TextPrimary.copy(alpha = 0.5f), modifier = Modifier.size(40.dp))
                }
            }
        }
        Spacer(Modifier.width(18.dp))
        Column(Modifier.weight(1f)) {
            MonoLabel("PASTA")
            Spacer(Modifier.height(7.dp))
            Text(
                folder.name,
                color = YorshColors.TextPrimary,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.7).sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(9.dp))
            MonoLabel("$discCount DISCO${if (discCount == 1) "" else "S"} • ${folderCreatedText(folder)}")
        }
    }
}

private fun folderCreatedText(folder: Folder): String {
    return if (folder.createdAt > 0) "CRIADA" else "LOCAL"
}

@Composable
private fun DiscCard(
    store: YorshStore,
    disc: Disc,
    index: Int,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    val count = store.tracksOfDisc(disc.id).size
    Column(Modifier.reveal(index)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(24.dp))
                .background(YorshColors.Surface)
                .border(1.dp, YorshColors.Stroke, RoundedCornerShape(24.dp))
                .pressable(onClick = onOpen)
        ) {
            if (disc.image != null) {
                DataImage(disc.image, Modifier.fillMaxSize())
            } else {
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.linearGradient(listOf(YorshColors.SurfaceElevated, YorshColors.Surface, YorshColors.Bg))
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Album, null, tint = YorshColors.TextPrimary.copy(alpha = 0.5f), modifier = Modifier.size(48.dp))
                }
            }
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(0f to Color.Transparent, 0.6f to Color.Transparent, 1f to YorshColors.Bg.copy(alpha = 0.72f))
                )
            )
            Box(Modifier.align(Alignment.TopStart).padding(10.dp)) {
                TypeBadge(disc.type)
            }
            Box(Modifier.align(Alignment.TopEnd).padding(6.dp)) {
                CircleButton(Icons.Rounded.MoreVert, { menu = true }, size = 34.dp, filled = true)
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(
                        text = { Text("Editar disco", color = YorshColors.TextPrimary, fontSize = 14.sp) },
                        leadingIcon = { Icon(Icons.Rounded.Edit, null, tint = YorshColors.TextSecondary) },
                        onClick = { menu = false; onEdit() }
                    )
                    DropdownMenuItem(
                        text = { Text("Excluir", color = YorshColors.Red, fontSize = 14.sp) },
                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = YorshColors.Red) },
                        onClick = { menu = false; onDelete() }
                    )
                }
            }
        }
        Spacer(Modifier.height(9.dp))
        Text(
            disc.name,
            color = YorshColors.TextPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(3.dp))
        MonoLabel("$count FAIXA${if (count == 1) "" else "S"}")
    }
}

@Composable
private fun AddDiscCard(onClick: () -> Unit) {
    Column(Modifier.reveal(6)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, YorshColors.StrokeStrong, RoundedCornerShape(24.dp))
                .pressable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.Add, null, tint = YorshColors.TextSecondary, modifier = Modifier.size(26.dp))
                Spacer(Modifier.height(6.dp))
                MonoLabel("NOVO DISCO")
            }
        }
        Spacer(Modifier.height(9.dp))
        Text("Adicionar", color = YorshColors.TextTertiary, fontSize = 14.sp)
        Spacer(Modifier.height(3.dp))
        MonoLabel("EP • SINGLE • ÁLBUM • WORK")
    }
}

@Composable
fun DiscEditorDialog(store: YorshStore, folderId: String, disc: Disc?, onDismiss: () -> Unit) {
    var name by remember(disc?.id) { mutableStateOf(disc?.name.orEmpty()) }
    var image by remember(disc?.id) { mutableStateOf(disc?.image) }
    var type by remember(disc?.id) { mutableStateOf(disc?.type ?: DiscType.SINGLE) }
    val pick = rememberImagePicker { path ->
        if (path != null) image = imageToDataUrl(path)
    }
    YorshDialog(if (disc == null) "Novo disco" else "Editar disco", onDismiss) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SquareImagePicker(image) { pick() }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                MonoLabel("NOME")
                Spacer(Modifier.height(7.dp))
                YorshTextField(name, { if (it.length <= 48) name = it }, "Ex.: Noite Aberta")
            }
        }
        Spacer(Modifier.height(18.dp))
        MonoLabel("TIPO")
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TypeChip("EP", type == DiscType.EP, Modifier.weight(1f)) { type = DiscType.EP }
                TypeChip("SINGLE", type == DiscType.SINGLE, Modifier.weight(1f)) { type = DiscType.SINGLE }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TypeChip("ALBUM", type == DiscType.ALBUM, Modifier.weight(1f)) { type = DiscType.ALBUM }
                TypeChip("WORK", type == DiscType.WORK, Modifier.weight(1f)) { type = DiscType.WORK }
            }
        }
        if (type == DiscType.WORK) {
            Spacer(Modifier.height(9.dp))
            Text(
                "Work permite subir a mesma faixa mais de uma vez (takes).",
                color = YorshColors.TextTertiary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            "Capa opcional, sempre 1:1. Toque na imagem para escolher.",
            color = YorshColors.TextTertiary,
            fontSize = 12.sp
        )
        if (image != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                "Remover capa",
                color = YorshColors.TextSecondary,
                fontSize = 12.sp,
                modifier = Modifier.pressable { image = null }.padding(vertical = 4.dp)
            )
        }
        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            YorshButton("Cancelar", onDismiss, filled = false)
            Spacer(Modifier.width(10.dp))
            YorshButton(
                "Salvar",
                onClick = {
                    if (disc == null) {
                        store.createDisc(folderId, name, type, image)
                    } else {
                        store.renameDisc(disc.id, name)
                        store.setDiscType(disc.id, type)
                        store.setDiscImage(disc.id, image)
                    }
                    onDismiss()
                },
                enabled = name.isNotBlank()
            )
        }
    }
}

@Composable
private fun TypeChip(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .clip(CircleShape)
            .background(if (selected) YorshColors.TextPrimary else Color.Transparent)
            .border(1.dp, if (selected) Color.Transparent else YorshColors.StrokeStrong, CircleShape)
            .pressable(onClick = onClick)
            .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = if (selected) YorshColors.Bg else YorshColors.TextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp
        )
    }
}
