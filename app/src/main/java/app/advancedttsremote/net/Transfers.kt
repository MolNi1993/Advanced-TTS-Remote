package app.advancedttsremote.net

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import android.provider.OpenableColumns
import app.advancedttsremote.BuildConfig
import app.advancedttsremote.data.Added
import app.advancedttsremote.data.LocalCopy
import app.advancedttsremote.data.Prefs
import app.advancedttsremote.data.json
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import java.io.File
import java.io.IOException
import java.util.UUID

@Serializable
enum class Kind { UPLOAD, TEXT, DOWNLOAD }

/** Ein Auftrag. Uploads und Texte überstehen einen Neustart der App (Kopie im Ordner „outbox“). */
@Serializable
data class Transfer(
    val id: String,
    val kind: Kind,
    val name: String,
    val size: Long = 0,
    val start: Boolean = true,
    /** Download: Schlüssel der MP3 auf dem PC */
    val key: String = "",
    val error: String = "",
    @kotlinx.serialization.Transient val progress: Float = 0f,
    @kotlinx.serialization.Transient val running: Boolean = false,
)

sealed interface Event {
    data class Sent(val name: String, val startError: String) : Event
    data class Downloaded(val name: String, val uri: String) : Event
    data class Failed(val name: String, val code: String) : Event
}

