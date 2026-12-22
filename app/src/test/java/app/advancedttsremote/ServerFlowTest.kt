package app.advancedttsremote

import app.advancedttsremote.data.PairLink
import app.advancedttsremote.net.Api
import app.advancedttsremote.net.ApiException
import app.advancedttsremote.net.Endpoint
import app.advancedttsremote.net.WrongCertificateException
import app.advancedttsremote.net.pinnedClient
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File
import java.util.Base64

/** Der Netzwerkteil der App gegen den echten Server von Advanced TTS (tests/remote_demo.py, Sprach-Attrappe). */
class ServerFlowTest {
    @Test
    fun `koppeln, senden, umwandeln, herunterladen`() = runBlocking {
        PcServer().use { server ->
            val link = PairLink.parse("Code: ${server.newPairLink()} ")!!
            val ep = Endpoint("127.0.0.1", link.pc.port)
            val open = Api(link.pc, pinnedClient(link.pc.fingerprint))
            open.probe(ep)

            // falscher Fingerabdruck: Verbindung wird verweigert, bevor etwas gesendet wird
            val other = link.pc.copy(fingerprint = Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(32)))
            try { Api(other, pinnedClient(other.fingerprint)).probe(ep); fail("falsches Zertifikat angenommen") } catch (e: java.io.IOException) {
                assertTrue(generateSequence<Throwable>(e) { it.cause }.any { it is WrongCertificateException })
            }
            try { open.state(ep, -1, 0); fail() } catch (e: ApiException) { assertEquals(401, e.status) }
            try { open.pair(ep, "falsch", "x"); fail() } catch (e: ApiException) { assertEquals("pairing_failed", e.code) }

            val api = Api(link.pc.copy(token = open.pair(ep, link.code, "Testgerät ä")), pinnedClient(link.pc.fingerprint))
            var s = api.state(ep, -1, 0)
            assertTrue(s.ready && s.items.isEmpty() && s.options.voicesDe.isNotEmpty() && s.route in setOf("local", "lan"))
            api.settings(ep, mapOf("speed" to JsonPrimitive(1.25f), "bitrate" to JsonPrimitive(s.options.bitrates.last())))

            val f = File.createTempFile("adv", ".txt").apply { writeText("Ein Satz für das Hörbuch. ".repeat(40)) }
            var seen = 0f
            val added = api.upload(ep, f, "Größe & Maß 100%.txt", true, "u-1") { seen = it }
            assertEquals(1f, seen)
            assertEquals(added.id, api.upload(ep, f, "Größe & Maß 100%.txt", true, "u-1") {}.id)
            api.text(ep, "Notiz", "Kurzer Text.", true, "u-2")
            var sawProgress = false
            val end = System.currentTimeMillis() + 60_000
            do {
                s = api.state(ep, s.rev, 5)
                if (s.running && s.progress > 0f && s.progress < 1f) sawProgress = true
            } while ((s.running || s.items.any { !it.finished }) && System.currentTimeMillis() < end)
            assertEquals(listOf("done", "done"), s.items.map { it.status })
            assertTrue(sawProgress)
            assertEquals(1.25f, s.settings.speed)
            assertEquals(s.options.bitrates.last(), s.settings.bitrate)

            val lib = api.library(ep).files
            assertEquals(setOf("Größe & Maß 100%.mp3", "Notiz.mp3"), lib.map { it.name }.toSet())
            val file = lib.first { it.name.startsWith("Gr") }
            assertArrayEquals(File(server.out, file.name).readBytes(), api.openFile(ep, file.key).use { it.body.bytes() })
            try { api.action(ep, "start"); fail() } catch (e: ApiException) { assertEquals("all_done", e.code) }
            api.unpair(ep)
            try { api.state(ep, -1, 0); fail() } catch (e: ApiException) { assertEquals(401, e.status) }
        }
    }

    @Test
    fun `fremde QR-Codes werden abgelehnt`() {
        for (t in listOf(null, "", "https://example.org", "advtts://pair?d=AAAA", "advtts://pair?d=")) assertEquals(null, PairLink.parse(t))
    }
}
