package app.yorsh.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.yorsh.appVersion
import app.yorsh.data.YorshStore
import app.yorsh.downloadAndInstallApk
import app.yorsh.imageToDataUrl
import app.yorsh.net.UpdateChecker
import app.yorsh.net.UpdateInfo
import app.yorsh.openExternal
import app.yorsh.rememberImagePicker
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(store: YorshStore) {
    val profile = store.data.profile ?: return
    var editingProfile by remember { mutableStateOf(false) }
    var signingOut by remember { mutableStateOf(false) }
    var googleId by remember { mutableStateOf(store.data.settings.googleClientId) }
    var checking by remember { mutableStateOf(false) }
    var installing by remember { mutableStateOf(false) }
    var update by remember { mutableStateOf<UpdateInfo?>(null) }
    var updateMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val listState = rememberLazyListState()
    val hazeState = rememberFrostedState()
    val collapse = rememberHeaderCollapse(listState)

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().frostSource(hazeState)) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = HeaderContentTopPadding, bottom = 34.dp)
        ) {
        item {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(profile.avatar, profile.name, size = 60.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            profile.name,
                            color = YorshColors.TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(3.dp))
                        MonoLabel(
                            if (profile.provider == "google") "GOOGLE • ${profile.email.orEmpty()}"
                            else "PERFIL OFFLINE"
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    SmallPill("Editar perfil") { editingProfile = true }
                    SmallPill("Sair", tint = YorshColors.TextSecondary) { signingOut = true }
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        item {
            SettingsCard("Biblioteca") {
                StatRow("Pastas", store.data.folders.size.toString())
                StatRow("Discos", store.data.discs.size.toString())
                StatRow("Faixas", store.data.tracks.size.toString())
                StatRow("Tamanho", formatBytes(store.totalSizeBytes()))
            }
            Spacer(Modifier.height(16.dp))
        }

        item {
            SettingsCard("Conta Google") {
                Text(
                    "O login com Google usa Credential Manager no Android. Informe o Web Client ID do seu projeto no Google Cloud para ativar.",
                    color = YorshColors.TextTertiary,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
                Spacer(Modifier.height(10.dp))
                YorshTextField(
                    googleId,
                    { googleId = it.trim() },
                    "xxxxx.apps.googleusercontent.com",
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                SmallPill("Salvar Client ID") {
                    store.updateSettings { it.copy(googleClientId = googleId) }
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        item {
            SettingsCard("Atualizações") {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Yorsh", color = YorshColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "Versão ${appVersion()}",
                            color = YorshColors.TextTertiary,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    SmallPill(if (checking) "Verificando…" else "Verificar", onClick = {
                        if (!checking) {
                            checking = true
                            updateMessage = null
                            scope.launch {
                                val found = runCatching { UpdateChecker.check() }.getOrNull()
                                checking = false
                                if (found == null) {
                                    updateMessage = "Você está na versão mais recente."
                                } else {
                                    update = found
                                    updateMessage = null
                                }
                            }
                        }
                    })
                }
                if (update != null) {
                    Spacer(Modifier.height(12.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .background(YorshColors.TextPrimary.copy(alpha = 0.06f), androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                            .padding(12.dp)
                    ) {
                        Column {
                            MonoLabel("DISPONÍVEL • v${update!!.version}")
                            Spacer(Modifier.height(6.dp))
                            Text(
                                update!!.notes.lineSequence().firstOrNull { it.isNotBlank() } ?: "Nova versão disponível.",
                                color = YorshColors.TextSecondary,
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                maxLines = 3,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(10.dp))
                            SmallPill(if (installing) "Baixando…" else "Baixar e instalar", icon = Icons.Rounded.Download) {
                                if (!installing) {
                                    val url = update?.apkUrl
                                    if (url.isNullOrBlank()) {
                                        openExternal(update?.pageUrl ?: "https://github.com/${UpdateChecker.REPO}/releases")
                                    } else {
                                        installing = true
                                        scope.launch {
                                            val result = downloadAndInstallApk(url, "Yorsh.apk")
                                            installing = false
                                            updateMessage = result
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (updateMessage != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(updateMessage!!, color = YorshColors.TextTertiary, fontSize = 12.sp, lineHeight = 17.sp)
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "Atualizações são verificadas automaticamente ao abrir o app. No Android, o download instala por cima sem desinstalar.",
                    color = YorshColors.TextTertiary,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }
            Spacer(Modifier.height(16.dp))
        }

        item {
            SettingsCard("Sobre") {
                SettingsRow("Yorsh no GitHub", "github.com/asuraayz-sudo/Yorsh", trailing = {
                    Icon(Icons.Rounded.OpenInNew, null, tint = YorshColors.TextTertiary, modifier = Modifier.size(16.dp))
                }, onClick = { openExternal("https://github.com/asuraayz-sudo/Yorsh") })
                SettingsRow("Feito com", "Compose Multiplatform • Android e Windows")
                SettingsRow("Armazenamento", "Local no dispositivo")
            }
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                MonoLabel("YORSH • v${appVersion()} • LOCAL FIRST")
            }
        }
        }
        }
        YorshScreenHeader(
            title = "Ajustes",
            subtitle = "Perfil, Google, sincronização e atualização",
            hazeState = hazeState,
            collapse = collapse
        )
    }

    if (editingProfile) {
        ProfileEditorDialog(store) { editingProfile = false }
    }
    if (signingOut) {
        YorshDialog("Sair do perfil?", { signingOut = false }) {
            Text(
                "Sua biblioteca continua salva neste dispositivo. Você volta para a tela de entrada e pode criar outro perfil.",
                color = YorshColors.TextSecondary,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
            Spacer(Modifier.height(22.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                YorshButton("Cancelar", { signingOut = false }, filled = false)
                Spacer(Modifier.width(10.dp))
                YorshButton("Sair", { signingOut = false; store.signOut() })
            }
        }
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column {
        MonoLabel(title.uppercase())
        Spacer(Modifier.height(7.dp))
        GlassCard {
            content()
        }
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = YorshColors.TextSecondary, fontSize = 13.sp)
        Spacer(Modifier.weight(1f))
        Text(value, color = YorshColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun SmallPill(
    text: String,
    tint: androidx.compose.ui.graphics.Color = YorshColors.TextPrimary,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .clip(androidx.compose.foundation.shape.CircleShape)
            .background(YorshColors.TextPrimary.copy(alpha = 0.09f))
            .pressable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, color = tint, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ProfileEditorDialog(store: YorshStore, onDismiss: () -> Unit) {
    val profile = store.data.profile ?: return
    var name by remember { mutableStateOf(profile.name) }
    var avatar by remember { mutableStateOf(profile.avatar) }
    val pick = rememberImagePicker { path -> if (path != null) avatar = imageToDataUrl(path) }
    YorshDialog("Editar perfil", onDismiss) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.pressable { pick() }) {
                Avatar(avatar, name, size = 84.dp)
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                MonoLabel("NOME")
                Spacer(Modifier.height(7.dp))
                YorshTextField(name, { if (it.length <= 32) name = it }, "Seu nome")
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("Toque na foto para trocar.", color = YorshColors.TextTertiary, fontSize = 12.sp)
        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            YorshButton("Cancelar", onDismiss, filled = false)
            Spacer(Modifier.width(10.dp))
            YorshButton("Salvar", {
                store.updateProfile(name, avatar, profile.email, profile.provider)
                onDismiss()
            }, enabled = name.isNotBlank())
        }
    }
}
