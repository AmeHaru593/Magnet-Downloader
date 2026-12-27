package com.opentorrent.downloader
import android.app.Application
import android.content.Context
import com.opentorrent.engine.bt.BtDownloadEngine
import com.opentorrent.engine.bt.LibtorrentEngineImpl
import com.opentorrent.engine.http.HttpDownloadEngine
import com.opentorrent.service.NetworkStateMonitor
import com.opentorrent.service.SeedingManager
import com.opentorrent.sound.SoundNotificationManager
import com.opentorrent.storage.*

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
    lateinit var container: AppContainer; private set
    override fun onCreate() {
        super.onCreate(); container = AppContainer(this)
        container.networkMonitor.register(); container.btEngine.startSession()
    }
}