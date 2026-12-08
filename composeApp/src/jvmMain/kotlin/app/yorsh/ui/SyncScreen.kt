package app.yorsh.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.yorsh.data.YorshStore
import kotlinx.coroutines.launch

@Composable
fun SyncScreen(store: YorshStore) {
    val sync = store.sync
    val settings = store.data.settings
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var code by remember { mutableStateOf("") }
    var manualHost by remember { mutableStateOf("") }
    var showManual by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 30.dp)
    ) {
        item {
            Text(
                "Sincronizar.",
                color = YorshColors.TextPrimary,
                fontSize = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-1.2).sp
            )
            Spacer(Modifier.height(7.dp))
            Text(
                "Passe músicas do PC para o Android — ou o contrário — pela sua rede local.",
                color = YorshColors.TextTertiary,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
            Spacer(Modifier.height(22.dp))
        }

        item {
            MonoLabel("SERVIDOR NESTE DISPOSITIVO")
            Spacer(Modifier.height(8.dp))
            GlassCard {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    StatusDot(sync.serverRunning)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (sync.serverRunning) "Servidor ativo" else "Servidor desligado",
                        color = YorshColors.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.weight(1f))
                    MonoLabel(if (sync.serverRunning) "PORTA ${sync.serverPort}" else "OFFLINE")
                }
                if (sync.serverRunning) {
                    Spacer(Modifier.height(18.dp))
                    Text(
                        "CÓDIGO DE CONEXÃO",
                        color = YorshColors.TextTertiary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        letterSpacing = 2.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            settings.serverCode.chunked(3).joinToString(" "),
                            color = YorshColors.TextPrimary,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 36.sp,
                            letterSpacing = 6.sp
                        )
                        Spacer(Modifier.width(10.dp))
                        CircleButton(
                            Icons.Rounded.ContentCopy,
                            { clipboard.setText(AnnotatedString(settings.serverCode)) },
                            size = 36.dp,
                            tint = YorshColors.TextTertiary
                        )
                        CircleButton(
                            Icons.Rounded.Refresh,
                            { store.renewServerCode() },
                            size = 36.dp,
                            tint = YorshColors.TextTertiary
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    sync.serverHosts.forEach { host ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(4.dp).clip(RoundedCornerShape(2.dp)).background(YorshColors.TextTertiary))
                            Spacer(Modifier.width(7.dp))
                            Text(
                                "$host:${sync.serverPort}",
                                color = YorshColors.TextSecondary,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "No outro dispositivo, abra Yorsh → Sincronizar e digite o código.",
                        color = YorshColors.TextTertiary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
                Spacer(Modifier.height(16.dp))
                YorshButton(
                    text = if (sync.serverRunning) "Desligar servidor" else "Iniciar servidor",
                    onClick = {
                        if (sync.serverRunning) sync.stopServer() else sync.startServer()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    filled = !sync.serverRunning
                )
                Spacer(Modifier.height(6.dp))
                SwitchRow(
                    title = "Iniciar ao abrir o app",
                    subtitle = "O servidor sobe automaticamente com o Yorsh.",
                    checked = settings.autoStartServer,
                    onCheckedChange = { checked ->
                        store.updateSettings { it.copy(autoStartServer = checked) }
                        if (checked && !sync.serverRunning) sync.startServer()
                    }
                )
            }
            Spacer(Modifier.height(24.dp))
        }

        item {
            MonoLabel("CONECTAR A OUTRO DISPOSITIVO")
            Spacer(Modifier.height(8.dp))
            GlassCard {
                if (sync.connected) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        StatusDot(true, YorshColors.Green)
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Conectado",
                                color = YorshColors.TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                sync.connectedName ?: "Servidor local",
                                color = YorshColors.TextTertiary,
                                fontSize = 12.sp
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "As músicas novas dos dois lados são transferidas automaticamente.",
                        color = YorshColors.TextTertiary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                    Spacer(Modifier.height(16.dp))
                    YorshButton(
                        "Sincronizar agora",
                        onClick = { scope.launch { sync.fullSync() } },
                        modifier = Modifier.fillMaxWidth(),
                        loading = sync.busy
                    )
                    Spacer(Modifier.height(9.dp))
                    YorshButton(
                        "Desconectar",
                        onClick = { sync.disconnect() },
                        modifier = Modifier.fillMaxWidth(),
                        filled = false
                    )
                } else {
                    Text(
                        "CÓDIGO DE 6 DÍGITOS DO SERVIDOR",
                        color = YorshColors.TextTertiary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        letterSpacing = 2.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    CodeField(code) { value -> code = value }
                    if (showManual) {
                        Spacer(Modifier.height(10.dp))
                        YorshTextField(
                            manualHost,
                            { manualHost = it.trim() },
                            "IP do servidor (ex.: 192.168.0.12)",
                            keyboardType = KeyboardType.Uri
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier.fillMaxWidth().pressable { showManual = !showManual }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (showManual) "Ocultar IP manual" else "Não achou? Informar IP manual",
                            color = YorshColors.TextTertiary,
                            fontSize = 11.sp
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    YorshButton(
                        "Conectar",
                        onClick = {
                            scope.launch {
                                sync.pair(code, if (showManual) manualHost else "")
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = code.length == 6,
                        loading = sync.busy
                    )
                    Spacer(Modifier.height(14.dp))
                    SwitchRow(
                        title = "Conectar automaticamente",
                        subtitle = "Sempre que este servidor estiver disponível.",
                        checked = settings.autoConnect,
                        onCheckedChange = { checked ->
                            store.updateSettings { it.copy(autoConnect = checked) }
                            if (checked) scope.launch { sync.autoConnect() }
                        }
                    )
                }
            }
        }

        item {
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (sync.busy) {
                    androidx.compose.material3.CircularProgressIndicator(
                        modifier = Modifier.size(13.dp),
                        color = YorshColors.TextSecondary,
                        strokeWidth = 1.5.dp
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    sync.status.ifBlank { "Pronto para conectar." },
                    color = YorshColors.TextTertiary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    lineHeight = 15.sp
                )
            }
            Spacer(Modifier.height(16.dp))
            GlassCard(color = YorshColors.Surface.copy(alpha = 0.55f)) {
                MonoLabel("COMO FUNCIONA")
                Spacer(Modifier.height(8.dp))
                Text(
                    "1. Em um aparelho, inicie o servidor e veja o código.\n" +
                        "2. No outro, digite o código e conecte.\n" +
                        "3. Adicione faixas: elas vão para o outro dispositivo automaticamente.\n" +
                        "Funciona sem internet, só na mesma rede Wi-Fi.",
                    color = YorshColors.TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 19.sp
                )
            }
        }
    }
}

@Composable
private fun CodeField(value: String, onValueChange: (String) -> Unit) {
    BasicTextField(
        value = value,
        onValueChange = { text ->
            onValueChange(text.filter { it.isDigit() }.take(6))
        },
        textStyle = TextStyle(
            color = YorshColors.TextPrimary,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 30.sp,
            letterSpacing = 9.sp,
            textAlign = TextAlign.Center
        ),
        cursorBrush = SolidColor(YorshColors.TextPrimary),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        decorationBox = { inner ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(YorshColors.TextPrimary.copy(alpha = 0.055f))
                    .border(1.dp, YorshColors.StrokeStrong, RoundedCornerShape(20.dp))
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                if (value.isEmpty()) {
                    Text(
                        "000 000",
                        color = YorshColors.TextTertiary.copy(alpha = 0.55f),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 30.sp,
                        letterSpacing = 9.sp
                    )
                }
                inner()
            }
        }
    )
}
