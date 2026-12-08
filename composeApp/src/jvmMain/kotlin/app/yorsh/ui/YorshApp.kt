package app.yorsh.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.yorsh.PlatformBackHandler
import app.yorsh.appVersion
import app.yorsh.data.YorshStore
import app.yorsh.downloadAndInstallApk
import app.yorsh.net.UpdateChecker
import app.yorsh.net.UpdateInfo
import app.yorsh.openExternal
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

sealed interface Screen {
    data object Home : Screen
    data class Folder(val id: String) : Screen
    data class Disc(val id: String) : Screen
    data object Sync : Screen
    data object Settings : Screen
}

@Composable
fun YorshApp() {
    YorshTheme {
        val store = remember { YorshStore() }
        DisposableEffect(store) {
            onDispose {
                store.player.release()
                store.sync.shutdown()
            }
        }
        Box(Modifier.fillMaxSize().background(YorshColors.Bg)) {
            if (store.data.profile == null) {
                AuthFlow(store)
            } else {
                MainShell(store)
            }
        }
    }
}

@Composable
private fun MainShell(store: YorshStore) {
    var stack by remember { mutableStateOf(listOf<Screen>(Screen.Home)) }
    var update by remember { mutableStateOf<UpdateInfo?>(null) }
    var updateMessage by remember { mutableStateOf<String?>(null) }
    var installing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val current = stack.last()

    fun open(screen: Screen) {
        stack = stack + screen
    }

    fun back() {
        if (stack.size > 1) stack = stack.dropLast(1)
    }

    PlatformBackHandler(enabled = store.player.isOpen || stack.size > 1) {
        if (store.player.isOpen) store.player.closePlayer() else back()
    }

    LaunchedEffect(Unit) {
        store.sync.startServerIfConfigured()
        delay(700)
        runCatching { store.sync.autoConnect() }
    }

    LaunchedEffect(Unit) {
        delay(3000)
        val found = runCatching { UpdateChecker.check() }.getOrNull()
        if (found != null) update = found
    }

    Box(Modifier.fillMaxSize().background(YorshColors.Bg)) {
        DottedBackground()
        LineTexture(alpha = 0.028f)

        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) {
                AnimatedContent(
                    targetState = current,
                    transitionSpec = {
                        (fadeIn(tween(300)) + scaleIn(initialScale = 0.972f, animationSpec = tween(340, easing = FastOutSlowInEasing)))
                            .togetherWith(fadeOut(tween(180)) + scaleOut(targetScale = 1.015f, animationSpec = tween(240)))
                    },
                    label = "screen"
                ) { screen ->
                    when (screen) {
                        Screen.Home -> HomeScreen(
                            store = store,
                            onOpenFolder = { id -> open(Screen.Folder(id)) },
                            onOpenSync = { stack = listOf(Screen.Sync) },
                            onOpenSettings = { stack = listOf(Screen.Settings) }
                        )
                        is Screen.Folder -> FolderScreen(
                            store = store,
                            folderId = screen.id,
                            onBack = { back() },
                            onOpenDisc = { id -> open(Screen.Disc(id)) }
                        )
                        is Screen.Disc -> DiscScreen(
                            store = store,
                            discId = screen.id,
                            onBack = { back() }
                        )
                        Screen.Sync -> SyncScreen(store)
                        Screen.Settings -> SettingsScreen(store)
                    }
                }
            }

            if (store.player.current != null) {
                MiniPlayerBar(store) { store.player.openPlayer() }
            }
            if (stack.size == 1) {
                val tab = when (current) {
                    Screen.Sync -> "sync"
                    Screen.Settings -> "settings"
                    else -> "home"
                }
                BottomBar(tab) { key ->
                    stack = listOf(
                        when (key) {
                            "sync" -> Screen.Sync
                            "settings" -> Screen.Settings
                            else -> Screen.Home
                        }
                    )
                }
            }
        }

        PlayerScreen(store, store.player.isOpen)
    }

    update?.let { info ->
        YorshDialog("Atualização disponível", { update = null }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MonoLabel("NOVA VERSÃO")
                Spacer(Modifier.width(8.dp))
                Text("v${info.version}", color = YorshColors.TextPrimary, fontSize = 14.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                info.notes.lineSequence().filter { it.isNotBlank() }.take(6).joinToString("\n")
                    .ifBlank { "Melhorias e correções." },
                color = YorshColors.TextSecondary,
                fontSize = 12.sp,
                lineHeight = 18.sp
            )
            if (updateMessage != null) {
                Spacer(Modifier.height(10.dp))
                Text(updateMessage!!, color = YorshColors.TextTertiary, fontSize = 11.sp, lineHeight = 16.sp)
            }
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                YorshButton("Depois", { update = null }, filled = false)
                Spacer(Modifier.width(10.dp))
                YorshButton(
                    "Baixar e instalar",
                    onClick = {
                        val url = info.apkUrl
                        if (url.isNullOrBlank()) {
                            openExternal(info.pageUrl)
                        } else {
                            installing = true
                            scope.launch {
                                val result = downloadAndInstallApk(url, "Yorsh.apk")
                                installing = false
                                updateMessage = result
                            }
                        }
                    },
                    loading = installing
                )
            }
        }
    }
}

@Composable
fun SplashMark() {
    Box(Modifier.fillMaxSize().background(YorshColors.Bg), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            YorshMark(64.dp)
            Spacer(Modifier.height(14.dp))
            MonoLabel("YORSH ${appVersion()}", color = YorshColors.TextTertiary)
            Spacer(Modifier.height(6.dp))
            Text("carregando", color = Color.Transparent, fontSize = 1.sp)
        }
    }
}
