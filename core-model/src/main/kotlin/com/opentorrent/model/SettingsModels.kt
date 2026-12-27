package com.opentorrent.model

enum class AppThemeMode {
    GENTLE,
    SAKURA_CREAM,
    LAVENDER_MIST,
    MINT_SODA,
    PEACH_TEA,
    MINIMAL_WHITE,
    MINIMAL_BLACK,
    SYSTEM
}

enum class AppLanguage(val tag: String, val nativeName: String) {
    SYSTEM("", "System"),
    EN("en", "English"),
    ZH_CN("zh-CN", "简体中文"),
    ZH_TW("zh-TW", "繁體中文"),
    KO("ko", "한국어"),
    JA("ja", "日本語")
}

enum class SoundPreset { SYSTEM_DEFAULT, SOFT_CHIME_1, SOFT_CHIME_2, SOFT_CHIME_3, CUSTOM }

data class GlobalSeedingSettings(
    val seedGlobalEnabled: Boolean = false,
    val defaultSeedRatioLimit: Double = 1.0,
    val defaultSeedTimeLimitMinutes: Int = 60,
    val globalUploadLimitKBps: Int = 512,
    val seedOnlyOnWifi: Boolean = true,
    val seedOnlyWhenCharging: Boolean = false
)

data class SoundSettings(
    val masterEnabled: Boolean = false,
    val muteMode: Boolean = false,
    val onTaskComplete: Boolean = true,
    val onAllComplete: Boolean = true,
    val onSeedStopped: Boolean = false,
    val onError: Boolean = false,
    val preset: SoundPreset = SoundPreset.SOFT_CHIME_1,
    val customSoundUri: String? = null,
    val followSystemVolume: Boolean = true,
    val volumePercent: Int = 65,
    val wifiOnlySound: Boolean = false,
    val dndEnabled: Boolean = false,
    val dndStartMinuteOfDay: Int = 23 * 60,
    val dndEndMinuteOfDay: Int = 7 * 60
)

data class AppSettings(
    val disclaimerAccepted: Boolean = false,
    val themeMode: AppThemeMode = AppThemeMode.MINIMAL_BLACK,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val downloadDirUri: String = "",
    val maxConcurrentTasks: Int = 3,
    val defaultSegmentCount: Int = 8,
    val globalDownloadLimitKBps: Int = 0,
    val wifiOnlyDownload: Boolean = false,
    val seeding: GlobalSeedingSettings = GlobalSeedingSettings(),
    val sound: SoundSettings = SoundSettings()
)
