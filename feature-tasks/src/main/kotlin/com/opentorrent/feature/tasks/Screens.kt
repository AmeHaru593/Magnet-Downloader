package com.opentorrent.feature.tasks

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.opentorrent.i18n.R as I18nR
import com.opentorrent.model.*
import com.opentorrent.theme.LocalOtdStatusColors

@Composable
fun DisclaimerScreen(onAccept: () -> Unit) {
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(28.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(I18nR.string.disclaimer_title), style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(16.dp))
            Text(stringResource(I18nR.string.disclaimer_body))
            Spacer(Modifier.height(12.dp))
            Text(stringResource(I18nR.string.seed_notice), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(28.dp))
            Button(onClick = onAccept, modifier = Modifier.fillMaxWidth()) { Text(stringResource(I18nR.string.disclaimer_accept)) }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun TasksScreen(
    tasks: List<DownloadTask>,
    isWideScreen: Boolean,
    autoSeedEnabled: Boolean,
    onToggleAutoSeed: (Boolean) -> Unit,
    onPauseResume: (DownloadTask) -> Unit,
    onResumeAll: () -> Unit,
    onPauseAll: () -> Unit,
    onDelete: (DownloadTask) -> Unit,
    onToggleSeed: (DownloadTask, Boolean) -> Unit,
    onBatchSeed: (List<String>, Boolean) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf<TaskStatus?>(null) }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    val filtered = remember(tasks, query, filter) {
        tasks.filter { (filter == null || it.status == filter) && (query.isBlank() || it.name.contains(query, true)) }
    }
    val hasPaused = filtered.any {
        it.status != TaskStatus.DOWNLOADING &&
            it.status != TaskStatus.COMPLETED &&
            it.status != TaskStatus.SEEDING
    }
    val sc = LocalOtdStatusColors.current

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "↓ ${tasks.sumOf { it.downloadSpeed } / 1024} KB/s   ↑ ${tasks.sumOf { it.uploadSpeed } / 1024} KB/s",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            Text(stringResource(I18nR.string.seed_after_complete), style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.width(6.dp))
            Switch(checked = autoSeedEnabled, onCheckedChange = onToggleAutoSeed)
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(query, { query = it }, singleLine = true, leadingIcon = { Icon(Icons.Default.Search, null) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(filter == null, { filter = null }, label = { Text("All", maxLines = 1) })
            FilterChip(filter == TaskStatus.DOWNLOADING, { filter = TaskStatus.DOWNLOADING }, label = { Text(stringResource(I18nR.string.status_downloading), maxLines = 1) })
            FilterChip(filter == TaskStatus.SEEDING, { filter = TaskStatus.SEEDING }, label = { Text(stringResource(I18nR.string.status_seeding), maxLines = 1) })
            FilterChip(filter == TaskStatus.COMPLETED, { filter = TaskStatus.COMPLETED }, label = { Text(stringResource(I18nR.string.status_completed), maxLines = 1) })
        }
        if (filtered.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${stringResource(I18nR.string.tab_tasks)} (${filtered.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = if (hasPaused) onResumeAll else onPauseAll) {
                    Text(
                        if (hasPaused) "Resume All" else "Pause All",
                        color = sc.downloading
                    )
                }
            }
        }
        if (selectedIds.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton({ onBatchSeed(selectedIds.toList(), true); selectedIds = emptySet() }) { Text("Seed On") }
                TextButton({ onBatchSeed(selectedIds.toList(), false); selectedIds = emptySet() }) { Text("Seed Off") }
            }
        }
        Spacer(Modifier.height(4.dp))
        if (filtered.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.CloudDownload, null, Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(8.dp)); Text(stringResource(I18nR.string.empty_tasks))
                }
            }
        } else {
            LazyVerticalGrid(columns = GridCells.Fixed(if (isWideScreen) 2 else 1), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(filtered, key = { it.id }) { t ->
                    val p by animateFloatAsState(t.progress, label = "p")
                    val accent = when (t.status) {
                        TaskStatus.DOWNLOADING -> sc.downloading
                        TaskStatus.SEEDING -> sc.seeding
                        TaskStatus.ERROR -> sc.error
                        TaskStatus.COMPLETED -> sc.completed
                        else -> sc.paused
                    }
                    val isFinished = t.status == TaskStatus.COMPLETED || t.status == TaskStatus.SEEDING
                    Card(
                        Modifier.fillMaxWidth().combinedClickable(
                            onClick = { if (selectedIds.isNotEmpty()) selectedIds = if (t.id in selectedIds) selectedIds - t.id else selectedIds + t.id },
                            onLongClick = { selectedIds = selectedIds + t.id }
                        ),
                        border = BorderStroke(1.dp, if (t.id in selectedIds) MaterialTheme.colorScheme.primary else sc.cardBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = sc.cardElevation)
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(t.name, style = MaterialTheme.typography.titleMedium, softWrap = true)
                                Spacer(Modifier.height(6.dp))
                                LinearProgressIndicator(progress = { p.coerceIn(0f, 1f) }, color = accent, modifier = Modifier.fillMaxWidth())
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text("${(t.progress * 100).toInt()}%  ↓${t.downloadSpeed / 1024}KB/s", Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
                                    if (t.type != TaskType.HTTP) {
                                        TextButton(
                                            onClick = { onToggleSeed(t, !t.seeding.seedEnabled) },
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Upload,
                                                null,
                                                Modifier.size(16.dp),
                                                tint = if (t.seeding.seedEnabled) sc.seeding else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(Modifier.width(2.dp))
                                            Text(
                                                if (t.seeding.seedEnabled) "Seed ON" else "Seed OFF",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (t.seeding.seedEnabled) sc.seeding else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    IconButton({ onDelete(t) }) { Icon(Icons.Default.Delete, null) }
                                }
                                if (!t.errorMessage.isNullOrBlank()) {
                                    Text(
                                        t.errorMessage!!,
                                        color = sc.error,
                                        style = MaterialTheme.typography.labelSmall,
                                        softWrap = true
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Switch(
                                checked = t.status == TaskStatus.DOWNLOADING,
                                onCheckedChange = { shouldRun ->
                                    if (shouldRun != (t.status == TaskStatus.DOWNLOADING)) {
                                        onPauseResume(t)
                                    }
                                },
                                enabled = !isFinished
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTaskSheet(
    initialUri: String,
    defaultSeedEnabled: Boolean,
    defaultSegments: Int,
    onSubmit: (uri: String, seed: Boolean, segs: Int, limit: Int, startNow: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var uri by remember(initialUri) { mutableStateOf(initialUri) }
    var seed by remember(defaultSeedEnabled) { mutableStateOf(defaultSeedEnabled) }
    var segs by remember(defaultSegments) { mutableIntStateOf(defaultSegments) }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(stringResource(I18nR.string.add_task), style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = uri,
                onValueChange = { uri = it },
                label = { Text("Magnet / HTTP(S) URL") },
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(I18nR.string.seed_after_complete), Modifier.weight(1f))
                Switch(seed, { seed = it })
            }
            Text("Segments: $segs")
            Slider(segs.toFloat(), { segs = it.toInt() }, valueRange = 1f..32f)
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onSubmit(uri.trim(), seed, segs, 0, false) },
                    enabled = uri.isNotBlank(),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("僅新增")
                }
                Button(
                    onClick = { onSubmit(uri.trim(), seed, segs, 0, true) },
                    enabled = uri.isNotBlank(),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("立即下載")
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
