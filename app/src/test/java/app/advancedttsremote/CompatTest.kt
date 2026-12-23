package app.advancedttsremote

import app.advancedttsremote.data.Options
import app.advancedttsremote.data.PcSettings
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Antworten der Windows-App in Version 3 (nur Deutsch und Englisch) und ab Version 4 (Stimmen je Sprache). */
class CompatTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `Windows-App Version 3`() {
        val o = json.decodeFromString<Options>("""{"engines":[],"voices_de":[{"id":"a","name":"Lena"}],"voices_en":[{"id":"b","name":"Emma"}],"bitrates":[192]}""")
        val s = json.decodeFromString<PcSettings>("""{"language":"auto","voice_de":"a","voice_en":"b"}""")
        assertEquals(listOf("de", "en"), o.textLanguages)
        assertEquals("Lena", o.voices("de").single().name)
        assertEquals("b", s.voice("en"))
    }

    @Test
    fun `Windows-App ab Version 4`() {
        val o = json.decodeFromString<Options>("""{"languages":["de","hi","ur"],"voices":{"de":[{"id":"a","name":"Lena"}],"hi":[{"id":"libra/nina","name":"Nina"}],"ur":[]}}""")
        val s = json.decodeFromString<PcSettings>("""{"language":"hi","voices":{"hi":"libra/nina","ur":""}}""")
        assertEquals(3, o.textLanguages.size)
        assertEquals("libra/nina", s.voice("hi"))
        assertTrue(o.voices("ur").isEmpty())
    }
}
