package app.advancedttsremote.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Dauerhafte Angaben: gekoppelter PC, Hörpositionen, heruntergeladene Dateien. */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("remote", Context.MODE_PRIVATE)
    private val _pc = MutableStateFlow(sp.getString("pc", null)?.let { runCatching { json.decodeFromString<Pc>(it) }.getOrNull() })
    val pc: StateFlow<Pc?> = _pc

    private val _downloads = MutableStateFlow(
        sp.getString("downloads", null)?.let { runCatching { json.decodeFromString<Map<String, LocalCopy>>(it) }.getOrNull() } ?: emptyMap()
    )

    /** Schlüssel der MP3 auf dem PC → Kopie auf dem Handy. */
    val downloads: StateFlow<Map<String, LocalCopy>> = _downloads

    var startImmediately: Boolean
        get() = sp.getBoolean("start", true)
        set(v) = sp.edit { putBoolean("start", v) }

    @Synchronized
    fun setPc(pc: Pc?) {
        sp.edit { if (pc == null) remove("pc") else putString("pc", json.encodeToString(Pc.serializer(), pc)) }
        _pc.value = pc
    }

    @Synchronized
    fun updatePc(change: (Pc) -> Pc) {
        val old = _pc.value ?: return
        val new = change(old)
        if (new != old) setPc(new)
    }

    @Synchronized
    fun setDownload(key: String, copy: LocalCopy?) {
        val map = if (copy == null) _downloads.value - key else _downloads.value + (key to copy)
        sp.edit { putString("downloads", json.encodeToString(map)) }
        _downloads.value = map
    }

    fun position(key: String): Long = sp.getLong("pos_$key", 0)

    fun setPosition(key: String, ms: Long) = sp.edit { if (ms <= 0) remove("pos_$key") else putLong("pos_$key", ms) }
}
