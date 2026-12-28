package com.opentorrent.downloader

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import java.util.Locale
import android.content.res.Configuration
import android.content.Context
import android.os.Environment
import android.provider.DocumentsContract
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.opentorrent.engine.bt.LibtorrentEngineImpl
import com.opentorrent.feature.settings.SettingsScreen
import com.opentorrent.feature.tasks.*
import com.opentorrent.i18n.R as I18nR
import com.opentorrent.model.*
import com.opentorrent.service.BatteryOptimizationHelper
import com.opentorrent.service.DownloadForegroundService
import com.opentorrent.theme.OpenTorrentTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.net.URLDecoder
import java.util.UUID

class MainActivity : AppCompatActivity() {
    override fun attachBaseContext(newBase: Context) {
        val savedTag = newBase.getSharedPreferences("otd_prefs", Context.MODE_PRIVATE)
            .getString("locale_tag", "") ?: ""
        if (savedTag.isBlank()) {
            super.attachBaseContext(newBase)
            return
        }
        val locale = when (savedTag) {
            "zh-CN" -> Locale.SIMPLIFIED_CHINESE
            "zh-TW" -> Locale.TRADITIONAL_CHINESE
            "id" -> Locale("in")
            else -> Locale.forLanguageTag(savedTag)
        }
        Locale.setDefault(locale)
        val config = Configuration(newBase.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    private val c get() = (application as OpenTorrentApp).container
    private var incomingUri by mutableStateOf("")
    private var downloadDir by mutableStateOf("")
    private var selectedLocaleTag by mutableStateOf("")
    private var autoCloseOnComplete by mutableStateOf(false)
    private val prefs by lazy { getSharedPreferences("otd_prefs", MODE_PRIVATE) }
    private val notifPerm = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }
    private val dirPicker = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            val resolved = resolveTreeUriToPath(uri)
            if (resolved != null) {
                downloadDir = resolved
                prefs.edit().putString("download_dir", resolved).apply()
            }
        }
    }

    private fun resolveTreeUriToPath(uri: Uri): String? {
        val docId = DocumentsContract.getTreeDocumentId(uri) ?: return null
        return if (docId.startsWith("primary:")) {
            "/storage/emulated/0/" + docId.removePrefix("primary:")
        } else {
            null
        }
    }

    @Suppress("DEPRECATION")
    private fun defaultSaveDir(): String {
        val publicDownloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        return if (publicDownloads != null && (publicDownloads.exists() || publicDownloads.mkdirs())) {
            publicDownloads.absolutePath
        } else {
            getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)?.absolutePath
                ?: getExternalFilesDir(null)?.absolutePath
                ?: filesDir.absolutePath
        }
    }

    private fun startEngineFor(t: DownloadTask) {
        val dir = t.saveDir.ifBlank { downloadDir.ifBlank { defaultSaveDir() } }
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                if (t.type == TaskType.MAGNET || t.sourceUri.startsWith("magnet:", true)) {
                    c.btEngine.addMagnet(t.id, t.sourceUri, dir, false)
                    c.btEngine.resumeTask(t.id)
                }
            } catch (e: Throwable) {
                c.taskRepository.save(
                    t.copy(
                        status = TaskStatus.ERROR,
                        errorMessage = "${e.javaClass.simpleName}: ${e.message ?: "unknown error"}"
                    )
                )
            }
        }
    }

    private fun pauseEngineFor(t: DownloadTask) {
        lifecycleScope.launch(Dispatchers.IO) {
            runCatching { c.httpEngine.pause(t.id) }
            runCatching { c.btEngine.pauseTask(t.id) }
        }
    }

    private fun deleteLocalFileIfPresent(t: DownloadTask) {
        runCatching {
            val target = File(t.saveDir, t.name)
            if (target.exists()) target.deleteRecursively()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        downloadDir = prefs.getString("download_dir", null) ?: defaultSaveDir()
        selectedLocaleTag = prefs.getString("locale_tag", "") ?: ""

        autoCloseOnComplete = prefs.getBoolean("auto_close_on_complete", false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        parseIntent(intent)

        setContent {
            val loadedSettings by c.settingsStore.settings.collectAsStateWithLifecycle(initialValue = null)
            val settings = loadedSettings ?: return@setContent
            val tasks by c.taskRepository.observeTasks().collectAsStateWithLifecycle(emptyList())
            val latestTasks by rememberUpdatedState(tasks)
            var hadActiveDownload by remember { mutableStateOf(false) }

            LaunchedEffect(tasks, autoCloseOnComplete) {
                val activeCount = tasks.count { it.status == TaskStatus.DOWNLOADING }
                if (activeCount > 0) {
                    hadActiveDownload = true
                } else if (hadActiveDownload && autoCloseOnComplete && tasks.isNotEmpty()) {
                    val allDone = tasks.all { it.status == TaskStatus.COMPLETED || it.status == TaskStatus.SEEDING }
                    if (allDone) {
                        hadActiveDownload = false
                        runCatching { stopService(Intent(this@MainActivity, DownloadForegroundService::class.java)) }
                        finishAndRemoveTask()
                    }
                }
            }

            LaunchedEffect(Unit) {
                var lastUpdate = 0L
                c.btEngine.statsFlow.collect { snap ->
                    val now = System.currentTimeMillis()
                    if (now - lastUpdate < 800L) return@collect
                    val t = latestTasks.firstOrNull { it.id == snap.taskId } ?: return@collect
                    lastUpdate = now
                    val progress = if (snap.totalBytes > 0L) {
                        (snap.downloadedBytes.toFloat() / snap.totalBytes.toFloat()).coerceIn(0f, 1f)
                    } else {
                        t.progress
                    }
                    val nextStatus = if (snap.totalBytes > 0L && snap.downloadedBytes >= snap.totalBytes) {
                        if (t.seeding.seedEnabled) TaskStatus.SEEDING else TaskStatus.COMPLETED
                    } else {
                        t.status
                    }
                    c.taskRepository.save(
                        t.copy(
                            status = nextStatus,
                            downloadSpeed = snap.downloadSpeedBps,
                            uploadSpeed = snap.uploadSpeedBps,
                            downloadedBytes = snap.downloadedBytes,
                            totalBytes = snap.totalBytes,
                            progress = progress
                        )
                    )
                }
            }

            OpenTorrentTheme(settings.themeMode) {
                if (!settings.disclaimerAccepted) {
                    DisclaimerScreen { lifecycleScope.launch { c.settingsStore.acceptDisclaimer() } }
                } else {
                    var tab by rememberSaveable { mutableIntStateOf(0) } // 0=Tasks, 1=Settings
                    var showAdd by remember { mutableStateOf(incomingUri.isNotBlank()) }
                    var fileTask by remember { mutableStateOf<DownloadTask?>(null) }
                    var fileEntries by remember { mutableStateOf<List<TorrentFileEntry>>(emptyList()) }

                    LaunchedEffect(incomingUri) {
                        if (incomingUri.isNotBlank()) {
                            tab = 0
                            showAdd = true
                        }
                    }

                    BoxWithConstraints(Modifier.fillMaxSize()) {
                        val wide = maxWidth >= 600.dp
                        Scaffold(
                            bottomBar = {
                                if (!wide) NavigationBar {
                                    NavigationBarItem(tab == 0, { tab = 0 }, { Icon(Icons.Default.Download, null) }, label = { Text(stringResource(I18nR.string.tab_tasks)) })
                                    NavigationBarItem(tab == 1, { tab = 1 }, { Icon(Icons.Default.Settings, null) }, label = { Text(stringResource(I18nR.string.tab_settings)) })
                                }
                            },
                            floatingActionButton = {
                                if (tab == 0) FloatingActionButton({ showAdd = true }) { Icon(Icons.Default.Add, null) }
                            }
                        ) { pad ->
                            Row(Modifier.fillMaxSize().padding(pad)) {
                                if (wide) NavigationRail {
                                    NavigationRailItem(tab == 0, { tab = 0 }, { Icon(Icons.Default.Download, null) }, label = { Text(stringResource(I18nR.string.tab_tasks)) })
                                    NavigationRailItem(tab == 1, { tab = 1 }, { Icon(Icons.Default.Settings, null) }, label = { Text(stringResource(I18nR.string.tab_settings)) })
                                }
                                Box(Modifier.weight(1f).fillMaxHeight()) {
                                    when (tab) {
                                        0 -> TasksScreen(
                                            tasks = tasks,
                                            isWideScreen = wide,
                                            autoSeedEnabled = settings.seeding.seedGlobalEnabled,
                                            onToggleAutoSeed = { e -> lifecycleScope.launch { c.seedingManager.setGlobalSeeding(e) } },
                                            onPauseResume = { t ->
                                                lifecycleScope.launch {
                                                    if (t.status == TaskStatus.DOWNLOADING) {
                                                        pauseEngineFor(t)
                                                        c.taskRepository.save(t.copy(status = TaskStatus.PAUSED, downloadSpeed = 0L, uploadSpeed = 0L))
                                                    } else {
                                                        val resumed = t.copy(status = TaskStatus.DOWNLOADING, errorMessage = null)
                                                        c.taskRepository.save(resumed)
                                                        startEngineFor(resumed)
                                                        runCatching { startForegroundService(Intent(this@MainActivity, DownloadForegroundService::class.java)) }
                                                    }
                                                }
                                            },
                                            onResumeAll = {
                                                lifecycleScope.launch {
                                                    val toResume = tasks.filter {
                                                        it.status != TaskStatus.DOWNLOADING &&
                                                            it.status != TaskStatus.COMPLETED &&
                                                            it.status != TaskStatus.SEEDING
                                                    }
                                                    toResume.forEach { t ->
                                                        val resumed = t.copy(status = TaskStatus.DOWNLOADING, errorMessage = null)
                                                        c.taskRepository.save(resumed)
                                                        startEngineFor(resumed)
                                                    }
                                                    if (toResume.isNotEmpty()) {
                                                        runCatching { startForegroundService(Intent(this@MainActivity, DownloadForegroundService::class.java)) }
                                                    }
                                                }
                                            },
                                            onPauseAll = {
                                                lifecycleScope.launch {
                                                    tasks.filter { it.status == TaskStatus.DOWNLOADING }.forEach { t ->
                                                        pauseEngineFor(t)
                                                        c.taskRepository.save(t.copy(status = TaskStatus.PAUSED, downloadSpeed = 0L, uploadSpeed = 0L))
                                                    }
                                                }
                                            },
                                            onDelete = { t, deleteFiles ->
                                                lifecycleScope.launch(Dispatchers.IO) {
                                                    runCatching { c.httpEngine.pause(t.id) }
                                                    runCatching { c.btEngine.removeTask(t.id, deleteFiles) }
                                                    if (deleteFiles) deleteLocalFileIfPresent(t)
                                                    c.taskRepository.delete(t.id)
                                                }
                                            },
                                            onToggleSeed = { t, e -> lifecycleScope.launch { c.seedingManager.toggleTaskSeeding(t.id, e) } },
                                            onBatchSeed = { ids, e -> lifecycleScope.launch { c.seedingManager.setBatchSeeding(ids, e) } },
                                            onOpenFiles = { t ->
                                                fileTask = t
                                                lifecycleScope.launch(Dispatchers.IO) {
                                                    val impl = c.btEngine as? LibtorrentEngineImpl
                                                    fileEntries = impl?.getTaskFiles(t.id) ?: emptyList()
                                                }
                                            }
                                        )
                                        1 -> SettingsScreen(
                                            settings = settings,
                                            onThemeChange = { m -> lifecycleScope.launch { c.settingsStore.setTheme(m) } },
                                            onLanguageChange = {},
                                            onGlobalSeedToggle = { e -> lifecycleScope.launch { c.seedingManager.setGlobalSeeding(e) } },
                                            onSoundUpdate = {},
                                            onRequestBatteryWhitelist = { startActivity(BatteryOptimizationHelper.createRequestIntent(this@MainActivity)) },
                                            onPickCustomSound = {},
                                            downloadDir = downloadDir,
                                            onPickDownloadDir = { dirPicker.launch(null) },
                                            selectedLocaleTag = selectedLocaleTag,
                                            onSelectLocaleTag = { tag ->
                                                if (tag != selectedLocaleTag) {
                                                    selectedLocaleTag = tag
                                                    prefs.edit().putString("locale_tag", tag).commit()
                                                    val locales = if (tag.isBlank()) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(tag)
                                                    AppCompatDelegate.setApplicationLocales(locales)
                                                    recreate()
                                                }
                                            },
                                            autoCloseOnComplete = autoCloseOnComplete,
                                            onToggleAutoCloseOnComplete = { enabled ->
                                                autoCloseOnComplete = enabled
                                                prefs.edit().putBoolean("auto_close_on_complete", enabled).apply()
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (showAdd) AddTaskSheet(
                        incomingUri,
                        settings.seeding.seedGlobalEnabled,
                        settings.defaultSegmentCount,
                        { uri, seed, segs, limit, startNow ->
                            val type = if (uri.startsWith("magnet:", true)) TaskType.MAGNET else TaskType.HTTP
                            val id = UUID.randomUUID().toString()
                            val decodedName = runCatching {
                                if (uri.contains("dn=")) URLDecoder.decode(uri.substringAfter("dn=").substringBefore("&"), "UTF-8") else ""
                            }.getOrDefault("")
                            val task = DownloadTask(
                                id = id,
                                type = type,
                                name = decodedName.ifBlank { "download_${id.take(6)}" },
                                sourceUri = uri,
                                saveDir = downloadDir.ifBlank { defaultSaveDir() },
                                status = if (startNow) TaskStatus.DOWNLOADING else TaskStatus.PAUSED,
                                segmentCount = segs,
                                downloadLimitKBps = limit,
                                seeding = SeedingConfig(seed, settings.seeding.defaultSeedRatioLimit, settings.seeding.defaultSeedTimeLimitMinutes, settings.seeding.globalUploadLimitKBps)
                            )
                            lifecycleScope.launch {
                                c.taskRepository.save(task)
                                if (startNow) {
                                    startEngineFor(task)
                                    runCatching { startForegroundService(Intent(this@MainActivity, DownloadForegroundService::class.java)) }
                                }
                            }
                            incomingUri = ""
                            showAdd = false
                        },
                        { incomingUri = ""; showAdd = false }
                    )
                    fileTask?.let { t ->
                        FileSelectionSheet(
                            taskName = t.name,
                            files = fileEntries,
                            onRefresh = {
                                lifecycleScope.launch(Dispatchers.IO) {
                                    val impl = c.btEngine as? LibtorrentEngineImpl
                                    fileEntries = impl?.getTaskFiles(t.id) ?: emptyList()
                                }
                            },
                            onApply = { selected ->
                                lifecycleScope.launch(Dispatchers.IO) {
                                    val impl = c.btEngine as? LibtorrentEngineImpl
                                    impl?.setFilePriorities(t.id, selected)
                                }
                                fileTask = null
                            },
                            onDismiss = { fileTask = null }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        parseIntent(intent)
    }

    private fun parseIntent(i: Intent?) {
        val raw = when (i?.action) {
            Intent.ACTION_VIEW -> i.dataString
            Intent.ACTION_SEND -> i.getStringExtra(Intent.EXTRA_TEXT)
            else -> null
        }
        if (!raw.isNullOrBlank()) incomingUri = raw.trim()
    }
}
