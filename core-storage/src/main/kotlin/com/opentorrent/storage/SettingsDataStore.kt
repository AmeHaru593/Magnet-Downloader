package com.opentorrent.storage

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.opentorrent.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "opentorrent_settings")

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val DISCLAIMER = booleanPreferencesKey("disclaimer_accepted")
        val THEME = stringPreferencesKey("theme_mode")
        val LANG = stringPreferencesKey("language")
        val DIR = stringPreferencesKey("download_dir_uri")
        val MAX_CONC = intPreferencesKey("max_concurrent_tasks")
        val SEGS = intPreferencesKey("default_segments")
        val DL_LIMIT = intPreferencesKey("global_dl_limit_kbps")
        val WIFI_DL = booleanPreferencesKey("wifi_only_dl")
        val SEED_GLOBAL = booleanPreferencesKey("seed_global_enabled")
        val SEED_RATIO = doublePreferencesKey("seed_ratio_limit")
        val SEED_TIME = intPreferencesKey("seed_time_limit_min")
        val UL_LIMIT = intPreferencesKey("global_ul_limit_kbps")
        val SEED_WIFI = booleanPreferencesKey("seed_wifi_only")
        val SEED_CHG = booleanPreferencesKey("seed_charging_only")
        val SND_MASTER = booleanPreferencesKey("snd_master")
        val SND_MUTE = booleanPreferencesKey("snd_mute")
        val SND_TASK = booleanPreferencesKey("snd_task_done")
        val SND_ALL = booleanPreferencesKey("snd_all_done")
        val SND_SEED = booleanPreferencesKey("snd_seed_stop")
        val SND_ERR = booleanPreferencesKey("snd_error")
        val SND_PRESET = stringPreferencesKey("snd_preset")
        val SND_URI = stringPreferencesKey("snd_custom_uri")
        val SND_SYS_VOL = booleanPreferencesKey("snd_follow_sys_vol")
        val SND_VOL = intPreferencesKey("snd_vol_percent")
        val SND_WIFI = booleanPreferencesKey("snd_wifi_only")
        val SND_DND = booleanPreferencesKey("snd_dnd_enabled")
        val SND_DND_S = intPreferencesKey("snd_dnd_start_min")
        val SND_DND_E = intPreferencesKey("snd_dnd_end_min")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { p ->
        AppSettings(
            disclaimerAccepted = p[Keys.DISCLAIMER] ?: false,
            themeMode = runCatching { AppThemeMode.valueOf(p[Keys.THEME] ?: "") }.getOrDefault(AppThemeMode.MINIMAL_BLACK),
            language = runCatching { AppLanguage.valueOf(p[Keys.LANG] ?: "") }.getOrDefault(AppLanguage.SYSTEM),
            downloadDirUri = p[Keys.DIR] ?: "",
            maxConcurrentTasks = (p[Keys.MAX_CONC] ?: 3).coerceIn(1, 10),
            defaultSegmentCount = (p[Keys.SEGS] ?: 8).coerceIn(1, 32),
            globalDownloadLimitKBps = (p[Keys.DL_LIMIT] ?: 0).coerceAtLeast(0),
            wifiOnlyDownload = p[Keys.WIFI_DL] ?: false,
            seeding = GlobalSeedingSettings(
                seedGlobalEnabled = p[Keys.SEED_GLOBAL] ?: false,
                defaultSeedRatioLimit = p[Keys.SEED_RATIO] ?: 1.0,
                defaultSeedTimeLimitMinutes = p[Keys.SEED_TIME] ?: 60,
                globalUploadLimitKBps = p[Keys.UL_LIMIT] ?: 512,
                seedOnlyOnWifi = p[Keys.SEED_WIFI] ?: true,
                seedOnlyWhenCharging = p[Keys.SEED_CHG] ?: false
            ),
            sound = SoundSettings(
                masterEnabled = p[Keys.SND_MASTER] ?: false,
                muteMode = p[Keys.SND_MUTE] ?: false,
                onTaskComplete = p[Keys.SND_TASK] ?: true,
                onAllComplete = p[Keys.SND_ALL] ?: true,
                onSeedStopped = p[Keys.SND_SEED] ?: false,
                onError = p[Keys.SND_ERR] ?: false,
                preset = runCatching { SoundPreset.valueOf(p[Keys.SND_PRESET] ?: "") }.getOrDefault(SoundPreset.SOFT_CHIME_1),
                customSoundUri = p[Keys.SND_URI],
                followSystemVolume = p[Keys.SND_SYS_VOL] ?: true,
                volumePercent = (p[Keys.SND_VOL] ?: 65).coerceIn(0, 100),
                wifiOnlySound = p[Keys.SND_WIFI] ?: false,
                dndEnabled = p[Keys.SND_DND] ?: false,
                dndStartMinuteOfDay = p[Keys.SND_DND_S] ?: (23 * 60),
                dndEndMinuteOfDay = p[Keys.SND_DND_E] ?: (7 * 60)
            )
        )
    }

    suspend fun acceptDisclaimer() = context.dataStore.edit { it[Keys.DISCLAIMER] = true }
    suspend fun setTheme(mode: AppThemeMode) = context.dataStore.edit { it[Keys.THEME] = mode.name }
    suspend fun setLanguage(lang: AppLanguage) = context.dataStore.edit { it[Keys.LANG] = lang.name }
    suspend fun updateSeeding(transform: (GlobalSeedingSettings) -> GlobalSeedingSettings) {
        context.dataStore.edit { p ->
            val next = transform(GlobalSeedingSettings(
                seedGlobalEnabled = p[Keys.SEED_GLOBAL] ?: false,
                defaultSeedRatioLimit = p[Keys.SEED_RATIO] ?: 1.0,
                defaultSeedTimeLimitMinutes = p[Keys.SEED_TIME] ?: 60,
                globalUploadLimitKBps = p[Keys.UL_LIMIT] ?: 512,
                seedOnlyOnWifi = p[Keys.SEED_WIFI] ?: true,
                seedOnlyWhenCharging = p[Keys.SEED_CHG] ?: false
            ))
            p[Keys.SEED_GLOBAL] = next.seedGlobalEnabled
            p[Keys.SEED_RATIO] = next.defaultSeedRatioLimit
            p[Keys.SEED_TIME] = next.defaultSeedTimeLimitMinutes
            p[Keys.UL_LIMIT] = next.globalUploadLimitKBps
            p[Keys.SEED_WIFI] = next.seedOnlyOnWifi
            p[Keys.SEED_CHG] = next.seedOnlyWhenCharging
        }
    }
    suspend fun updateSound(transform: (SoundSettings) -> SoundSettings) {
        context.dataStore.edit { p ->
            val next = transform(SoundSettings(
                masterEnabled = p[Keys.SND_MASTER] ?: false,
                muteMode = p[Keys.SND_MUTE] ?: false,
                onTaskComplete = p[Keys.SND_TASK] ?: true,
                onAllComplete = p[Keys.SND_ALL] ?: true,
                onSeedStopped = p[Keys.SND_SEED] ?: false,
                onError = p[Keys.SND_ERR] ?: false,
                preset = runCatching { SoundPreset.valueOf(p[Keys.SND_PRESET] ?: "") }.getOrDefault(SoundPreset.SOFT_CHIME_1),
                customSoundUri = p[Keys.SND_URI],
                followSystemVolume = p[Keys.SND_SYS_VOL] ?: true,
                volumePercent = p[Keys.SND_VOL] ?: 65,
                wifiOnlySound = p[Keys.SND_WIFI] ?: false,
                dndEnabled = p[Keys.SND_DND] ?: false,
                dndStartMinuteOfDay = p[Keys.SND_DND_S] ?: (23 * 60),
                dndEndMinuteOfDay = p[Keys.SND_DND_E] ?: (7 * 60)
            ))
            p[Keys.SND_MASTER] = next.masterEnabled
            p[Keys.SND_MUTE] = next.muteMode
            p[Keys.SND_TASK] = next.onTaskComplete
            p[Keys.SND_ALL] = next.onAllComplete
            p[Keys.SND_SEED] = next.onSeedStopped
            p[Keys.SND_ERR] = next.onError
            p[Keys.SND_PRESET] = next.preset.name
            if (next.customSoundUri != null) p[Keys.SND_URI] = next.customSoundUri else p.remove(Keys.SND_URI)
            p[Keys.SND_SYS_VOL] = next.followSystemVolume
            p[Keys.SND_VOL] = next.volumePercent.coerceIn(0, 100)
            p[Keys.SND_WIFI] = next.wifiOnlySound
            p[Keys.SND_DND] = next.dndEnabled
            p[Keys.SND_DND_S] = next.dndStartMinuteOfDay
            p[Keys.SND_DND_E] = next.dndEndMinuteOfDay
        }
    }
}