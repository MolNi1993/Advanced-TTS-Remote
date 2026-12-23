package app.advancedttsremote

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import app.advancedttsremote.net.LinkState
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File

/** Bedient die echte App von außen gegen den echten Server: koppeln, Text und Datei senden, steuern, Bibliothek, Netzausfall. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class UiFlowTest {
    @get:Rule val ui = createEmptyComposeRule()
    private lateinit var server: PcServer
    private val app: App get() = ApplicationProvider.getApplicationContext()
    private val shots = File(System.getenv("SHOTS") ?: "build/shots").apply { mkdirs() }

    /** Sprache der App im Test (Umgebungsvariable SHOT_LANG); die Beispieldokumente sind in derselben Sprache. */
    private val lang = System.getenv("SHOT_LANG") ?: "en"
    private class Demo(val chapter: String, val second: String, val sentence: String)
    private val demo = mapOf(
        "en" to Demo("Chapter 1 - Introduction", "Lecture Notes", "This is a short text for the audiobook. "),
        "de" to Demo("Kapitel 1 - Einleitung", "Vortrag Notizen", "Dies ist ein kurzer Text für das Hörbuch. "),
        "fr" to Demo("Chapitre 1 - Introduction", "Notes de cours", "Ceci est un court texte pour le livre audio. "),
        "ru" to Demo("Глава 1 - Введение", "Конспект лекций", "Это короткий текст для аудиокниги. "),
        "zh" to Demo("第一章 引言", "讲座笔记", "这是一段用于有声书的短文。"),
        "hi" to Demo("अध्याय 1 - परिचय", "व्याख्यान नोट्स", "यह ऑडियोबुक के लिए एक छोटा पाठ है। "),
        "ar" to Demo("الفصل الأول - مقدمة", "ملاحظات المحاضرة", "هذا نص قصير للكتاب الصوتي. "),
    ).let { it[lang] ?: it.getValue("en") }
    private val chapter = demo.chapter
    private val second = demo.second
    private val texts by lazy { Language.wrap(app) }
    private fun s(id: Int, vararg args: Any): String = texts.getString(id, *args)

    @Before fun language() { Language.choose(app, lang) }
    @Before fun start() { server = PcServer(0.25); ui.mainClock.autoAdvance = false } // Ladeanzeigen laufen endlos
    @After fun stop() { server.close() }

    private fun waitFor(what: String, ms: Long = 30_000, ok: () -> Boolean) {
        val end = System.currentTimeMillis() + ms
        while (!ok()) {
            if (System.currentTimeMillis() > end) { shot("fehler"); throw AssertionError("Nicht eingetreten: $what; Zustand ${app.link.state.value}, ${app.link.snapshot.value?.items}, ${app.transfers.list.value}") }
            ShadowLooper.idleMainLooper(50, java.util.concurrent.TimeUnit.MILLISECONDS)
            ui.mainClock.advanceTimeBy(50)
            Thread.sleep(20)
        }
    }

    private fun waitText(t: String) = waitFor("Text „$t“") { ui.onAllNodesWithText(t, substring = true).fetchSemanticsNodes().isNotEmpty() }
    /** Wartet auf das Element und tippt es an; [last]: das oberste bei mehreren gleichen Texten. */
    private fun tap(text: String, last: Boolean = false, scroll: Boolean = false) {
        waitFor("Knopf „$text“") { ui.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
        val n = ui.onAllNodesWithText(text).let { if (last) it.onLast() else it.onFirst() }
        if (scroll) { ui.mainClock.autoAdvance = true; n.performScrollTo(); ui.mainClock.autoAdvance = false; repeat(6) { ui.mainClock.advanceTimeBy(50); ShadowLooper.idleMainLooper(50, java.util.concurrent.TimeUnit.MILLISECONDS) } }
        n.performClick()
        repeat(8) { ui.mainClock.advanceTimeBy(50); ShadowLooper.idleMainLooper(50, java.util.concurrent.TimeUnit.MILLISECONDS) }
    }

    /** Hinweis unten ausblenden, er verdeckt sonst Knöpfe. */
    private fun hideMessage() = repeat(120) { ui.mainClock.advanceTimeBy(100) }

    private fun shot(name: String) {
        repeat(12) { ui.mainClock.advanceTimeBy(60); ShadowLooper.idleMainLooper(60, java.util.concurrent.TimeUnit.MILLISECONDS) }
        captureScreenRoboImage(File(shots, "$name.png").path)
    }

    @Test
    fun `Sprachauswahl beim ersten Start`() {
        app.getSharedPreferences("remote", Context.MODE_PRIVATE).edit().clear().commit()
        app.applyLanguage()
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            waitText("Choose your language")
            Language.ALL.forEach { (_, name) -> assertTrue(name, ui.onAllNodesWithText(name).fetchSemanticsNodes().isNotEmpty()) }
            shot("00-sprache")
            tap("العربية", scroll = true)
            assertEquals("ar", Language.code(app))
            scenario.recreate()
            waitText(Language.wrap(app).getString(R.string.pair_title))
            scenario.onActivity { assertEquals(android.view.View.LAYOUT_DIRECTION_RTL, it.resources.configuration.layoutDirection) }
            assertTrue("Meldungen in der gewählten Sprache", app.getString(R.string.e_empty).contains("القائمة"))
            shot("00b-arabisch")
        }
    }

    @Test
    fun `Texteingabe`() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            pair(scenario)
            waitText(s(R.string.empty_title))
            tap(s(R.string.add_text))
            waitText(s(R.string.text_title))
            shot("03-text")
        }
    }

    private fun pair(scenario: ActivityScenario<MainActivity>) {
        // Kopplungslink wie aus der Kamera-App. (Textfelder in Dialogen kommen unter Robolectric nicht zur Ruhe.)
        val link = Uri.parse(server.newPairLink())
        scenario.onActivity { a ->
            org.robolectric.util.ReflectionHelpers.callInstanceMethod<Unit>(a, "onNewIntent",
                org.robolectric.util.ReflectionHelpers.ClassParameter.from(Intent::class.java, Intent(Intent.ACTION_VIEW, link)))
        }
        waitFor("verbunden") { app.link.state.value is LinkState.Online }
    }

    @Test
    fun `ganzer Ablauf`() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            waitText(s(R.string.pair_title))
            shot("01-koppeln")
            tap(s(R.string.paste), scroll = true)
            shot("01b-code")
            tap(s(R.string.cancel))
            pair(scenario)
            waitText(s(R.string.empty_title))
            waitFor("verbunden") { app.link.state.value is LinkState.Online }
            shot("02-leer")

            // Text senden und sofort umwandeln
            val textIntent = Intent(app, ShareActivity::class.java).setAction(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_SUBJECT, chapter).putExtra(Intent.EXTRA_TEXT, demo.sentence.repeat(60))
            ActivityScenario.launch<ShareActivity>(textIntent).use {
                waitText(s(R.string.send_title))
                shot("03b-text-teilen")
                tap(s(R.string.send), last = true)
                waitFor("Text auf dem PC") { app.link.snapshot.value?.items?.isNotEmpty() == true }
            }
            scenario.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED)
            waitFor("Umwandlung läuft") { app.link.snapshot.value?.let { it.running && it.progress > 0.1f } == true }
            assertTrue("Dienst gestartet", shadowOf(app as android.app.Application).peekNextStartedService()?.component?.className?.endsWith("LinkService") == true)

            // Datei über „Teilen“ während der Umwandlung
            val uri = Uri.parse("content://test/dokument")
            val f = File(app.cacheDir, "x").apply { writeText("$second. OK.") }
            org.robolectric.Robolectric.buildContentProvider(FakeFiles::class.java).create("test")
            FakeFiles.file = f
            FakeFiles.name = "$second.txt"
            val send = Intent(app, ShareActivity::class.java).setAction(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_STREAM, uri)
            ActivityScenario.launch<ShareActivity>(send).use {
                waitText(s(R.string.send_title))
                shot("04-teilen")
                tap(s(R.string.send))
                waitFor("Datei auf dem PC") { app.link.snapshot.value?.items?.any { it.name == "$second.txt" && it.queued } == true }
            }
            scenario.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED)
            waitText(s(R.string.queued))
            hideMessage()
            shot("05-laeuft")
            tap(s(R.string.pause))
            waitText(s(R.string.resume))
            waitFor("pausiert") { app.link.snapshot.value?.paused == true }
            shot("06-pause")
            tap(s(R.string.resume))
            waitFor("beides fertig", 60_000) { app.link.snapshot.value?.let { s -> !s.running && s.items.size == 2 && s.items.all { it.status == "done" } } == true }
            waitText(s(R.string.start_all_again))
            shot("07-fertig")

            tap(s(R.string.tab_library))
            waitText(chapter)
            waitFor("Bibliothek geladen") { ui.onAllNodesWithText(second).fetchSemanticsNodes().isNotEmpty() }
            shot("08-bibliothek")

            tap(s(R.string.tab_settings))
            waitText(s(R.string.voice_for))
            shot("09-einstellungen")
            tap(s(R.string.language))
            val hindi = Language.display("hi", java.util.Locale.forLanguageTag(lang))
            tap(hindi, last = true)
            waitFor("Sprache am PC geändert") { app.link.snapshot.value?.settings?.language == "hi" }
            tap("Nina")
            tap("Omar", last = true)
            waitFor("Stimme am PC geändert") { app.link.snapshot.value?.settings?.voice("hi") == "libra/omar" }
            hideMessage()
            tap(s(R.string.mode_tailscale), scroll = true)
            waitText(s(R.string.off_no_tailscale))
            shot("10-tailscale-fehlt")
            tap(s(R.string.mode_auto), last = true, scroll = true)
            waitFor("wieder verbunden") { app.link.state.value is LinkState.Online }

            // PC aus und wieder an: Übertragung wartet und wird nachgeholt
            assertEquals("ok", server.command("stop"))
            waitText(s(R.string.off_unreachable))
            app.transfers.addText("Offline geschrieben", "Das kommt später an.", false)
            tap(s(R.string.tab_queue))
            waitText(s(R.string.transfer_waiting))
            shot("11-offline")
            assertEquals("ok", server.command("start"))
            waitFor("nachgeholt", 40_000) { app.link.snapshot.value?.items?.any { it.name.startsWith("Offline geschrieben") } == true && app.transfers.list.value.isEmpty() }

            // Herunterladen
            val o = app.link.snapshot.value!!.items.first { it.outputs.isNotEmpty() }.outputs.first()
            tap(s(R.string.tab_settings))
            hideMessage()
            tap(s(R.string.unpair), scroll = true)
            shot("12-entkoppeln")
            tap(s(R.string.unpair), last = true)
            waitText(s(R.string.pair_title))
            assertTrue(o.key.length == 32)
        }
    }
}

class FakeFiles : android.content.ContentProvider() {
    override fun onCreate() = true
    override fun query(uri: Uri, p: Array<out String>?, s: String?, a: Array<out String>?, o: String?) =
        android.database.MatrixCursor(arrayOf(OpenableColumns.DISPLAY_NAME)).apply { addRow(arrayOf(name)) }
    override fun getType(uri: Uri) = "text/plain"
    override fun insert(uri: Uri, v: android.content.ContentValues?): Uri? = null
    override fun delete(uri: Uri, s: String?, a: Array<out String>?) = 0
    override fun update(uri: Uri, v: android.content.ContentValues?, s: String?, a: Array<out String>?) = 0
    override fun openFile(uri: Uri, mode: String) = android.os.ParcelFileDescriptor.open(file, android.os.ParcelFileDescriptor.MODE_READ_ONLY)!!
    companion object { lateinit var file: File; var name = "" }
}
