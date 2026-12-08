package app.yorsh

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import java.io.File

class ExoAudioPlayer : AudioPlayer {
    private val player: ExoPlayer = ExoPlayer.Builder(AndroidContext.app).build()
    private var callback: ((Boolean, Boolean) -> Unit)? = null

    init {
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                super.onIsPlayingChanged(isPlaying)
                if (isPlaying) callback?.invoke(true, false)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                super.onPlaybackStateChanged(playbackState)
                if (playbackState == Player.STATE_ENDED) callback?.invoke(false, true)
                if (playbackState == Player.STATE_READY) callback?.invoke(player.isPlaying, false)
            }
        })
    }

    override fun load(path: String) {
        player.setMediaItem(MediaItem.fromUri(Uri.fromFile(File(path))))
        player.prepare()
    }

    override fun play() {
        player.play()
    }

    override fun pause() {
        player.pause()
    }

    override fun seekTo(ms: Long) {
        player.seekTo(ms)
    }

    override fun release() {
        player.release()
    }

    override fun position(): Long = player.currentPosition.coerceAtLeast(0)

    override fun duration(): Long {
        val duration = player.duration
        return if (duration > 0) duration else 0L
    }

    override fun isPlaying(): Boolean = player.isPlaying

    override fun setOnStateChanged(callback: (playing: Boolean, ended: Boolean) -> Unit) {
        this.callback = callback
    }
}
