package com.opentorrent.feature.seeding
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.opentorrent.i18n.R as I18nR
import com.opentorrent.model.*

@Composable
fun SeedingScreen(settings: GlobalSeedingSettings, seedingTasks: List<DownloadTask>, isWideScreen: Boolean, onToggleGlobal: (Boolean) -> Unit, onToggleTask: (String, Boolean) -> Unit, onStopAll: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(I18nR.string.global_seeding), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Switch(settings.seedGlobalEnabled, onToggleGlobal)
                }
                Text(stringResource(I18nR.string.seed_notice), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("↑ ${seedingTasks.sumOf { it.uploadSpeed } / 1024} KB/s · ${seedingTasks.size}", Modifier.weight(1f))
                    TextButton(onStopAll, enabled = seedingTasks.isNotEmpty()) { Text(stringResource(I18nR.string.stop_all_seeding)) }
                }
            }
        }
        if (seedingTasks.isEmpty()) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(stringResource(I18nR.string.empty_seeding)) }
        else LazyVerticalGrid(columns = GridCells.Fixed(if (isWideScreen) 2 else 1), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(seedingTasks, key = { it.id }) { t ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(t.name, style = MaterialTheme.typography.titleMedium, softWrap = true)
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("↑${t.uploadSpeed / 1024}KB/s Ratio ${"%.2f".format(t.currentRatio)}", Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
                            Switch(true, { onToggleTask(t.id, it) })
                        }
                    }
                }
            }
        }
    }
}