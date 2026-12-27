package com.opentorrent.downloader

import android.app.Application
import android.content.Context
import android.util.Log
import com.opentorrent.engine.bt.BtDownloadEngine
import com.opentorrent.engine.bt.LibtorrentEngineImpl
import com.opentorrent.engine.http.HttpDownloadEngine
import com.opentorrent.service.NetworkStateMonitor
import com.opentorrent.service.SeedingManager
import com.opentorrent.sound.SoundNotificationManager
import com.opentorrent.storage.AppDatabase
import com.opentorrent.storage.RoomTaskRepository
import com.opentorrent.storage.SettingsDataStore
import com.opentorrent.storage.TaskRepository

class AppContainer(context: Context) {
    val db = AppDatabase.build(context)
    val taskRepository: TaskRepository = RoomTaskRepository(db.taskDao(), db.segmentDao())
    val settingsStore = SettingsDataStore(context)
    val httpEngine = HttpDownloadEngine(taskRepository)
    val btEngine: BtDownloadEngine = LibtorrentEngineImpl()
    val soundManager = SoundNotificationManager(context)
    val networkMonitor = NetworkStateMonitor(context)
    val seedingManager = SeedingManager(taskRepository, settingsStore, btEngine)
}

class OpenTorrentApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // 移到背景執行緒並加上錯誤防護，避免卡住主執行緒造成啟動黑畫面
        Thread {
            runCatching { container.networkMonitor.register() }
                .onFailure { Log.e("OpenTorrentApp", "networkMonitor failed", it) }
            runCatching { container.btEngine.startSession() }
                .onFailure { Log.e("OpenTorrentApp", "btEngine failed", it) }
        }.start()
    }
}
