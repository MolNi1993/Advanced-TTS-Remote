package app.advancedttsremote.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.Base64

val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; explicitNulls = false; coerceInputValues = true }

/** Zustand des PCs, wie ihn GET /api/v1/state liefert (docs/REMOTE-ACCESS.md im Projekt Advanced TTS). */
@Serializable
data class Snapshot(
    val rev: Long = 0,
    val app: String = "",
    val version: String = "",
    val server: String = "",
    @SerialName("server_id") val serverId: String = "",
    val port: Int = 0,
    val lan: List<String> = emptyList(),
    val tailscale: List<String> = emptyList(),
    val route: String = "",
    val running: Boolean = false,
    val paused: Boolean = false,
    val ready: Boolean = true,
    val current: Int? = null,
    val progress: Float = 0f,
    @SerialName("batch_done") val batchDone: Int = 0,
    @SerialName("batch_total") val batchTotal: Int = 0,
    val elapsed: Int = 0,
    val eta: Int? = null,
    val device: String = "",
    val gpu: String = "",
    val items: List<Item> = emptyList(),
    val settings: PcSettings = PcSettings(),
    val options: Options = Options(),
    val formats: List<String> = DEFAULT_FORMATS,
) {
    val currentItem: Item? get() = items.firstOrNull { it.id == current }
    val waiting: Int get() = items.count { it.status == "waiting" }
}

val DEFAULT_FORMATS = listOf("txt", "pdf", "doc", "docx", "sdocx")

@Serializable
data class Item(
    val id: Int = 0,
    val name: String = "",
    val format: String = "",
    val status: String = "waiting",
    val lang: String = "",
    val done: Int = 0,
    val total: Int = 0,
    val fraction: Float = 0f,
    val seconds: Int = 0,
    @SerialName("seconds_exact") val secondsExact: Boolean = false,
    val error: String = "",
    val warnings: List<String> = emptyList(),
    val outputs: List<Output> = emptyList(),
    val remote: Boolean = false,
    val queued: Boolean = false,
) {
    val finished: Boolean get() = status in FINAL
    val active: Boolean get() = !finished && status != "waiting"

    private companion object { val FINAL = setOf("done", "error", "cancelled", "skipped") }
}

@Serializable
data class Output(val key: String, val name: String)

@Serializable
data class PcSettings(
    val language: String = "auto",
    val engine: String = "",
    val voices: Map<String, String> = emptyMap(),
    @SerialName("voice_de") val voiceDe: String = "",
    @SerialName("voice_en") val voiceEn: String = "",
    val speed: Float = 1f,
    val bitrate: Int = 192,
    @SerialName("split_mode") val splitMode: String = "none",
    @SerialName("split_minutes") val splitMinutes: Int = 30,
    @SerialName("on_existing") val onExisting: String = "number",
) {
    fun voice(language: String): String = voices[language] ?: if (language == "de") voiceDe else if (language == "en") voiceEn else ""
}

@Serializable
data class Options(
    val engines: List<Choice> = emptyList(),
    /** Vorlesesprachen und ihre Stimmen; fehlen bei der Windows-App bis Version 3, die nur Deutsch und Englisch kennt. */
    val languages: List<String> = emptyList(),
    val voices: Map<String, List<Choice>> = emptyMap(),
    @SerialName("voices_de") val voicesDe: List<Choice> = emptyList(),
    @SerialName("voices_en") val voicesEn: List<Choice> = emptyList(),
    val bitrates: List<Int> = emptyList(),
) {
    val textLanguages: List<String> get() = languages.ifEmpty { listOf("de", "en") }

    fun voices(language: String): List<Choice> = voices[language] ?: if (language == "de") voicesDe else if (language == "en") voicesEn else emptyList()
}

@Serializable
data class Choice(val id: String, val name: String, val native: Boolean = true)

@Serializable
data class LibraryFile(val key: String, val name: String, val size: Long = 0, val modified: Long = 0)

/** Kopie einer MP3 auf dem Handy; bleibt auch ohne Verbindung zum PC in der Liste. */
@Serializable
data class LocalCopy(val uri: String, val name: String, val size: Long = 0, val modified: Long = 0)

@Serializable
data class Library(val files: List<LibraryFile> = emptyList())

@Serializable
data class Added(val id: Int = 0, @SerialName("start_error") val startError: String = "")

/** Welche Wege die App zum PC nehmen darf. */
enum class Mode { AUTO, LAN, TAILSCALE }

/** Der gekoppelte PC. */
@Serializable
data class Pc(
    val serverId: String,
    val name: String,
    val port: Int,
    val lan: List<String>,
    val tailscale: List<String>,
    val fingerprint: String,
    val token: String = "",
    val mode: Mode = Mode.AUTO,
)

/** Inhalt des QR-Codes: advtts://pair?d=<base64url(JSON)> */
data class PairLink(val pc: Pc, val code: String) {
    @Serializable
    private data class Raw(
        val v: Int, val n: String = "PC", val i: String, val p: Int,
        val l: List<String> = emptyList(), val t: List<String> = emptyList(), val f: String, val c: String,
    )

    companion object {
        private val PATTERN = Regex("""advtts://pair\?d=([A-Za-z0-9_-]+)""")

        fun parse(text: String?): PairLink? {
            val data = PATTERN.find(text ?: return null)?.groupValues?.get(1) ?: return null
            return runCatching {
                val r = json.decodeFromString<Raw>(String(Base64.getUrlDecoder().decode(data), Charsets.UTF_8))
                require(r.v == 1 && r.p in 1..65535 && Base64.getUrlDecoder().decode(r.f).size == 32)
                PairLink(Pc(r.i, r.n, r.p, r.l, r.t, r.f), r.c)
            }.getOrNull()
        }
    }
}
