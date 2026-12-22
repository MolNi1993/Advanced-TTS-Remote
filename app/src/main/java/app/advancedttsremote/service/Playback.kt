package app.advancedttsremote.service

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import app.advancedttsremote.BuildConfig
import app.advancedttsremote.app
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class Playing(
    val key: String = "",
    val title: String = "",
    val playing: Boolean = false,
    val loading: Boolean = false,
    val position: Long = 0,
    val duration: Long = 0,
    val speed: Float = 1f,
    val failed: Boolean = false,
)

/** Steuert den Wiedergabedienst aus der Oberfläche und merkt sich je Datei die Hörposition. */
class Playback(private val context: Context) {
    private val _now = MutableStateFlow<Playing?>(null)
    val now: StateFlow<Playing?> = _now
    private var future: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null

    private fun withController(block: (MediaController) -> Unit) {
        controller?.let { if (it.isConnected) return block(it) }
        val f = future?.takeIf { !it.isDone || controller?.isConnected == true } ?: MediaController.Builder(context, SessionToken(context, ComponentName(context, PlaybackService::class.java)))
            .buildAsync().also { future = it }
        f.addListener({
            val c = runCatching { f.get() }.getOrNull()
            if (c != null) {
                if (controller !== c) { controller = c; attach(c) }
                block(c)
            } else _now.value = _now.value?.copy(failed = true, loading = false)
        }, ContextCompat.getMainExecutor(context))
    }

    private fun attach(c: MediaController) {
        c.addListener(object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) = refresh()
            override fun onPlayerError(error: PlaybackException) = refresh()
        })
        context.app.scope.launch {
            var ticks = 0
            while (controller === c && c.isConnected) {
                delay(500)
                if (c.isPlaying) { refresh(); if (++ticks % 10 == 0) remember(c) }
            }
        }
    }

    private fun refresh() {
        val c = controller ?: return
        val item = c.currentMediaItem
        if (item == null) { _now.value = null; return }
        if (!c.isPlaying) remember(c)
        _now.value = Playing(
            item.mediaId, item.mediaMetadata.title?.toString().orEmpty(), c.isPlaying,
            c.playbackState == Player.STATE_BUFFERING && c.playWhenReady, c.currentPosition.coerceAtLeast(0), c.duration.coerceAtLeast(0),
            c.playbackParameters.speed, c.playerError != null,
        )
    }

    private fun remember(c: MediaController) {
        val key = c.currentMediaItem?.mediaId ?: return
        if (c.playerError != null || c.playbackState == Player.STATE_IDLE) return
        val end = c.duration > 0 && c.currentPosition > c.duration - 5000
        context.app.prefs.setPosition(key, if (end || c.playbackState == Player.STATE_ENDED) 0 else c.currentPosition)
    }

    fun play(key: String, title: String) {
        val local = context.app.prefs.downloads.value[key]
        val uri = local?.let { Uri.parse(it.uri) } ?: Uri.parse("${PlaybackService.SCHEME}://file/$key")
        _now.value = Playing(key, title, loading = true)
        withController { c ->
            c.setMediaItem(
                MediaItem.Builder().setMediaId(key).setMimeType("audio/mpeg")
                    .setRequestMetadata(MediaItem.RequestMetadata.Builder().setMediaUri(uri).build())
                    .setMediaMetadata(MediaMetadata.Builder().setTitle(title).setArtist(BuildConfig.PC_APP).build()).build(),
                context.app.prefs.position(key),
            )
            c.prepare()
            c.play()
        }
    }

    fun toggle() = withController { c ->
        when {
            c.isPlaying -> c.pause()
            c.playerError != null -> { c.prepare(); c.play() }
            c.playbackState == Player.STATE_ENDED -> { c.seekTo(0); c.play() }
            else -> c.play()
        }
    }

    fun seek(ms: Long) = withController { it.seekTo(ms); refresh() }
    fun back() = withController { it.seekBack() }
    fun forward() = withController { it.seekForward() }
    fun speed(v: Float) = withController { it.setPlaybackSpeed(v) }

    fun stop() {
        _now.value = null
        val c = controller?.takeIf { it.isConnected } ?: return
        remember(c)
        c.stop()
        c.clearMediaItems()
    }
}
