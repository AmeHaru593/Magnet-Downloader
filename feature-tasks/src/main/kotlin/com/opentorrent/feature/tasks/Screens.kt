package com.opentorrent.feature.tasks

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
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
    onDelete: (DownloadTask, Boolean) -> Unit,
    onToggleSeed: (DownloadTask, Boolean) -> Unit,
    onBatchSeed: (List<String>, Boolean) -> Unit,
    onOpenFiles: (DownloadTask) -> Unit = {}
) {
    var query by remember { mutableStateOf("") }
    var tabIndex by remember { mutableIntStateOf(0) } // 0=All, 1=Downloading, 2=Complete
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    var pendingDelete by remember { mutableStateOf<DownloadTask?>(null) }
    var deleteFilesChecked by remember { mutableStateOf(false) }

    val filtered = remember(tasks, query, tabIndex) {
        tasks.filter { t ->
            val matchesTab = when (tabIndex) {
                1 -> t.status != TaskStatus.COMPLETED && t.status != TaskStatus.SEEDING
                2 -> t.status == TaskStatus.COMPLETED || t.status == TaskStatus.SEEDING
                else -> true
            }
            matchesTab && (query.isBlank() || t.name.contains(query, true))
        }
    }
    val hasPaused = filtered.any {
        it.status != TaskStatus.DOWNLOADING &&
            it.status != TaskStatus.COMPLETED &&
            it.status != TaskStatus.SEEDING
    }
    val sc = LocalOtdStatusColors.current

    Column(Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tabIndex) {
            Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text(stringResource(I18nR.string.filter_all), maxLines = 1) })
            Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text(stringResource(I18nR.string.status_downloading), maxLines = 1) })
            Tab(selected = tabIndex == 2, onClick = { tabIndex = 2 }, text = { Text(stringResource(I18nR.string.status_completed), maxLines = 1) })
        }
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
            if (filtered.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val label = when (tabIndex) {
                        1 -> stringResource(I18nR.string.status_downloading)
                        2 -> stringResource(I18nR.string.status_completed)
                        else -> stringResource(I18nR.string.tab_tasks)
                    }
                    Text(
                        "$label (${filtered.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    if (tabIndex != 2) {
                        TextButton(onClick = if (hasPaused) onResumeAll else onPauseAll) {
                            Text(
                                if (hasPaused) stringResource(I18nR.string.resume_all) else stringResource(I18nR.string.pause_all),
                                color = sc.downloading
                            )
                        }
                    }
                }
            }
            if (selectedIds.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton({ onBatchSeed(selectedIds.toList(), true); selectedIds = emptySet() }) { Text(stringResource(I18nR.string.seed_on)) }
                    TextButton({ onBatchSeed(selectedIds.toList(), false); selectedIds = emptySet() }) { Text(stringResource(I18nR.string.seed_off)) }
                }
            }
            Spacer(Modifier.height(4.dp))
            if (filtered.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Inventory2, null, Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(8.dp))
                        Text(stringResource(I18nR.string.empty_tasks))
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
                                            IconButton(onClick = { onOpenFiles(t) }, modifier = Modifier.size(36.dp)) {
                                                Icon(Icons.Default.Checklist, contentDescription = null, modifier = Modifier.size(20.dp))
                                            }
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
                                                    if (t.seeding.seedEnabled) stringResource(I18nR.string.seed_on) else stringResource(I18nR.string.seed_off),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (t.seeding.seedEnabled) sc.seeding else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        IconButton({ pendingDelete = t; deleteFilesChecked = false }) { Icon(Icons.Default.Delete, null) }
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
                                if (!isFinished) {
                                    Switch(
                                        checked = t.status == TaskStatus.DOWNLOADING,
                                        onCheckedChange = { shouldRun ->
                                            if (shouldRun != (t.status == TaskStatus.DOWNLOADING)) {
                                                onPauseResume(t)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { task ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(I18nR.string.delete_task_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(task.name, softWrap = true)
                    Row(
                        Modifier.fillMaxWidth().clickable { deleteFilesChecked = !deleteFilesChecked },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = deleteFilesChecked, onCheckedChange = { deleteFilesChecked = it })
                        Text(stringResource(I18nR.string.delete_with_files))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(task, deleteFilesChecked)
                    pendingDelete = null
                }) {
                    Text(stringResource(I18nR.string.delete_confirm), color = sc.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(I18nR.string.cancel))
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileSelectionSheet(
    taskName: String,
    files: List<TorrentFileEntry>,
    onRefresh: () -> Unit,
    onApply: (Set<Int>) -> Unit,
    onDismiss: () -> Unit
) {
    var selected by remember(files) { mutableStateOf(files.filter { it.selected }.map { it.index }.toSet()) }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp)) {
            Text(stringResource(I18nR.string.select_files_title), style = MaterialTheme.typography.titleMedium)
            Text(taskName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, softWrap = true)
            Spacer(Modifier.height(8.dp))
            if (files.isEmpty()) {
                Text(stringResource(I18nR.string.files_loading_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onRefresh, Modifier.fillMaxWidth()) { Text(stringResource(I18nR.string.refresh)) }
                Spacer(Modifier.height(16.dp))
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${selected.size} / ${files.size}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                    TextButton({ selected = files.map { it.index }.toSet() }) { Text(stringResource(I18nR.string.filter_all)) }
                    TextButton({ selected = emptySet() }) { Text(stringResource(I18nR.string.clear)) }
                }
                HorizontalDivider()
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                    items(files, key = { it.index }) { f ->
                        val checked = f.index in selected
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                selected = if (checked) selected - f.index else selected + f.index
                            }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { c -> selected = if (c) selected + f.index else selected - f.index }
                            )
                            Column(Modifier.weight(1f)) {
                                Text(f.path, style = MaterialTheme.typography.bodyMedium, softWrap = true)
                                Text(formatBytes(f.sizeBytes), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { onApply(selected) },
                    enabled = selected.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(I18nR.string.apply))
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

private fun formatBytes(bytes: Long): String {
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format("%.2f GB", gb)
        mb >= 1.0 -> String.format("%.1f MB", mb)
        kb >= 1.0 -> String.format("%.0f KB", kb)
        else -> "$bytes B"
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
                label = { Text(stringResource(I18nR.string.url_input_label)) },
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(I18nR.string.seed_after_complete), Modifier.weight(1f))
                Switch(seed, { seed = it })
            }
            Text(stringResource(I18nR.string.segments_label, segs))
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
                    Text(stringResource(I18nR.string.add_only))
                }
                Button(
                    onClick = { onSubmit(uri.trim(), seed, segs, 0, true) },
                    enabled = uri.isNotBlank(),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(I18nR.string.download_now))
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
