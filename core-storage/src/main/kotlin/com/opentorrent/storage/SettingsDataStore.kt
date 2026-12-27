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
        val SEED_GLOBAL = booleanPreferencesKey("seed_global_enabled")
        val SEED_RATIO = doublePreferencesKey("seed_ratio_limit")
        val SEED_TIME = intPreferencesKey("seed_time_limit_min")
        val UL_LIMIT = intPreferencesKey("global_ul_limit_kbps")
        val SND_MASTER = booleanPreferencesKey("snd_master")
        val SND_MUTE = booleanPreferencesKey("snd_mute")
        val SND_TASK = booleanPreferencesKey("snd_task_done")
        val SND_ALL = booleanPreferencesKey("snd_all_done")
        val SND_SEED = booleanPreferencesKey("snd_seed_stop")
        val SND_ERR = booleanPreferencesKey("snd_error")
        val SND_PRESET = stringPreferencesKey("snd_preset")
        val SND_URI = stringPreferencesKey("snd_custom_uri")
        val SND_DND = booleanPreferencesKey("snd_dnd_enabled")
    }
    val settings: Flow<AppSettings> = context.dataStore.data.map { p ->
        AppSettings(
            disclaimerAccepted = p[Keys.DISCLAIMER] ?: false,
            themeMode = runCatching { AppThemeMode.valueOf(p[Keys.THEME] ?: "") }.getOrDefault(AppThemeMode.MINIMAL_BLACK),
            language = runCatching { AppLanguage.valueOf(p[Keys.LANG] ?: "") }.getOrDefault(AppLanguage.SYSTEM),
            seeding = GlobalSeedingSettings(p[Keys.SEED_GLOBAL] ?: false, p[Keys.SEED_RATIO] ?: 1.0, p[Keys.SEED_TIME] ?: 60, p[Keys.UL_LIMIT] ?: 512),
            sound = SoundSettings(
                masterEnabled = p[Keys.SND_MASTER] ?: false, muteMode = p[Keys.SND_MUTE] ?: false,
                onTaskComplete = p[Keys.SND_TASK] ?: true, onAllComplete = p[Keys.SND_ALL] ?: true,
                onSeedStopped = p[Keys.SND_SEED] ?: false, onError = p[Keys.SND_ERR] ?: false,
                preset = runCatching { SoundPreset.valueOf(p[Keys.SND_PRESET] ?: "") }.getOrDefault(SoundPreset.SOFT_CHIME_1),
                customSoundUri = p[Keys.SND_URI], dndEnabled = p[Keys.SND_DND] ?: false
            )
        )
    }
    suspend fun acceptDisclaimer() = context.dataStore.edit { it[Keys.DISCLAIMER] = true }
    suspend fun setTheme(mode: AppThemeMode) = context.dataStore.edit { it[Keys.THEME] = mode.name }
    suspend fun setLanguage(lang: AppLanguage) = context.dataStore.edit { it[Keys.LANG] = lang.name }
    suspend fun updateSeeding(transform: (GlobalSeedingSettings) -> GlobalSeedingSettings) {
        context.dataStore.edit { p ->
            val n = transform(GlobalSeedingSettings(p[Keys.SEED_GLOBAL] ?: false, p[Keys.SEED_RATIO] ?: 1.0, p[Keys.SEED_TIME] ?: 60, p[Keys.UL_LIMIT] ?: 512))
            p[Keys.SEED_GLOBAL] = n.seedGlobalEnabled; p[Keys.SEED_RATIO] = n.defaultSeedRatioLimit; p[Keys.SEED_TIME] = n.defaultSeedTimeLimitMinutes; p[Keys.UL_LIMIT] = n.globalUploadLimitKBps
        }
    }
    suspend fun updateSound(transform: (SoundSettings) -> SoundSettings) {
        context.dataStore.edit { p ->
            val n = transform(SoundSettings(masterEnabled = p[Keys.SND_MASTER] ?: false, muteMode = p[Keys.SND_MUTE] ?: false, onTaskComplete = p[Keys.SND_TASK] ?: true, onAllComplete = p[Keys.SND_ALL] ?: true, onSeedStopped = p[Keys.SND_SEED] ?: false, onError = p[Keys.SND_ERR] ?: false, preset = runCatching { SoundPreset.valueOf(p[Keys.SND_PRESET] ?: "") }.getOrDefault(SoundPreset.SOFT_CHIME_1), customSoundUri = p[Keys.SND_URI], dndEnabled = p[Keys.SND_DND] ?: false))
            p[Keys.SND_MASTER] = n.masterEnabled; p[Keys.SND_MUTE] = n.muteMode; p[Keys.SND_TASK] = n.onTaskComplete; p[Keys.SND_ALL] = n.onAllComplete; p[Keys.SND_SEED] = n.onSeedStopped; p[Keys.SND_ERR] = n.onError; p[Keys.SND_PRESET] = n.preset.name; p[Keys.SND_DND] = n.dndEnabled
            val uri = n.customSoundUri
if (uri != null) p[Keys.SND_URI] = uri else p.remove(Keys.SND_URI)
        }
    }
}
