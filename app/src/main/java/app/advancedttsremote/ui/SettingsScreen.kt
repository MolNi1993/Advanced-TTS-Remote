package app.advancedttsremote.ui

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.advancedttsremote.BuildConfig
import app.advancedttsremote.Language
import app.advancedttsremote.R
import app.advancedttsremote.app
import app.advancedttsremote.data.Choice
import app.advancedttsremote.data.Mode
import app.advancedttsremote.data.Pc
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(c: Controller, pc: Pc, online: Boolean) {
    val snap by c.snapshot.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val activity = LocalActivity.current
    var unpair by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp, 8.dp, 16.dp, 96.dp)) {
        val s = snap
        if (!online) Hint(stringResource(R.string.settings_offline))
        if (s != null) {
            val set = s.settings
            fun put(key: String, value: JsonElement) = c.set(mapOf(key to value))
            fun put(key: String, value: String) = put(key, JsonPrimitive(value))
            Section(R.string.voice_section, stringResource(R.string.voice_note)) {
                val locale = LocalConfiguration.current.locales[0]
                val languages = s.options.textLanguages.map { Choice(it, Language.display(it, locale)) }.sortedWith(compareBy({ it.id != locale.language }, { it.name }))
                Pick(R.string.language, listOf(Choice("auto", stringResource(R.string.lang_auto))) + languages, set.language, online) { put("language", it) }
                if (s.options.engines.size > 1) Pick(R.string.engine, s.options.engines, set.engine, online && !s.running) { put("engine", it) }
                // Automatische Erkennung: jede Sprache hat ihre eigene Stimme; feste Sprache: nur deren Stimme
                var chosen by rememberSaveable { mutableStateOf(languages.first().id) }
                val lang = if (set.language == "auto") chosen else set.language
                if (set.language == "auto") Pick(R.string.voice_for, languages, lang, true) { chosen = it }
                val voices = s.options.voices(lang)
                Pick(R.string.voice, voices, set.voice(lang), online) {
                    if (s.options.languages.isEmpty()) put("voice_$lang", it) else put("voices", JsonObject(mapOf(lang to JsonPrimitive(it))))
                }
                if (voices.isEmpty()) Text(stringResource(R.string.voice_missing), Modifier.padding(horizontal = 16.dp, vertical = 4.dp), style = MaterialTheme.typography.bodySmall)
                SpeedRow(set.speed, online) { put("speed", JsonPrimitive(it)) }
            }
            Section(R.string.output_section) {
                Pick(R.string.bitrate, s.options.bitrates.map { Choice("$it", stringResource(R.string.kbps, it)) }, "${set.bitrate}", online) { put("bitrate", JsonPrimitive(it.toInt())) }
                val modes = listOf("none" to R.string.split_none, "headings" to R.string.split_headings, "minutes" to R.string.split_minutes, "chars" to R.string.split_chars)
                    .filter { it.first != "chars" || set.splitMode == "chars" } // Zeichenzahl wird am PC eingestellt
                Pick(R.string.split, modes.map { Choice(it.first, stringResource(it.second)) }, set.splitMode, online) { put("split_mode", it) }
                if (set.splitMode == "minutes") Steps(set.splitMinutes, online) { put("split_minutes", JsonPrimitive(it)) }
                Pick(R.string.existing, listOf(Choice("number", stringResource(R.string.existing_number)), Choice("overwrite", stringResource(R.string.existing_overwrite)), Choice("skip", stringResource(R.string.existing_skip))),
                    set.onExisting, online) { put("on_existing", it) }
            }
        }
        Section(R.string.connection_section) {
            listOf(Triple(Mode.AUTO, R.string.mode_auto, R.string.mode_auto_text), Triple(Mode.LAN, R.string.mode_lan, R.string.mode_lan_text),
                Triple(Mode.TAILSCALE, R.string.mode_tailscale, R.string.mode_tailscale_text)).forEach { (m, title, text) ->
                Row(Modifier.fillMaxWidth().selectable(pc.mode == m) { c.mode(m) }.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(pc.mode == m, null, Modifier.padding(8.dp))
                    Column {
                        Text(stringResource(title))
                        Text(stringResource(text), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            HorizontalDivider(Modifier.padding(horizontal = 16.dp, vertical = 6.dp), color = MaterialTheme.colorScheme.outlineVariant)
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(stringResource(R.string.addresses), fontWeight = FontWeight.Medium)
                val none = stringResource(R.string.none)
                Text("${stringResource(R.string.route_lan)}: ${pc.lan.joinToString(", ").ifEmpty { none }}\n${stringResource(R.string.route_tailscale)}: ${pc.tailscale.joinToString(", ").ifEmpty { none }}",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (pc.tailscale.isEmpty() || !c.tailscaleInstalled) {
                Text(stringResource(R.string.tailscale_missing), Modifier.padding(horizontal = 16.dp, vertical = 4.dp), style = MaterialTheme.typography.bodySmall)
            }
            Row(Modifier.padding(horizontal = 4.dp)) {
                TextButton(c::retry) { Text(stringResource(R.string.retry)) }
                TextButton({ c.openTailscale(ctx) }) { Text(stringResource(if (c.tailscaleInstalled) R.string.open_tailscale else R.string.get_tailscale)) }
            }
            TextButton({ unpair = true }, Modifier.padding(horizontal = 4.dp)) { Text(stringResource(R.string.unpair), color = MaterialTheme.colorScheme.error) }
        }
        Section(R.string.app_section) {
            Pick(R.string.app_language, Language.ALL.map { Choice(it.first, it.second) }, Language.code(ctx), true) { Language.choose(ctx.app, it); activity?.recreate() }
            if (BuildConfig.SOURCE_URL.isNotEmpty()) TextButton({ c.openLink(ctx, BuildConfig.SOURCE_URL) }, Modifier.padding(horizontal = 4.dp)) { Text(stringResource(R.string.source_code)) }
        }
        Text(stringResource(R.string.about, stringResource(R.string.app_name), BuildConfig.VERSION_NAME, listOf(pc.name, s?.app.orEmpty()).filter { it.isNotEmpty() }.joinToString(", ")),
            Modifier.fillMaxWidth().padding(8.dp, 16.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (unpair) Confirm(stringResource(R.string.unpair_q, pc.name), R.string.unpair, R.string.cancel, { unpair = false }, c::unpair)
}

@Composable
private fun Section(title: Int, note: String? = null, content: @Composable () -> Unit) {
    Text(stringResource(title), Modifier.padding(start = 8.dp, top = 18.dp, bottom = 2.dp), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
    if (note != null) Text(note, Modifier.padding(start = 8.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(8.dp))
    RowCard { Column(Modifier.padding(vertical = 8.dp)) { content() } }
}

@Composable
private fun Pick(title: Int, options: List<Choice>, value: String, enabled: Boolean, onPick: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().clickable(enabled && options.isNotEmpty()) { open = true }.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(title))
            Text(options.firstOrNull { it.id == value }?.name ?: "–", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Box {
            Icon(Icons.Filled.ArrowDropDown, null)
            DropdownMenu(open, { open = false }) {
                options.forEach { o ->
                    DropdownMenuItem({ Text(o.name, fontWeight = if (o.id == value) FontWeight.SemiBold else null) }, { open = false; if (o.id != value) onPick(o.id) })
                }
            }
        }
    }
}

@Composable
private fun SpeedRow(value: Float, enabled: Boolean, onSet: (Float) -> Unit) {
    var drag by remember(value) { mutableStateOf(value) }
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row { Text(stringResource(R.string.speech_speed), Modifier.weight(1f)); Text(String.format(LocalConfiguration.current.locales[0], "%.2f×", drag)) }
        Slider(drag, { drag = (it * 20).roundToInt() / 20f }, enabled = enabled, valueRange = 0.7f..1.5f, onValueChangeFinished = { onSet(drag) })
    }
}

@Composable
private fun Steps(value: Int, enabled: Boolean, onSet: (Int) -> Unit) {
    var drag by remember(value) { mutableStateOf(value) }
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(stringResource(R.string.split_every, drag))
        Slider(drag.toFloat(), { drag = (it / 5).roundToInt().coerceAtLeast(1) * 5 }, enabled = enabled, valueRange = 5f..120f, onValueChangeFinished = { onSet(drag) })
    }
}
