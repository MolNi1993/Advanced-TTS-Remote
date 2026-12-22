package app.advancedttsremote.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.net.toUri
import app.advancedttsremote.App
import app.advancedttsremote.R
import app.advancedttsremote.data.DEFAULT_FORMATS
import app.advancedttsremote.data.LibraryFile
import app.advancedttsremote.data.Mode
import app.advancedttsremote.data.PairLink
import app.advancedttsremote.net.Api
import app.advancedttsremote.net.Endpoint
import app.advancedttsremote.net.Event
import app.advancedttsremote.net.LinkState
import app.advancedttsremote.net.Transfers
import app.advancedttsremote.service.LinkService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonElement

/** Verbindet Oberfläche und App-Logik; lebt so lange wie das Fenster. */
class Controller(private val app: App) {
    val pc = app.prefs.pc
    val link = app.link.state
    val snapshot = app.link.snapshot
    val transfers = app.transfers.list
    val downloads = app.prefs.downloads
    val now = app.playback.now

    private val _library = MutableStateFlow<List<LibraryFile>?>(null)
    val library: StateFlow<List<LibraryFile>?> = _library
    private val _loadingLibrary = MutableStateFlow(false)
    val loadingLibrary: StateFlow<Boolean> = _loadingLibrary
    private val _pairing = MutableStateFlow(false)
    val pairing: StateFlow<Boolean> = _pairing

    private val _messages = Channel<String>(8, kotlinx.coroutines.channels.BufferOverflow.DROP_OLDEST)
    val messages: Flow<String> = _messages.receiveAsFlow()

    fun message(text: String) { _messages.trySend(text) }

    /** Sammelt Rückmeldungen, solange das Fenster lebt. */
    fun observe(): Job = app.scope.launch {
        launch { app.transfers.events.collect { message(describe(it)) } }
        // Bibliothek nach dem Verbinden und nach jeder fertigen Datei neu laden
        launch {
            var last: Any? = null
            app.link.snapshot.collect { s ->
                val key = s?.let { it.serverId to it.items.flatMap { i -> i.outputs }.map { o -> o.key }.toSet() }
                if (key != null && key != last) { last = key; loadLibrary() }
                if (s == null) { last = null; _library.value = null }
            }
        }
    }

    private fun describe(e: Event): String = when (e) {
        is Event.Sent -> if (e.startError.isEmpty()) app.getString(R.string.sent, e.name) else app.getString(R.string.sent_not_started, e.name, errorText(app, e.startError))
        is Event.Downloaded -> app.getString(R.string.saved_to, e.name)
        is Event.Failed -> app.getString(R.string.failed_name, e.name, errorText(app, e.code))
    }

    private fun run(block: suspend (Api, Endpoint) -> Unit) = app.scope.launch {
        try {
            app.link.call(block)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            message(errorText(app, e))
        }
    }

    fun action(name: String) { run { api, ep -> api.action(ep, name) } }
    fun item(id: Int, action: String) { run { api, ep -> api.item(ep, id, action) } }
    fun set(values: Map<String, JsonElement>) { run { api, ep -> api.settings(ep, values) } }
    fun retry() = app.link.retry()

    fun loadLibrary() {
        if (_loadingLibrary.value) return
        _loadingLibrary.value = true
        app.scope.launch {
            try {
                _library.value = app.link.call { api, ep -> api.library(ep) }.files
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // die Anzeige „nicht erreichbar“ genügt
            } finally {
                _loadingLibrary.value = false
            }
        }
    }

    fun pair(text: String?) {
        val link = PairLink.parse(text)
        if (link == null) { message(app.getString(R.string.pair_invalid)); return }
        if (_pairing.value) return
        _pairing.value = true
        app.scope.launch {
            try {
                app.link.pair(link, deviceName(app))
                message(app.getString(R.string.paired, link.pc.name))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                message(errorText(app, e))
            } finally {
                _pairing.value = false
            }
        }
    }

    fun unpair() {
        app.scope.launch {
            app.transfers.clear()
            app.playback.stop()
            app.link.unpair()
        }
    }

    fun mode(m: Mode) = app.prefs.updatePc { it.copy(mode = m) }

    /** Ausgewählte Dateien übernehmen; [onDone] meldet, ob mindestens eine angenommen wurde. */
    fun addFiles(uris: List<Uri>, start: Boolean, onDone: (Boolean) -> Unit = {}) {
        app.prefs.startImmediately = start
        val formats = snapshot.value?.formats ?: DEFAULT_FORMATS
        app.scope.launch {
            var ok = false
            for (uri in uris) {
                val name = Transfers.nameOf(app, uri)
                if (Transfers.extension(name) !in formats) {
                    message(app.getString(R.string.unsupported, name, formats.joinToString(", ") { it.uppercase() }))
                } else if (app.transfers.addFile(uri, name, start)) ok = true
                else message(app.getString(R.string.unreadable, name))
            }
            if (ok) startService()
            onDone(ok)
        }
    }

    fun addText(name: String, text: String, start: Boolean) {
        app.prefs.startImmediately = start
        app.transfers.addText(name.trim().ifEmpty { text.trim().split(Regex("\\s+")).take(6).joinToString(" ").take(60) }, text, start)
        startService()
    }

    var startImmediately: Boolean by app.prefs::startImmediately

    fun cancelTransfer(id: String) = app.transfers.cancel(id)
    fun retryTransfer(id: String) = app.transfers.retry(id)

    fun download(key: String, name: String, size: Long = 0) {
        app.transfers.addDownload(key, name, size)
        startService()
    }

    private fun startService() { if (app.visible > 0) LinkService.start(app) }

    fun play(key: String, name: String) = app.playback.play(key, name.removeSuffix(".mp3"))
    val playback get() = app.playback

    fun share(c: Context, key: String) {
        val uri = localUri(key) ?: return
        c.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("audio/mpeg").putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), null))
    }

    fun deleteLocal(key: String) {
        val uri = localUri(key) ?: return
        if (now.value?.key == key) app.playback.stop()
        runCatching { app.contentResolver.delete(uri, null, null) }
        app.prefs.setDownload(key, null)
    }

    private fun localUri(key: String) = app.prefs.downloads.value[key]?.uri?.toUri()

    /** Kopien, die in einer anderen App gelöscht wurden, nicht mehr als „auf dem Handy“ zeigen. */
    fun checkDownloads() {
        app.scope.launch(kotlinx.coroutines.Dispatchers.IO) {
            app.prefs.downloads.value.forEach { (key, copy) ->
                val there = runCatching { app.contentResolver.openFileDescriptor(copy.uri.toUri(), "r")?.use { true } ?: false }.getOrDefault(false)
                if (!there) app.prefs.setDownload(key, null)
            }
        }
    }

    val tailscaleInstalled: Boolean get() = app.packageManager.getLaunchIntentForPackage(TAILSCALE) != null

    fun openTailscale(c: Context) {
        val i = app.packageManager.getLaunchIntentForPackage(TAILSCALE) ?: Intent(Intent.ACTION_VIEW, "https://play.google.com/store/apps/details?id=$TAILSCALE".toUri())
        runCatching { c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    fun openLink(c: Context, url: String) { runCatching { c.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }

    companion object {
        private const val TAILSCALE = "com.tailscale.ipn"

        fun deviceName(c: Context): String =
            Settings.Global.getString(c.contentResolver, Settings.Global.DEVICE_NAME)?.takeIf { it.isNotBlank() } ?: "${Build.MANUFACTURER} ${Build.MODEL}"

        fun LinkState.isOnline() = this is LinkState.Online
    }
}
