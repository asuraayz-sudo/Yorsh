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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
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
import app.yorsh.Folder
import app.yorsh.data.YorshStore
import app.yorsh.imageToDataUrl
import app.yorsh.rememberImagePicker

@Composable
fun HomeScreen(
    store: YorshStore,
    onOpenFolder: (String) -> Unit,
    onOpenSync: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val profile = store.data.profile ?: return
    val folders = store.data.folders
    var creating by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Folder?>(null) }
    var deleting by remember { mutableStateOf<Folder?>(null) }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            YorshMark(30.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("YORSH", color = YorshColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                MonoLabel("uploader local")
            }
            CircleButton(Icons.Rounded.CloudUpload, onOpenSync, size = 42.dp, filled = true)
            Spacer(Modifier.width(8.dp))
            Avatar(profile.avatar, profile.name, size = 42.dp, modifier = Modifier.pressable(onClick = onOpenSettings))
        }

        Column(Modifier.padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(10.dp))
            Text(
                "Sua biblioteca.",
                color = YorshColors.TextPrimary,
                fontSize = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-1.2).sp
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusDot(store.sync.connected)
                Spacer(Modifier.width(7.dp))
                MonoLabel(
                    if (store.sync.connected) "CONECTADO • ${store.sync.connectedName.orEmpty()}"
                    else "${folders.size} PASTA${if (folders.size == 1) "" else "S"} • ARQUIVO LOCAL"
                )
            }
            Spacer(Modifier.height(18.dp))
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 26.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            if (folders.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyState(
                        title = "Comece com uma pasta",
                        subtitle = "Você precisa de pelo menos uma pasta para guardar seus discos e faixas.",
                        action = {
                            CreatePill("Criar pasta") { creating = true }
                        }
                    )
                }
            }

            itemsIndexed(folders, key = { _, folder -> folder.id }) { index, folder ->
                FolderCard(
                    store = store,
                    folder = folder,
                    index = index,
                    onOpen = { onOpenFolder(folder.id) },
                    onEdit = { editing = folder },
                    onDelete = { deleting = folder }
                )
            }

            item {
                AddFolderCard { creating = true }
            }
        }
    }

    if (creating) {
        FolderEditorDialog(store, null) { creating = false }
    }
    editing?.let { folder ->
        FolderEditorDialog(store, folder) { editing = null }
    }
    deleting?.let { folder ->
        YorshDialog("Excluir pasta?", { deleting = null }) {
            Text(
                "A pasta \"${folder.name}\" e todos os discos e faixas dentro dela serão apagados deste dispositivo.",
                color = YorshColors.TextSecondary,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
            Spacer(Modifier.height(22.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                YorshButton("Cancelar", { deleting = null }, filled = false)
                Spacer(Modifier.width(10.dp))
                YorshButton("Excluir", {
                    store.deleteFolder(folder.id)
                    deleting = null
                })
            }
        }
    }
}

@Composable
private fun CreatePill(text: String, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(CircleShape)
            .background(YorshColors.TextPrimary)
            .pressable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.Add, null, tint = YorshColors.Bg, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(7.dp))
        Text(text, color = YorshColors.Bg, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    }
}

@Composable
private fun FolderCard(
    store: YorshStore,
    folder: Folder,
    index: Int,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    val count = store.discsOfFolder(folder.id).size
    Column(Modifier.reveal(index)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(26.dp))
                .background(YorshColors.Surface)
                .border(1.dp, YorshColors.Stroke, RoundedCornerShape(26.dp))
                .pressable(onClick = onOpen)
        ) {
            if (folder.image != null) {
                DataImage(folder.image, Modifier.fillMaxSize())
            } else {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(YorshColors.SurfaceElevated, YorshColors.Surface, YorshColors.Bg)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Folder, null, tint = YorshColors.TextPrimary.copy(alpha = 0.55f), modifier = Modifier.size(58.dp))
                }
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.6f to Color.Transparent,
                            1f to YorshColors.Bg.copy(alpha = 0.75f)
                        )
                    )
            )
            MonoLabel(
                "PASTA",
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(YorshColors.Bg.copy(alpha = 0.55f))
                    .padding(horizontal = 7.dp, vertical = 3.dp),
                color = YorshColors.TextPrimary
            )
            Box(Modifier.align(Alignment.TopEnd).padding(6.dp)) {
                CircleButton(Icons.Rounded.MoreVert, { menu = true }, size = 34.dp, filled = true)
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(
                        text = { Text("Editar pasta", color = YorshColors.TextPrimary, fontSize = 14.sp) },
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
        Spacer(Modifier.height(10.dp))
        Text(
            folder.name,
            color = YorshColors.TextPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(3.dp))
        MonoLabel("$count DISCO${if (count == 1) "" else "S"}")
    }
}

@Composable
private fun AddFolderCard(onClick: () -> Unit) {
    Column(Modifier.reveal(8)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(26.dp))
                .background(Color.Transparent)
                .border(1.dp, YorshColors.StrokeStrong, RoundedCornerShape(26.dp))
                .pressable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.Add, null, tint = YorshColors.TextSecondary, modifier = Modifier.size(26.dp))
                Spacer(Modifier.height(6.dp))
                MonoLabel("NOVA PASTA")
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("Adicionar", color = YorshColors.TextTertiary, fontSize = 14.sp)
        Spacer(Modifier.height(3.dp))
        MonoLabel("CRIAR")
    }
}

@Composable
fun FolderEditorDialog(store: YorshStore, folder: Folder?, onDismiss: () -> Unit) {
    var name by remember(folder?.id) { mutableStateOf(folder?.name.orEmpty()) }
    var image by remember(folder?.id) { mutableStateOf(folder?.image) }
    val pick = rememberImagePicker { path ->
        if (path != null) image = imageToDataUrl(path)
    }
    YorshDialog(if (folder == null) "Nova pasta" else "Editar pasta", onDismiss) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SquareImagePicker(image) { pick() }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                MonoLabel("NOME")
                Spacer(Modifier.height(7.dp))
                YorshTextField(name, { if (it.length <= 40) name = it }, "Ex.: Demos 2026")
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(
            "A capa é opcional e sempre quadrada (1:1). Toque na imagem para escolher.",
            color = YorshColors.TextTertiary,
            fontSize = 12.sp,
            lineHeight = 17.sp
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
        Spacer(Modifier.height(22.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            YorshButton("Cancelar", onDismiss, filled = false)
            Spacer(Modifier.width(10.dp))
            YorshButton(
                "Salvar",
                onClick = {
                    if (folder == null) {
                        store.createFolder(name, image)
                    } else {
                        store.renameFolder(folder.id, name)
                        store.setFolderImage(folder.id, image)
                    }
                    onDismiss()
                },
                enabled = name.isNotBlank()
            )
        }
    }
}
