package app.advancedttsremote.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.advancedttsremote.R
import app.advancedttsremote.data.Item
import app.advancedttsremote.data.Snapshot
import app.advancedttsremote.net.Transfers
import app.advancedttsremote.net.Kind
import app.advancedttsremote.net.Transfer

@Composable
fun QueueScreen(c: Controller, online: Boolean) {
    val snap by c.snapshot.collectAsStateWithLifecycle()
    val transfers by c.transfers.collectAsStateWithLifecycle()
    val downloads by c.downloads.collectAsStateWithLifecycle()
    var text by rememberSaveable { mutableStateOf(false) }
    var picked by remember { mutableStateOf<List<android.net.Uri>>(emptyList()) }
    val askNotify = rememberNotificationRequest()
    // alle Typen anbieten: Samsung Notes (.sdocx) hat keinen einheitlichen Dateityp; geprüft wird die Endung
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { picked = it }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item(key = "add") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton({ picker.launch(arrayOf("*/*")) }, Modifier.weight(1f).height(54.dp)) {
                    Icon(Icons.Outlined.UploadFile, null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.add_files))
                }
                FilledTonalButton({ text = true }, Modifier.weight(1f).height(54.dp)) {
                    Icon(Icons.Outlined.EditNote, null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.add_text))
                }
            }
        }
        val s = snap
        if (s != null && !s.ready) item(key = "ready") { Hint(stringResource(R.string.not_ready)) }
        items(transfers, key = { "t" + it.id }) { TransferRow(it, online, { c.cancelTransfer(it.id) }, { c.retryTransfer(it.id) }) }
        if (s != null) {
            item(key = "control") { ControlCard(s, online, c::action, askNotify) }
            items(s.items, key = { "i" + it.id }) { it ->
                val out = it.outputs.firstOrNull()
                ItemRow(
                    it, it.id == s.current, online,
                    onPlay = out?.takeIf { o -> online || o.key in downloads }?.let { o -> { c.play(o.key, o.name) } },
                    onDownload = if (it.outputs.isNotEmpty() && it.outputs.any { o -> o.key !in downloads }) {
                        { it.outputs.filter { o -> o.key !in downloads }.forEach { o -> c.download(o.key, o.name) } }
                    } else null,
                    onAction = { a -> c.item(it.id, a) },
                )
            }
            if (s.items.any { it.finished }) item(key = "clear") {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TextButton({ c.action("clear_finished") }, enabled = online) { Text(stringResource(R.string.clear_finished)) }
                }
            }
        }
        if (s != null && s.items.isEmpty() && transfers.isEmpty()) item(key = "empty") { Empty(stringResource(R.string.empty_title), stringResource(R.string.empty_text)) }
        if (s == null && online) item(key = "load") { Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
    }
    if (picked.isNotEmpty()) {
        val ctx = LocalContext.current
        val names = remember(picked) { picked.map { Transfers.nameOf(ctx, it) } }
        SendDialog(names, c.startImmediately, { picked = emptyList() }) { start -> askNotify(); c.addFiles(picked, start); picked = emptyList() }
    }
    if (text) TextSheet("", "", c.startImmediately, { text = false }) { name, body, start -> askNotify(); c.addText(name, body, start); text = false }
}

@Composable
fun Hint(text: String) = Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)) {
    Text(text, Modifier.fillMaxWidth().padding(16.dp), style = MaterialTheme.typography.bodyMedium)
}

@Composable
fun Empty(title: String?, text: String) = Column(Modifier.fillMaxWidth().padding(24.dp, 56.dp), horizontalAlignment = Alignment.CenterHorizontally) {
    if (title != null) { Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold); Spacer(Modifier.height(8.dp)) }
    Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
}

