package app.advancedttsremote.service

import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import app.advancedttsremote.MainActivity
import app.advancedttsremote.app
import app.advancedttsremote.net.ApiException
import kotlinx.coroutines.runBlocking
import okhttp3.Call
import java.io.IOException

/** Spielt MP3-Dateien direkt vom PC („advtts:“-Adressen) oder vom Handy, auch im Hintergrund. */
@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {
    private var session: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val link = app.link
        // Client und Adresse erst beim Öffnen bestimmen: Der Weg zum PC kann sich während des Hörens ändern
        val http = OkHttpDataSource.Factory(Call.Factory { req -> link.client(req.header(PIN).orEmpty()).newCall(req.newBuilder().removeHeader(PIN).build()) })
        val resolving = ResolvingDataSource.Factory(http) { spec: DataSpec ->
            if (spec.uri.scheme != SCHEME) spec else runBlocking {
                try {
                    link.call { api, ep ->
                        api.probe(ep)
                        spec.buildUpon().setUri(Uri.parse(api.fileUrl(ep, spec.uri.lastPathSegment.orEmpty()).toString()))
                            .setHttpRequestHeaders(mapOf("Authorization" to "Bearer ${api.pc.token}", PIN to api.pc.fingerprint)).build()
                    }
                } catch (e: ApiException) {
                    throw IOException(e)
                }
            }
        }
        val player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(DefaultDataSource.Factory(this, resolving)))
            .setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_SPEECH).build(), true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .setSeekBackIncrementMs(15_000)
            .setSeekForwardIncrementMs(30_000)
            .build()
        session = MediaSession.Builder(this, player)
            .setCallback(object : MediaSession.Callback {
                // Die Adresse einer Datei wird nicht mit dem Eintrag übertragen, sondern steht in den Anfragedaten
                override fun onAddMediaItems(mediaSession: MediaSession, controller: MediaSession.ControllerInfo, mediaItems: MutableList<MediaItem>): ListenableFuture<MutableList<MediaItem>> =
                    Futures.immediateFuture(mediaItems.mapNotNull { m ->
                        m.requestMetadata.mediaUri?.takeIf { it.scheme == SCHEME || it.scheme == "content" }?.let { m.buildUpon().setUri(it).build() }
                    }.toMutableList())
            })
            .setSessionActivity(PendingIntent.getActivity(this, 7, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        val p = session?.player
        if (p == null || !p.playWhenReady || p.mediaItemCount == 0) stopSelf()
    }

    override fun onDestroy() {
        session?.run { player.release(); release() }
        session = null
        super.onDestroy()
    }

    companion object {
        const val SCHEME = "advtts"
        private const val PIN = "X-Advtts-Pin"
    }
}
