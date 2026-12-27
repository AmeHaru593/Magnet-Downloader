package com.opentorrent.service
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.*
import android.os.IBinder
import android.provider.Settings
import androidx.core.app.NotificationCompat
import com.opentorrent.sound.SoundNotificationManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

object ServiceActions { const val PAUSE_ALL = "com.opentorrent.action.PAUSE_ALL"; const val RESUME_ALL = "com.opentorrent.action.RESUME_ALL" }

class NetworkStateMonitor(context: Context) {
    private val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val _state = MutableStateFlow(true)
    val state = _state.asStateFlow()
    private val cb = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) { _state.value = true }
        override fun onLost(network: Network) { _state.value = false }
    }
    fun register() { runCatching { cm.registerDefaultNetworkCallback(cb) } }
}

object BatteryOptimizationHelper {
    fun createRequestIntent(context: Context): Intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
        data = Uri.parse("package:${context.packageName}"); addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}

class DownloadActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        context.startForegroundService(Intent(context, DownloadForegroundService::class.java).setAction(intent.action))
    }
}

class DownloadForegroundService : Service() {
    override fun onCreate() { super.onCreate(); show() }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int { show(); return START_STICKY }
    private fun show() {
        val pi = PendingIntent.getBroadcast(this, 1, Intent(this, DownloadActionReceiver::class.java).setAction(ServiceActions.PAUSE_ALL), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(this, SoundNotificationManager.CHANNEL_FOREGROUND)
            .setSmallIcon(android.R.drawable.stat_sys_download).setContentTitle("OpenTorrentDownloader")
            .setContentText("Background service active").setOngoing(true).addAction(0, "Pause All", pi).build()
        startForeground(1001, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
    }
    override fun onBind(intent: Intent?): IBinder? = null
}