package com.opentorrent.downloader

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.opentorrent.feature.seeding.SeedingScreen
import com.opentorrent.feature.settings.SettingsScreen
import com.opentorrent.feature.tasks.AddTaskSheet
import com.opentorrent.feature.tasks.DisclaimerScreen
import com.opentorrent.feature.tasks.TasksScreen
import com.opentorrent.i18n.LocaleManager
import com.opentorrent.i18n.R as I18nR
import com.opentorrent.model.*
import com.opentorrent.service.BatteryOptimizationHelper
import com.opentorrent.service.DownloadForegroundService
import com.opentorrent.theme.OpenTorrentTheme
import kotlinx.coroutines.launch
import java.util.UUID

class MainActivity : AppCompatActivity() {
    private val container get() = (application as OpenTorrentApp).container
    private var incomingUri by mutableStateOf("")

    private val notifPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }
    private val customSoundPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            lifecycleScope.launch { container.settingsStore.updateSound { it.copy(preset = SoundPreset.CUSTOM, customSoundUri = uri.toString()) } }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        handleIncomingIntent(intent)

        setContent {
            val settings by container.settingsStore.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
            val tasks by container.taskRepository.observeTasks().collectAsStateWithLifecycle(initialValue = emptyList())
            val seedingTasks by container.taskRepository.observeSeedingTasks().collectAsStateWithLifecycle(initialValue = emptyList())

            LaunchedEffect(settings.language) { LocaleManager.apply(settings.language) }
            LaunchedEffect(settings.sound) { container.soundManager.syncChannels(settings.sound) }

            OpenTorrentTheme(mode = settings.themeMode) {
                if (!settings.disclaimerAccepted) {
                    DisclaimerScreen(onAccept = { lifecycleScope.launch { container.settingsStore.acceptDisclaimer() } })
                } else {
                    var currentTab by remember { mutableIntStateOf(0) }
                    var showAdd by remember { mutableStateOf(incomingUri.isNotBlank()) }
                    val snackbar = remember { SnackbarHostState() }

                    BoxWithConstraints(Modifier.fillMaxSize()) {
                        val isWide = maxWidth >= 600.dp

                        Scaffold(
                            snackbarHost = { SnackbarHost(snackbar) },
                            bottomBar = {
                                if (!isWide) {
                                    NavigationBar {
                                        NavigationBarItem(currentTab == 0, { currentTab = 0 }, { Icon(Icons.Default.Download, null) }, label = { Text(stringResource(I18nR.string.tab_tasks)) })
                                        NavigationBarItem(currentTab == 1, { currentTab = 1 }, { Icon(Icons.Default.Upload, null) }, label = { Text(stringResource(I18nR.string.tab_seeding)) })
                                        NavigationBarItem(currentTab == 2, { currentTab = 2 }, { Icon(Icons.Default.Settings, null) }, label = { Text(stringResource(I18nR.string.tab_settings)) })
                                    }
                                }
                            },
                            floatingActionButton = {
                                if (currentTab == 0) {
                                    FloatingActionButton(onClick = { showAdd = true }) { Icon(Icons.Default.Add, null) }
                                }
                            }
                        ) { innerPadding ->
                            Row(Modifier.fillMaxSize().padding(innerPadding)) {
                                if (isWide) {
                                    NavigationRail {
                                        NavigationRailItem(currentTab == 0, { currentTab = 0 }, { Icon(Icons.Default.Download, null) }, label = { Text(stringResource(I18nR.string.tab_tasks)) })
                                        NavigationRailItem(currentTab == 1, { currentTab = 1 }, { Icon(Icons.Default.Upload, null) }, label = { Text(stringResource(I18nR.string.tab_seeding)) })
                                        NavigationRailItem(currentTab == 2, { currentTab = 2 }, { Icon(Icons.Default.Settings, null) }, label = { Text(stringResource(I18nR.string.tab_settings)) })
                                    }
                                }
                                Box(Modifier.weight(1f).fillMaxHeight()) {
                                    when (currentTab) {
                                        0 -> TasksScreen(
                                            tasks = tasks,
                                            isWideScreen = isWide,
                                            onPauseResume = { t ->
                                                lifecycleScope.launch {
                                                    if (t.status == TaskStatus.DOWNLOADING) {
                                                        container.httpEngine.pause(t.id); container.btEngine.pauseTask(t.id)
                                                        container.taskRepository.save(TaskStateMachine().pause(t))
                                                    } else {
                                                        container.taskRepository.save(TaskStateMachine().resume(t))
                                                        startForegroundService(Intent(this@MainActivity, DownloadForegroundService::class.java))
                                                    }
                                                }
                                            },
                                            onDelete = { t ->
                                                lifecycleScope.launch {
                                                    container.httpEngine.pause(t.id); container.btEngine.removeTask(t.id, false)
                                                    container.taskRepository.delete(t.id)
                                                }
                                            },
                                            onToggleSeed = { t, enabled ->
                                                lifecycleScope.launch {
                                                    container.seedingManager.toggleTaskSeeding(t.id, enabled)
                                                    snackbar.showSnackbar(if (enabled) "Seeding enabled" else "Seeding disabled")
                                                }
                                            },
                                            onOpenDetail = { },
                                            onBatchSeed = { ids, enabled -> lifecycleScope.launch { container.seedingManager.setBatchSeeding(ids, enabled) } }
                                        )
                                        1 -> SeedingScreen(
                                            settings = settings.seeding,
                                            seedingTasks = seedingTasks,
                                            isWideScreen = isWide,
                                            onToggleGlobal = { e -> lifecycleScope.launch { container.seedingManager.setGlobalSeeding(e) } },
                                            onToggleTask = { id, e -> lifecycleScope.launch { container.seedingManager.toggleTaskSeeding(id, e) } },
                                            onStopAll = { lifecycleScope.launch { container.seedingManager.stopAllSeeding() } }
                                        )
                                        2 -> SettingsScreen(
                                            settings = settings,
                                            onThemeChange = { m -> lifecycleScope.launch { container.settingsStore.setTheme(m) } },
                                            onLanguageChange = { l -> lifecycleScope.launch { container.settingsStore.setLanguage(l) } },
                                            onGlobalSeedToggle = { e -> lifecycleScope.launch { container.seedingManager.setGlobalSeeding(e) } },
                                            onSoundUpdate = { fn -> lifecycleScope.launch { container.settingsStore.updateSound(fn) } },
                                            onRequestBatteryWhitelist = { startActivity(BatteryOptimizationHelper.createRequestIntent(this@MainActivity)) },
                                            onPickCustomSound = { customSoundPicker.launch(arrayOf("audio/*")) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (showAdd) {
                        AddTaskSheet(
                            initialUri = incomingUri,
                            defaultSeedEnabled = settings.seeding.seedGlobalEnabled,
                            defaultSegments = settings.defaultSegmentCount,
                            onPickTorrentFile = { },
                            onPickSaveDir = { },
                            onSubmit = { uri, seedEnabled, segs, limit ->
                                val type = if (uri.startsWith("magnet:", true)) TaskType.MAGNET else TaskType.HTTP
                                val id = UUID.randomUUID().toString()
                                val task = DownloadTask(
                                    id = id, type = type,
                                    name = uri.substringAfter("dn=").substringBefore("&").ifBlank { "download_${id.take(6)}" },
                                    sourceUri = uri,
                                    saveDir = getExternalFilesDir(null)?.absolutePath ?: filesDir.absolutePath,
                                    segmentCount = segs, downloadLimitKBps = limit,
                                    seeding = SeedingConfig(seedEnabled, settings.seeding.defaultSeedRatioLimit, settings.seeding.defaultSeedTimeLimitMinutes, settings.seeding.globalUploadLimitKBps)
                                )
                                lifecycleScope.launch {
                                    container.taskRepository.save(task)
                                    startForegroundService(Intent(this@MainActivity, DownloadForegroundService::class.java))
                                }
                                incomingUri = ""; showAdd = false
                            },
                            onDismiss = { incomingUri = ""; showAdd = false }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent); handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val raw = when (intent?.action) {
            Intent.ACTION_VIEW -> intent.dataString
            Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT)
            else -> null
        }
        if (!raw.isNullOrBlank()) incomingUri = raw.trim()
    }
}