/** Läuft etwas: Fortschritt und Bedienung. Sonst: Startknopf, sobald etwas wartet. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ControlCard(s: Snapshot, online: Boolean, onAction: (String) -> Unit, onStart: () -> Unit) {
    var confirmCancel by remember { mutableStateOf(false) }
    var confirmAgain by remember { mutableStateOf(false) }
    if (!s.running) {
        val open = s.items.count { it.status !in setOf("done", "skipped") }
        if (open > 0) Button({ onStart(); onAction("start") }, Modifier.fillMaxWidth().height(56.dp), enabled = online && s.ready) {
            Icon(Icons.Outlined.PlayArrow, null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.start_n, open))
        } else if (s.items.isNotEmpty()) OutlinedButton({ confirmAgain = true }, Modifier.fillMaxWidth(), enabled = online && s.ready) { Text(stringResource(R.string.start_all_again)) }
    } else Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.file_of, (s.batchDone + 1).coerceAtMost(s.batchTotal), s.batchTotal), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("${(s.progress * 100).toInt()} %", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator({ s.progress }, Modifier.fillMaxWidth().height(8.dp), trackColor = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = .6f), gapSize = 0.dp, drawStopIndicator = {})
            Spacer(Modifier.height(10.dp))
            s.currentItem?.let { OneLine(it.name) }
            val times = listOfNotNull(
                if (s.paused) stringResource(R.string.paused_state) else null,
                stringResource(R.string.elapsed, duration(s.elapsed)),
                s.eta?.takeIf { !s.paused }?.let { stringResource(R.string.eta, duration(it)) },
            ).joinToString(" · ")
            Text(times, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(12.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button({ onAction(if (s.paused) "resume" else "pause") }, enabled = online) {
                    Icon(if (s.paused) Icons.Outlined.PlayArrow else Icons.Outlined.Pause, null, Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(if (s.paused) R.string.resume else R.string.pause))
                }
                if (s.batchTotal > 1) TextButton({ onAction("cancel_current") }, enabled = online) { Text(stringResource(R.string.cancel_file)) }
                TextButton({ confirmCancel = true }, enabled = online) { Text(stringResource(R.string.cancel_all)) }
            }
        }
    }
    if (confirmCancel) Confirm(R.string.cancel_all_q, R.string.cancel_all, R.string.keep_running, { confirmCancel = false }) { onAction("cancel_all") }
    if (confirmAgain) Confirm(R.string.start_all_again_q, R.string.again, R.string.cancel, { confirmAgain = false }) { onStart(); onAction("restart_all") }
}

@Composable
fun Confirm(text: Int, yes: Int, no: Int, onClose: () -> Unit, onYes: () -> Unit) = Confirm(stringResource(text), yes, no, onClose, onYes)

@Composable
fun Confirm(text: String, yes: Int, no: Int, onClose: () -> Unit, onYes: () -> Unit) = AlertDialog(
    onDismissRequest = onClose, text = { Text(text) },
    confirmButton = { TextButton({ onClose(); onYes() }) { Text(stringResource(yes)) } },
    dismissButton = { TextButton(onClose) { Text(stringResource(no)) } },
)

private fun icon(it: Item): ImageVector = when (it.status) {
    "done" -> Icons.Outlined.CheckCircle
    "error" -> Icons.Outlined.ErrorOutline
    "cancelled", "skipped" -> Icons.Outlined.RemoveCircleOutline
    "waiting" -> Icons.Outlined.Schedule
    else -> Icons.Outlined.Description
}

@Composable
fun RowCard(content: @Composable () -> Unit) = Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceContainerLow)) { content() }

@Composable
fun StateIcon(icon: ImageVector, tint: Color) = Box(Modifier.size(42.dp).background(tint.copy(alpha = .13f), CircleShape), contentAlignment = Alignment.Center) { Icon(icon, null, tint = tint) }

@Composable
fun ItemRow(it: Item, current: Boolean, online: Boolean, onPlay: (() -> Unit)?, onDownload: (() -> Unit)?, onAction: (String) -> Unit) = RowCard {
    val tint = when {
        it.status == "done" -> Color(0xFF2FA36B)
        it.status == "error" -> MaterialTheme.colorScheme.error
        current -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outline
    }
    var menu by remember { mutableStateOf(false) }
    Column {
        Row(Modifier.padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            StateIcon(icon(it), tint)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(it.name, maxLines = 2, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
                val parts = buildList {
                    add(stringResource(if (it.queued) R.string.queued else statusText(it.status)))
                    if (it.active && it.total > 0) add(stringResource(R.string.chunks, it.done, it.total))
                    if (it.seconds > 0 && !it.active && it.status != "error") add((if (it.secondsExact) "" else "≈ ") + duration(it.seconds))
                }
                Text(parts.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val note = it.error.ifEmpty { it.warnings.firstOrNull().orEmpty() }
                if (note.isNotEmpty()) Text(note, style = MaterialTheme.typography.bodySmall, color = if (it.error.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error)
            }
            if (onPlay != null) FilledTonalIconButton(onPlay) { Icon(Icons.Filled.PlayArrow, stringResource(R.string.listen)) }
            Box {
                IconButton({ menu = true }) { Icon(Icons.Filled.MoreVert, stringResource(R.string.more)) }
                DropdownMenu(menu, { menu = false }) {
                    if (onDownload != null) DropdownMenuItem({ Text(stringResource(R.string.download)) }, { menu = false; onDownload() })
                    if (it.finished) DropdownMenuItem({ Text(stringResource(R.string.again)) }, { menu = false; onAction("retry") }, enabled = online)
                    DropdownMenuItem({ Text(stringResource(R.string.remove)) }, { menu = false; onAction("remove") }, enabled = online && !it.active)
                }
            }
        }
        if (it.active && it.total > 0) LinearProgressIndicator({ it.fraction }, Modifier.fillMaxWidth().height(4.dp), gapSize = 0.dp, drawStopIndicator = {})
    }
}

@Composable
fun TransferRow(t: Transfer, online: Boolean, onCancel: () -> Unit, onRetry: () -> Unit) = RowCard {
    val ctx = LocalContext.current
    val failed = t.error.isNotEmpty()
    Column {
        Row(Modifier.padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            StateIcon(if (t.kind == Kind.DOWNLOAD) Icons.Outlined.CloudDownload else Icons.Outlined.CloudUpload, if (failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                OneLine(t.name, bold = true)
                val state = when {
                    failed -> errorText(ctx, t.error)
                    !t.running && !online -> stringResource(R.string.transfer_waiting)
                    t.kind == Kind.DOWNLOAD -> stringResource(R.string.downloading)
                    else -> stringResource(R.string.sending)
                }
                Text(if (t.kind != Kind.TEXT && t.size > 0) "$state · ${size(ctx, t.size)}" else state, style = MaterialTheme.typography.bodySmall,
                    color = if (failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (failed) TextButton(onRetry) { Text(stringResource(R.string.try_again)) }
            TextButton(onCancel) { Text(stringResource(if (failed) R.string.close else R.string.cancel)) }
        }
        if (t.running) LinearProgressIndicator({ t.progress }, Modifier.fillMaxWidth().height(4.dp), color = MaterialTheme.colorScheme.secondary, gapSize = 0.dp, drawStopIndicator = {})
    }
}
