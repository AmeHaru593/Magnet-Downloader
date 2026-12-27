package com.opentorrent.sound
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import com.opentorrent.model.SoundPreset
import com.opentorrent.model.SoundSettings

class SoundNotificationManager(context: Context) {
    private val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    companion object {
        const val CHANNEL_SILENT = "otd_events_silent"
        const val CHANNEL_SOUND = "otd_events_sound"
        const val CHANNEL_FOREGROUND = "otd_fg_service"
    }
    fun syncChannels(settings: SoundSettings) {
        nm.createNotificationChannel(NotificationChannel(CHANNEL_FOREGROUND, "Downloads Progress", NotificationManager.IMPORTANCE_LOW).apply { setSound(null, null) })
        nm.createNotificationChannel(NotificationChannel(CHANNEL_SILENT, "Download Events (Silent)", NotificationManager.IMPORTANCE_DEFAULT).apply { setSound(null, null) })
        val uri = if (!settings.masterEnabled || settings.muteMode) null else if (settings.preset == SoundPreset.CUSTOM) settings.customSoundUri?.let(Uri::parse) else RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        nm.createNotificationChannel(NotificationChannel(CHANNEL_SOUND, "Download Events", NotificationManager.IMPORTANCE_DEFAULT).apply {
            setSound(uri, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).build())
        })
    }
}