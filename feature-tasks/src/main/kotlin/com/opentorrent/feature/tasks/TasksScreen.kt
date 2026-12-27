package com.opentorrent.feature.tasks

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.opentorrent.i18n.R as I18nR
import com.opentorrent.model.DownloadTask
import com.opentorrent.model.TaskStatus
import com.opentorrent.theme.LocalOtdStatusColors

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun TasksScreen(
    tasks: List<DownloadTask>,
    isWideScreen: Boolean,
    onPauseResume: (DownloadTask) -> Unit,
    onDelete: (DownloadTask) -> Unit,
    onToggleSeed: (DownloadTask, Boolean) -> Unit,
    onOpenDetail: (DownloadTask) -> Unit,
    onBatchSeed: (List<String>, Boolean) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf<TaskStatus?>(null) }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    var deleteCandidate by remember { mutableStateOf<DownloadTask?>(null) }

    val filtered = remember(tasks, query, filter) {
        tasks.filter { (filter == null || it.status == filter) && (query.isBlank() || it.name.contains(query, true)) }
    }
    val statusColors = LocalOtdStatusColors.current

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(8.dp))
        Text("↓ ${tasks.sumOf { it.downloadSpeed } / 1024} KB/s   ↑ ${tasks.sumOf { it.uploadSpeed } / 1024} KB/s",
            style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = query, onValueChange = { query = it }, singleLine = true,
            leadingIcon = { Icon(Icons.Default.Search, null) }, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = filter == null, onClick = { filter = null }, label = { Text("All") })
            FilterChip(selected = filter == TaskStatus.DOWNLOADING, onClick = { filter = TaskStatus.DOWNLOADING }, label = { Text(stringResource(I18nR.string.status_downloading)) })
            FilterChip(selected = filter == TaskStatus.SEEDING, onClick = { filter = TaskStatus.SEEDING }, label = { Text(stringResource(I18nR.string.status_seeding)) })
            FilterChip(selected = filter == TaskStatus.COMPLETED, onClick = { filter = TaskStatus.COMPLETED }, label = { Text(stringResource(I18nR.string.status_completed)) })
        }
        if (selectedIds.isNotEmpty()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { onBatchSeed(selectedIds.toList(), true); selectedIds = emptySet() }) { Text("Seed On (${selectedIds.size})") }
                TextButton(onClick = { onBatchSeed(selectedIds.toList(), false); selectedIds = emptySet() }) { Text("Seed Off") }
                TextButton(onClick = { selectedIds = emptySet() }) { Text("Cancel") }
            }
        }
        Spacer(Modifier.height(8.dp))

        if (filtered.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.CloudDownload, null, Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(I18nR.string.empty_tasks))
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(if (isWideScreen) 2 else 1),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { task ->
                    val animProgress by animateFloatAsState(targetValue = task.progress, label = "prog")
                    val accent = when (task.status) {
                        TaskStatus.DOWNLOADING -> statusColors.downloading
                        TaskStatus.SEEDING -> statusColors.seeding
                        TaskStatus.ERROR -> statusColors.error
                        TaskStatus.COMPLETED -> statusColors.completed
                        else -> statusColors.paused
                    }
                    Card(
                        modifier = Modifier.fillMaxWidth().combinedClickable(
                            onClick = {
                                if (selectedIds.isNotEmpty()) {
                                    selectedIds = if (task.id in selectedIds) selectedIds - task.id else selectedIds + task.id
                                } else onOpenDetail(task)
                            },
                            onLongClick = { selectedIds = selectedIds + task.id }
                        ),
                        border = BorderStroke(1.dp, if (task.id in selectedIds) MaterialTheme.colorScheme.primary else statusColors.cardBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = statusColors.cardElevation)
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            // 完整顯示檔名，不截斷、自動換行
                            Text(task.name, style = MaterialTheme.typography.titleMedium, softWrap = true)
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(progress = { animProgress.coerceIn(0f, 1f) }, color = accent, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(6.dp))
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "${(task.progress * 100).toInt()}%  ↓${task.downloadSpeed / 1024}KB/s  ↑${task.uploadSpeed / 1024}KB/s",
                                    style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f)
                                )
                                if (task.status == TaskStatus.COMPLETED || task.status == TaskStatus.SEEDING) {
                                    Switch(checked = task.seeding.seedEnabled && task.status == TaskStatus.SEEDING, onCheckedChange = { onToggleSeed(task, it) })
                                }
                                IconButton(onClick = { onPauseResume(task) }) {
                                    Icon(if (task.status == TaskStatus.DOWNLOADING) Icons.Default.Pause else Icons.Default.PlayArrow, null)
                                }
                                IconButton(onClick = { deleteCandidate = task }) { Icon(Icons.Default.Delete, null) }
                            }
                        }
                    }
                }
            }
        }
    }

    deleteCandidate?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete Task?") },
            text = { Text(target.name) },
            confirmButton = { TextButton(onClick = { onDelete(target); deleteCandidate = null }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") } }
        )
    }
}