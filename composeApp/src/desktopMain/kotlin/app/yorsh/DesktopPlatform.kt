package app.yorsh

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import org.jaudiotagger.audio.AudioFileIO
import org.jetbrains.skia.Image as SkiaImage
import java.awt.Desktop
import java.awt.FileDialog
import java.awt.Frame
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.InetAddress
import java.net.URI
import javax.imageio.ImageIO
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.Clip
import javax.sound.sampled.LineEvent
import java.util.Base64

actual fun appDataDir(): String {
    val os = System.getProperty("os.name").orEmpty().lowercase()
    val base = if (os.contains("win")) {
        System.getenv("APPDATA") ?: System.getProperty("user.home")
    } else {
        System.getProperty("user.home")
    }
    return File(base, ".yorsh").absolutePath
}

actual fun appVersion(): String = "0.0.1"

actual fun platformLabel(): String {
    val os = System.getProperty("os.name").orEmpty()
    return if (os.contains("win", ignoreCase = true)) "Windows" else "Desktop"
}

actual fun deviceLabel(): String =
    runCatching { InetAddress.getLocalHost().hostName }.getOrDefault("PC")

actual fun createAudioPlayer(): AudioPlayer = DesktopAudioPlayer()

actual fun decodeImageData(dataUrl: String?): ImageBitmap? {
    if (dataUrl.isNullOrBlank()) return null
    return runCatching {
        val payload = if (dataUrl.contains(',')) dataUrl.substringAfter(',') else dataUrl
        val bytes = Base64.getDecoder().decode(payload)
        SkiaImage.makeFromEncoded(bytes).toComposeImageBitmap()
    }.getOrNull()
}

actual fun imageToDataUrl(path: String): String? {
    return runCatching {
        val original = ImageIO.read(File(path)) ?: return null
        val side = minOf(original.width, original.height)
        val cropped = original.getSubimage((original.width - side) / 2, (original.height - side) / 2, side, side)
        val scaled = BufferedImage(512, 512, BufferedImage.TYPE_INT_RGB)
        val graphics = scaled.createGraphics()
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
        graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
        graphics.drawImage(cropped, 0, 0, 512, 512, null)
        graphics.dispose()
        val out = ByteArrayOutputStream()
        ImageIO.write(scaled, "jpg", out)
        "data:image/jpeg;base64," + Base64.getEncoder().encodeToString(out.toByteArray())
    }.getOrNull()
}

actual fun audioDurationMs(path: String): Long {
    return runCatching {
        val audio = AudioFileIO.read(File(path))
        (audio.audioHeader?.trackLength?.toLong() ?: 0L) * 1000L
    }.getOrDefault(0L)
}

actual suspend fun googleSignIn(clientId: String): GoogleResult {
    return GoogleResult(
        error = "O login com Google usa o Credential Manager do Android. No Windows, use o modo offline — a sincronização e o player funcionam igual."
    )
}

actual suspend fun downloadAndInstallApk(url: String, fileName: String): String {
    return runCatching {
        openExternal(url)
        "Abrindo a página de releases. Baixe o instalador do Windows para atualizar."
    }.getOrElse { "Não foi possível abrir a página de atualização: ${it.message}" }
}

actual fun openExternal(url: String) {
    runCatching {
        if (Desktop.isDesktopSupported()) {
            Desktop.getDesktop().browse(URI(url))
        }
    }
}

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
}

@Composable
actual fun rememberAudioPicker(onResult: (List<String>) -> Unit): () -> Unit {
    val current by rememberUpdatedState(onResult)
    return {
        val dialog = FileDialog(null as Frame?, "Escolher músicas", FileDialog.LOAD)
        dialog.isMultipleMode = true
        dialog.isVisible = true
        val files = dialog.files?.map { it.absolutePath }.orEmpty()
        current(files)
    }
}

@Composable
actual fun rememberImagePicker(onResult: (String?) -> Unit): () -> Unit {
    val current by rememberUpdatedState(onResult)
    return {
        val dialog = FileDialog(null as Frame?, "Escolher imagem", FileDialog.LOAD)
        dialog.isVisible = true
        val file = dialog.file
        current(if (file != null) File(dialog.directory, file).absolutePath else null)
    }
}

private class DesktopAudioPlayer : AudioPlayer {
    private var clip: Clip? = null
    private var callback: ((Boolean, Boolean) -> Unit)? = null

    override fun load(path: String) {
        runCatching {
            clip?.stop()
            clip?.close()
            val stream = AudioSystem.getAudioInputStream(File(path))
            val next = AudioSystem.getClip()
            next.open(stream)
            next.addLineListener { event ->
                if (event.type == LineEvent.Type.STOP) {
                    val atEnd = next.framePosition >= next.frameLength - 1
                    if (atEnd) callback?.invoke(false, true)
                }
            }
            clip = next
        }
    }

    override fun play() {
        runCatching {
            val c = clip ?: return
            if (c.microsecondPosition >= c.microsecondLength - 1000) c.microsecondPosition = 0
            c.start()
        }
    }

    override fun pause() {
        runCatching { clip?.stop() }
    }

    override fun seekTo(ms: Long) {
        runCatching { clip?.microsecondPosition = ms * 1000 }
    }

    override fun release() {
        runCatching {
            clip?.stop()
            clip?.close()
        }
        clip = null
    }

    override fun position(): Long = runCatching { (clip?.microsecondPosition ?: 0L) / 1000 }.getOrDefault(0L)

    override fun duration(): Long = runCatching { (clip?.microsecondLength ?: 0L) / 1000 }.getOrDefault(0L)

    override fun isPlaying(): Boolean = runCatching { clip?.isRunning == true }.getOrDefault(false)

    override fun setOnStateChanged(callback: (playing: Boolean, ended: Boolean) -> Unit) {
        this.callback = callback
    }
}
