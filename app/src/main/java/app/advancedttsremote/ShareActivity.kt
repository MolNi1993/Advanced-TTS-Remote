package app.advancedttsremote

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.IntentCompat
import app.advancedttsremote.net.Transfers
import app.advancedttsremote.ui.Controller
import app.advancedttsremote.ui.RemoteTheme
import app.advancedttsremote.ui.ShareSheet
import kotlinx.coroutines.launch

/** Kleines Fenster beim Teilen aus einer anderen App: Dateien oder Text an den PC senden. */
class ShareActivity : ComponentActivity() {
    override fun attachBaseContext(base: android.content.Context) = super.attachBaseContext(Language.wrap(base))

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val controller = Controller(app)
        if (app.prefs.pc.value == null) {
            Toast.makeText(this, R.string.not_paired_share, Toast.LENGTH_LONG).show()
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }
        val uris = uris(intent)
        val text = if (uris.isEmpty()) intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString().orEmpty() else ""
        if (uris.isEmpty() && text.isBlank()) { finish(); return }
        val names = uris.map { Transfers.nameOf(this, it) }
        val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT).orEmpty()
        val busy = mutableStateOf(false)
        // Meldungen (nicht unterstützt, nicht lesbar) hier als Toast, das Fenster schließt sich gleich
        app.scope.launch { controller.messages.collect { Toast.makeText(app, it, Toast.LENGTH_LONG).show() } }.let { job = it }
        setContent {
            val link by app.link.state.collectAsState()
            RemoteTheme {
                ShareSheet(names, text, subject, link, controller.startImmediately, busy.value, onClose = ::finish) { name, body, start ->
                    if (uris.isEmpty()) {
                        controller.addText(name, body, start)
                        sent()
                    } else {
                        busy.value = true
                        controller.addFiles(uris, start) { ok -> if (ok) sent() else finish() }
                    }
                }
            }
        }
    }

    private var job: kotlinx.coroutines.Job? = null

    private fun sent() {
        Toast.makeText(this, R.string.on_its_way, Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun uris(i: Intent): List<Uri> = when (i.action) {
        Intent.ACTION_SEND_MULTIPLE -> IntentCompat.getParcelableArrayListExtra(i, Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
        else -> listOfNotNull(IntentCompat.getParcelableExtra(i, Intent.EXTRA_STREAM, Uri::class.java))
    }.filter { it.scheme == "content" } // keine Dateipfade: sonst könnten andere Apps auf Daten dieser App zeigen

    override fun onStart() { super.onStart(); app.onVisible() }
    override fun onStop() { app.onHidden(); super.onStop() }
    override fun onDestroy() {
        val j = job
        app.scope.launch { kotlinx.coroutines.delay(500); j?.cancel() }
        super.onDestroy()
    }
}