/** Arbeitet Übertragungen nacheinander ab. Ohne Verbindung wartet sie, bis der PC wieder erreichbar ist. */
class Transfers(private val context: Context, private val link: Link, private val prefs: Prefs, private val scope: CoroutineScope) {
    private val outbox = File(context.filesDir, "outbox").apply { mkdirs() }
    private val index = File(outbox, "index.json")
    private val _list = MutableStateFlow(load())
    val list: StateFlow<List<Transfer>> = _list
    private val _events = MutableSharedFlow<Event>(extraBufferCapacity = 16, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val events: SharedFlow<Event> = _events
    @Volatile private var current: Pair<String, Job>? = null

    val pending: Boolean get() = _list.value.any { it.error.isEmpty() }

    init {
        scope.launch {
            while (isActive) {
                val next = _list.map { l -> l.firstOrNull { it.error.isEmpty() } }.first { it != null }!!
                link.acquire()
                try {
                    val job = scope.launch { process(next) }
                    current = next.id to job
                    job.join()
                } finally {
                    current = null
                    link.release()
                }
            }
        }
    }

    // ---------------------------------------------------------------- Aufträge

    /** Kopiert die Datei zuerst: Der Zugriff auf geteilte Inhalte endet mit dem Schließen des Teilen-Fensters. */
    suspend fun addFile(uri: Uri, name: String, start: Boolean): Boolean = withContext(Dispatchers.IO) {
        val id = UUID.randomUUID().toString()
        val file = File(outbox, id)
        try {
            context.contentResolver.openInputStream(uri)?.use { input -> file.outputStream().use { input.copyTo(it) } } ?: throw IOException()
            if (file.length() == 0L) throw IOException("leer")
            add(Transfer(id, Kind.UPLOAD, name, file.length(), start))
            true
        } catch (e: Exception) {
            file.delete()
            if (e is CancellationException) throw e
            false
        }
    }

    fun addText(name: String, text: String, start: Boolean) {
        val id = UUID.randomUUID().toString()
        File(outbox, id).writeText(text)
        add(Transfer(id, Kind.TEXT, name, text.length.toLong(), start))
    }

    fun addDownload(key: String, name: String, size: Long) {
        if (_list.value.none { it.key == key && it.error.isEmpty() }) {
            _list.update { l -> l.filterNot { it.key == key } }
            add(Transfer(UUID.randomUUID().toString(), Kind.DOWNLOAD, name, size, key = key))
        }
    }

    private fun add(t: Transfer) { _list.update { it + t }; save() }

    fun cancel(id: String) {
        _list.update { l -> l.filterNot { it.id == id } }
        current?.let { if (it.first == id) it.second.cancel() }
        File(outbox, id).delete()
        save()
    }

    fun retry(id: String) { change(id) { it.copy(error = "") }; link.retry() }

    fun clear() = _list.value.forEach { cancel(it.id) }

    private fun change(id: String, f: (Transfer) -> Transfer) = _list.update { l -> l.map { if (it.id == id) f(it) else it } }

    // ---------------------------------------------------------------- Ablauf

    private suspend fun process(t: Transfer) {
        try {
            // erst senden, wenn die Verbindung steht
            link.state.first { it is LinkState.Online }
            change(t.id) { it.copy(running = true, progress = 0f) }
            when (t.kind) {
                Kind.UPLOAD -> {
                    val file = File(outbox, t.id)
                    if (!file.exists()) throw ApiException("file_missing", 0)
                    done(t, link.call { api, ep -> api.upload(ep, file, t.name, t.start, t.id) { p -> progress(t.id, p) } })
                }
                Kind.TEXT -> {
                    val file = File(outbox, t.id)
                    if (!file.exists()) throw ApiException("file_missing", 0)
                    done(t, link.call { api, ep -> api.text(ep, t.name, file.readText(), t.start, t.id) })
                }
                Kind.DOWNLOAD -> {
                    val uri = download(t)
                    prefs.setDownload(t.key, LocalCopy(uri.toString(), t.name, sizeOf(uri), System.currentTimeMillis() / 1000))
                    remove(t)
                    _events.emit(Event.Downloaded(t.name, uri.toString()))
                }
            }
        } catch (e: ApiException) {
            if (e.status == 503 || e.status == 401) waitForChange(t) else fail(t, e.code)
        } catch (e: StorageException) {
            fail(t, "storage")
        } catch (e: IOException) {
            waitForChange(t)
        } catch (e: IllegalArgumentException) {
            fail(t, "internal")
        }
    }

    private suspend fun done(t: Transfer, res: Added) {
        remove(t)
        _events.emit(Event.Sent(t.name, res.startError))
    }

    private suspend fun fail(t: Transfer, code: String) {
        change(t.id) { it.copy(error = code, running = false) }
        save()
        _events.emit(Event.Failed(t.name, code))
    }

    /** Verbindung abgerissen: kurz warten, danach beginnt der Auftrag von vorn (der PC erkennt Wiederholungen). */
    private suspend fun waitForChange(t: Transfer) {
        change(t.id) { it.copy(running = false, progress = 0f) }
        withTimeoutOrNull(3000) { link.state.first { it !is LinkState.Online } }
    }

    private var lastProgress = 0L
    private fun progress(id: String, p: Float) {
        val now = System.nanoTime()
        if (p < 1f && now - lastProgress < 100_000_000) return
        lastProgress = now
        change(id) { it.copy(progress = p) }
    }

    private fun remove(t: Transfer) {
        _list.update { l -> l.filterNot { it.id == t.id } }
        File(outbox, t.id).delete()
        save()
    }

    private class StorageException(cause: Throwable?) : Exception(cause)

    /** Speichert nach Musik/<Name des PC-Programms>; dort finden sie auch andere Player. */
    private suspend fun download(t: Transfer): Uri = withContext(Dispatchers.IO) {
        val cr = context.contentResolver
        link.call { api, ep ->
            api.openFile(ep, t.key).use { r ->
                val total = r.body.contentLength().coerceAtLeast(1)
                val uri = try {
                    cr.insert(MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), ContentValues().apply {
                        put(MediaStore.Audio.Media.DISPLAY_NAME, t.name)
                        put(MediaStore.Audio.Media.MIME_TYPE, "audio/mpeg")
                        put(MediaStore.Audio.Media.RELATIVE_PATH, "Music/${BuildConfig.PC_APP}")
                        put(MediaStore.Audio.Media.IS_PENDING, 1)
                    })
                } catch (e: Exception) { throw StorageException(e) } ?: throw StorageException(null)
                var ok = false
                try {
                    (cr.openOutputStream(uri) ?: throw StorageException(null)).use { out ->
                        val input = r.body.byteStream()
                        val buf = ByteArray(128 * 1024)
                        var got = 0L
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            if (!isActive) throw CancellationException()
                            try { out.write(buf, 0, n) } catch (e: IOException) { throw StorageException(e) }
                            got += n
                            progress(t.id, got.toFloat() / total)
                        }
                    }
                    cr.update(uri, ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) }, null, null)
                    ok = true
                } finally {
                    if (!ok) runCatching { cr.delete(uri, null, null) }
                }
                uri
            }
        }
    }

    private fun sizeOf(uri: Uri): Long = runCatching { context.contentResolver.openFileDescriptor(uri, "r")?.use { it.statSize } }.getOrNull() ?: 0

    // ---------------------------------------------------------------- Merkliste

    private fun load(): List<Transfer> {
        val saved = runCatching { json.decodeFromString<List<Transfer>>(index.readText()) }.getOrDefault(emptyList())
            .filter { File(outbox, it.id).exists() }
        val known = saved.map { it.id }.toSet()
        outbox.listFiles()?.filter { it != index && it.name !in known }?.forEach { it.delete() }
        return saved
    }

    @Synchronized
    private fun save() {
        val keep = _list.value.filter { it.kind != Kind.DOWNLOAD }
        runCatching { index.writeText(json.encodeToString(keep)) }
    }

    companion object {
        /** Anzeigename einer geteilten oder ausgewählten Datei, mit Endung. */
        fun nameOf(context: Context, uri: Uri): String {
            val shown = runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
            }.getOrNull()
            val name = (shown ?: uri.lastPathSegment?.substringAfterLast('/') ?: "Dokument").trim()
            if ('.' in name.drop(1)) return name
            val ext = when (context.contentResolver.getType(uri)?.lowercase()) {
                "text/plain" -> "txt"
                "application/pdf" -> "pdf"
                "application/msword" -> "doc"
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document" -> "docx"
                "application/sdocx", "application/sdoc" -> "sdocx"
                else -> null
            }
            return if (ext == null) name else "$name.$ext"
        }

        fun extension(name: String): String = name.substringAfterLast('.', "").lowercase()
    }
}
