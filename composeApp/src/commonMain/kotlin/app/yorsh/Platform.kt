package app.yorsh

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap

data class GoogleAccount(
    val id: String,
    val name: String,
    val email: String?,
    val avatar: String?
)

data class GoogleResult(
    val account: GoogleAccount? = null,
    val error: String? = null
)

interface AudioPlayer {
    fun load(path: String)
    fun play()
    fun pause()
    fun seekTo(ms: Long)
    fun release()
    fun position(): Long
    fun duration(): Long
    fun isPlaying(): Boolean
    fun setOnStateChanged(callback: (playing: Boolean, ended: Boolean) -> Unit)
}

expect fun appDataDir(): String
expect fun appVersion(): String
expect fun platformLabel(): String
expect fun deviceLabel(): String
expect fun createAudioPlayer(): AudioPlayer
expect fun decodeImageData(dataUrl: String?): ImageBitmap?
expect fun imageToDataUrl(path: String): String?
expect fun audioDurationMs(path: String): Long
expect suspend fun googleSignIn(clientId: String): GoogleResult
expect suspend fun downloadAndInstallApk(url: String, fileName: String): String
expect fun openExternal(url: String)

@Composable
expect fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit)

@Composable
expect fun rememberAudioPicker(onResult: (List<String>) -> Unit): () -> Unit

@Composable
expect fun rememberImagePicker(onResult: (String?) -> Unit): () -> Unit
