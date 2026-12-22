package app.advancedttsremote.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.advancedttsremote.R
import app.advancedttsremote.net.LinkState
import java.text.NumberFormat

@Composable
private fun StartSwitch(start: Boolean, onChange: (Boolean) -> Unit) = Row(Modifier.fillMaxWidth().clickable { onChange(!start) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
    Column(Modifier.weight(1f)) {
        Text(stringResource(R.string.start_now), fontWeight = FontWeight.Medium)
        Text(stringResource(R.string.start_now_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Spacer(Modifier.width(12.dp))
    Switch(start, onChange)
}

@Composable
private fun SendButton(enabled: Boolean, busy: Boolean, onClick: () -> Unit) = Button(onClick, Modifier.fillMaxWidth().height(54.dp), enabled = enabled && !busy) {
    if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) else Icon(Icons.AutoMirrored.Outlined.Send, null)
    Spacer(Modifier.width(10.dp))
    Text(stringResource(if (busy) R.string.preparing_files else R.string.send))
}

@Composable
fun FileList(names: List<String>) = Column {
    names.forEach {
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Description, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            OneLine(it)
        }
    }
}

/** Nach der Dateiauswahl in der App */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SendDialog(names: List<String>, startDefault: Boolean, onClose: () -> Unit, onSend: (Boolean) -> Unit) {
    var start by rememberSaveable { mutableStateOf(startDefault) }
    ModalBottomSheet(onClose, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 24.dp)) {
            Text(stringResource(R.string.send_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(12.dp))
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) { FileList(names) }
            StartSwitch(start) { start = it }
            Spacer(Modifier.height(8.dp))
            SendButton(true, false) { onSend(start) }
        }
    }
}

@Composable
private fun ColumnScopeText(name: String, onName: (String) -> Unit, text: String, onText: (String) -> Unit) {
    OutlinedTextField(text, onText, Modifier.fillMaxWidth().heightIn(min = 150.dp, max = 300.dp).testTag("text"), label = { Text(stringResource(R.string.text_label)) },
        supportingText = { Text(stringResource(R.string.text_count, NumberFormat.getInstance().format(text.length))) })
    OutlinedTextField(name, onName, Modifier.fillMaxWidth().testTag("name"), label = { Text(stringResource(R.string.text_name)) }, singleLine = true,
        supportingText = { Text(stringResource(R.string.text_name_hint)) })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TextSheet(textDefault: String, nameDefault: String, startDefault: Boolean, onClose: () -> Unit, onSend: (String, String, Boolean) -> Unit) {
    var start by rememberSaveable { mutableStateOf(startDefault) }
    var text by rememberSaveable { mutableStateOf(textDefault) }
    var name by rememberSaveable { mutableStateOf(nameDefault) }
    ModalBottomSheet(onClose, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        // Knopf bleibt auch bei offener Tastatur sichtbar, der Rest ist verschiebbar
        Column(Modifier.imePadding().padding(horizontal = 24.dp).padding(bottom = 16.dp)) {
            Text(stringResource(R.string.text_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(12.dp))
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                ColumnScopeText(name, { name = it }, text) { text = it }
                    StartSwitch(start) { start = it }
            }
            Spacer(Modifier.height(8.dp))
            SendButton(text.isNotBlank(), false) { onSend(name, text, start) }
        }
    }
}

/** Fenster beim Teilen aus einer anderen App */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareSheet(names: List<String>, textDefault: String, nameDefault: String, link: LinkState, startDefault: Boolean, busy: Boolean, onClose: () -> Unit, onSend: (String, String, Boolean) -> Unit) {
    var start by rememberSaveable { mutableStateOf(startDefault) }
    var text by rememberSaveable { mutableStateOf(textDefault) }
    var name by rememberSaveable { mutableStateOf(nameDefault) }
    ModalBottomSheet(onClose, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        // Knopf bleibt auch bei offener Tastatur sichtbar, der Rest ist verschiebbar
        Column(Modifier.imePadding().padding(horizontal = 24.dp).padding(bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.send_title), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                LinkChip(link) {}
            }
            Spacer(Modifier.height(12.dp))
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                if (names.isNotEmpty()) FileList(names) else ColumnScopeText(name, { name = it }, text) { text = it }
                if (link is LinkState.Offline) Text(stringResource(R.string.transfer_waiting) + ". " + stringResource(R.string.notify_waiting_text),
                    Modifier.padding(vertical = 6.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                StartSwitch(start) { start = it }
            }
            Spacer(Modifier.height(8.dp))
            SendButton(names.isNotEmpty() || text.isNotBlank(), busy) { onSend(name, text, start) }
        }
    }
}
