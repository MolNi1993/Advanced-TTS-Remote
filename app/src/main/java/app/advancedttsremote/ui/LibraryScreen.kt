package app.advancedttsremote.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Forward30
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Audiotrack
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.advancedttsremote.R
import app.advancedttsremote.data.LibraryFile
import app.advancedttsremote.net.Kind
import app.advancedttsremote.net.Transfer
import app.advancedttsremote.service.Playback
import app.advancedttsremote.service.Playing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(c: Controller, online: Boolean) {
    val files by c.library.collectAsStateWithLifecycle()
    val loading by c.loadingLibrary.collectAsStateWithLifecycle()
    val downloads by c.downloads.collectAsStateWithLifecycle()
    val transfers by c.transfers.collectAsStateWithLifecycle()
    val now by c.now.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    val ctx = LocalContext.current
    LaunchedEffect(online) { if (online) c.loadLibrary() }
    PullToRefreshBox(loading && files != null, c::loadLibrary, Modifier.fillMaxSize()) {
        // Heruntergeladenes bleibt sichtbar, auch ohne PC oder wenn die Datei dort gelöscht wurde
        val all = remember(files, downloads) {
            val known = files.orEmpty()
            val keys = known.map { it.key }.toSet()
            (known + downloads.filterKeys { it !in keys }.map { (k, d) -> LibraryFile(k, d.name, d.size, d.modified) }).sortedByDescending { it.modified }
        }
        val shown = remember(all, query) { all.filter { query.isBlank() || it.name.contains(query.trim(), ignoreCase = true) } }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (all.size > 8) item(key = "search") {
                OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true, leadingIcon = { Icon(Icons.Outlined.Search, null) },
                    placeholder = { Text(stringResource(R.string.search)) }, shape = RoundedCornerShape(50))
            }
            if (!online && all.isNotEmpty()) item(key = "offline") { Hint(stringResource(R.string.library_offline)) }
            if (files == null && all.isEmpty()) item(key = "load") { if (online) Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } else Empty(null, stringResource(R.string.library_offline)) }
            else if (shown.isEmpty()) item(key = "empty") { Empty(null, stringResource(if (all.isEmpty()) R.string.library_empty else R.string.no_hits)) }
            items(shown, key = { it.key }) { f ->
                val local = f.key in downloads
                LibraryRow(
                    f, local, transfers.firstOrNull { it.kind == Kind.DOWNLOAD && it.key == f.key && it.error.isEmpty() }, now?.key == f.key, now?.key == f.key && now?.playing == true, online || local,
                    onPlay = { if (now?.key == f.key) c.playback.toggle() else c.play(f.key, f.name) },
                    onDownload = { c.download(f.key, f.name, f.size) }, onShare = { c.share(ctx, f.key) }, onDelete = { c.deleteLocal(f.key) },
                )
            }
        }
    }
}

@Composable
fun LibraryRow(f: LibraryFile, local: Boolean, loading: Transfer?, current: Boolean, playing: Boolean, playable: Boolean, onPlay: () -> Unit, onDownload: () -> Unit, onShare: () -> Unit, onDelete: () -> Unit) = RowCard {
    val ctx = LocalContext.current
    var menu by remember { mutableStateOf(false) }
    Row(Modifier.padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        StateIcon(if (local) Icons.Outlined.PhoneAndroid else Icons.Outlined.Audiotrack, if (current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(f.name.removeSuffix(".mp3"), maxLines = 2, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium, color = if (current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
            Text(listOfNotNull(date(ctx, f.modified), size(ctx, f.size), if (local) stringResource(R.string.downloaded) else null).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        when {
            loading != null -> Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                if (loading.running) CircularProgressIndicator({ loading.progress }, Modifier.size(24.dp), strokeWidth = 3.dp) else CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp)
            }
            !local -> IconButton(onDownload) { Icon(Icons.Outlined.CloudDownload, stringResource(R.string.download)) }
        }
        FilledTonalIconButton(onPlay, enabled = playable) { Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, stringResource(if (playing) R.string.pause else R.string.play)) }
        if (local) Box {
            IconButton({ menu = true }) { Icon(Icons.Filled.MoreVert, stringResource(R.string.more)) }
            DropdownMenu(menu, { menu = false }) {
                DropdownMenuItem({ Text(stringResource(R.string.share)) }, { menu = false; onShare() })
                DropdownMenuItem({ Text(stringResource(R.string.delete_local)) }, { menu = false; onDelete() })
            }
        } else Spacer(Modifier.width(8.dp))
    }
}

@Composable
fun MiniPlayer(p: Playing, onToggle: () -> Unit, onClose: () -> Unit, onOpen: () -> Unit) = Surface(onOpen, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
    Column {
        LinearProgressIndicator({ if (p.duration > 0) (p.position.toFloat() / p.duration).coerceIn(0f, 1f) else 0f }, Modifier.fillMaxWidth().height(3.dp), gapSize = 0.dp, drawStopIndicator = {})
        Row(Modifier.padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                OneLine(p.title, bold = true)
                Text(if (p.failed) stringResource(R.string.play_failed) else "${duration((p.position / 1000).toInt())} / ${duration((p.duration / 1000).toInt())}",
                    style = MaterialTheme.typography.bodySmall, color = if (p.failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            PlayButton(p, onToggle, 44)
            IconButton(onClose) { Icon(Icons.Filled.Close, stringResource(R.string.close)) }
        }
    }
}

@Composable
private fun PlayButton(p: Playing, onToggle: () -> Unit, size: Int) = FilledIconButton(onToggle, Modifier.size(size.dp)) {
    if (p.loading) CircularProgressIndicator(Modifier.size((size / 2).dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
    else Icon(if (p.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, stringResource(if (p.playing) R.string.pause else R.string.play), Modifier.size((size * .55).dp))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerSheet(p: Playing, player: Playback, onClose: () -> Unit) = ModalBottomSheet(onClose, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
    PlayerControls(p, player::seek, player::back, player::toggle, player::forward, player::speed)
}

@Composable
fun PlayerControls(p: Playing, onSeek: (Long) -> Unit, onBack: () -> Unit, onToggle: () -> Unit, onForward: () -> Unit, onSpeed: (Float) -> Unit) {
    var drag by remember { mutableStateOf<Float?>(null) }
    Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp).padding(bottom = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(p.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis)
        if (p.failed) Text(stringResource(R.string.play_failed), Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        val pos = drag ?: if (p.duration > 0) (p.position.toFloat() / p.duration).coerceIn(0f, 1f) else 0f
        Slider(pos, { drag = it }, enabled = p.duration > 0, onValueChangeFinished = { drag?.let { onSeek((it * p.duration).toLong()) }; drag = null })
        Row(Modifier.fillMaxWidth()) {
            Text(duration((pos * p.duration / 1000).toInt()), Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
            Text(duration((p.duration / 1000).toInt()), style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            // „15“ gibt es nicht als Symbol: Pfeil mit Beschriftung
            IconButton(onBack, Modifier.size(56.dp)) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Outlined.Replay, stringResource(R.string.back15), Modifier.size(28.dp)); Text("15", style = MaterialTheme.typography.labelSmall) } }
            PlayButton(p, onToggle, 72)
            IconButton(onForward, Modifier.size(56.dp)) { Icon(Icons.Filled.Forward30, stringResource(R.string.forward30), Modifier.size(34.dp)) }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1f, 1.25f, 1.5f, 2f).forEach { v -> FilterChip(p.speed == v, { onSpeed(v) }, { Text(java.text.NumberFormat.getInstance().format(v) + "×") }) }
        }
    }
}
