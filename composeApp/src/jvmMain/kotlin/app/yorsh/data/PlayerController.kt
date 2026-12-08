package app.yorsh.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.yorsh.Track
import app.yorsh.createAudioPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class PlayerController(private val store: YorshStore) {
    private val audio = createAudioPlayer()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    var current by mutableStateOf<Track?>(null)
        private set
    var queue by mutableStateOf<List<Track>>(emptyList())
        private set
    var isPlaying by mutableStateOf(false)
        private set
    var positionMs by mutableStateOf(0L)
        private set
    var durationMs by mutableStateOf(0L)
        private set
    var isOpen by mutableStateOf(false)
    var shuffle by mutableStateOf(false)
    var repeatOne by mutableStateOf(false)

    init {
        audio.setOnStateChanged { playing, ended ->
            scope.launch {
                isPlaying = playing
                if (ended) onEnded()
            }
        }
        scope.launch {
            while (isActive) {
                if (isPlaying) {
                    val pos = audio.position()
                    if (pos >= 0) positionMs = pos
                    val dur = audio.duration()
                    if (dur > 0) durationMs = dur
                }
                delay(400)
            }
        }
    }

    fun play(track: Track, list: List<Track> = emptyList()) {
        val fileOk = runCatching {
            val f = store.audioFile(track)
            if (!f.exists()) return
            audio.load(f.absolutePath)
            true
        }.getOrDefault(false)
        if (!fileOk) return
        current = track
        queue = list.ifEmpty { listOf(track) }
        positionMs = 0L
        durationMs = if (track.durationMs > 0) track.durationMs else audio.duration()
        audio.play()
        isPlaying = true
    }

    fun togglePlay() {
        val track = current ?: return
        if (isPlaying) {
            audio.pause()
            isPlaying = false
        } else {
            if (audio.position() >= audio.duration() - 500 && audio.duration() > 0) audio.seekTo(0)
            audio.play()
            isPlaying = true
        }
    }

    fun seekTo(ms: Long) {
        val target = ms.coerceAtLeast(0)
        audio.seekTo(target)
        positionMs = target
    }

    fun next() {
        val list = queue
        if (list.isEmpty()) return
        val index = list.indexOfFirst { it.id == current?.id }
        val nextIndex = when {
            shuffle && list.size > 1 -> {
                var n = index
                while (n == index) n = list.indices.random()
                n
            }
            else -> (index + 1).mod(list.size)
        }
        play(list[nextIndex], list)
    }

    fun previous() {
        val list = queue
        if (list.isEmpty()) return
        if (positionMs > 4000) {
            seekTo(0)
            return
        }
        val index = list.indexOfFirst { it.id == current?.id }
        val prevIndex = if (index <= 0) list.lastIndex else index - 1
        play(list[prevIndex], list)
    }

    private fun onEnded() {
        if (repeatOne) {
            seekTo(0)
            audio.play()
            isPlaying = true
        } else {
            val list = queue
            val index = list.indexOfFirst { it.id == current?.id }
            if (!shuffle && !repeatOne && index == list.lastIndex) {
                isPlaying = false
                positionMs = durationMs
            } else {
                next()
            }
        }
    }

    fun openPlayer() {
        if (current != null) isOpen = true
    }

    fun closePlayer() {
        isOpen = false
    }

    fun release() {
        scope.cancel()
        audio.release()
    }
}
