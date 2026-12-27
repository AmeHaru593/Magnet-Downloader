package com.opentorrent.feature.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.opentorrent.i18n.R as I18nR
import com.opentorrent.model.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onThemeChange: (AppThemeMode) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onGlobalSeedToggle: (Boolean) -> Unit,
    onSoundUpdate: ((SoundSettings) -> SoundSettings) -> Unit,
    onRequestBatteryWhitelist: () -> Unit,
    onPickCustomSound: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 主題切換（直覺圖示 + 文字）
        SectionTitle(Icons.Default.Palette, "Theme")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val themes = listOf(
                Triple(AppThemeMode.MINIMAL_BLACK, Icons.Default.DarkMode, stringResource(I18nR.string.theme_black)),
                Triple(AppThemeMode.MINIMAL_WHITE, Icons.Default.LightMode, stringResource(I18nR.string.theme_white)),
                Triple(AppThemeMode.GENTLE, Icons.Default.Favorite, stringResource(I18nR.string.theme_gentle)),
                Triple(AppThemeMode.SYSTEM, Icons.Default.BrightnessAuto, stringResource(I18nR.string.theme_system))
            )
            themes.forEach { (mode, icon, label) ->
                FilterChip(
                    selected = settings.themeMode == mode,
                    onClick = { onThemeChange(mode) },
                    leadingIcon = { Icon(icon, null, Modifier.size(18.dp)) },
                    label = { Text(label) }
                )
            }
        }

        HorizontalDivider()
        // 語言切換（地球圖示 + 各語言原生名稱）
        SectionTitle(Icons.Default.Language, stringResource(I18nR.string.language))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AppLanguage.entries.forEach { lang ->
                FilterChip(
                    selected = settings.language == lang,
                    onClick = { onLanguageChange(lang) },
                    label = { Text(if (lang == AppLanguage.SYSTEM) stringResource(I18nR.string.theme_system) else lang.nativeName) }
                )
            }
        }

        HorizontalDivider()
        // 提示音（預設關閉）
        SectionTitle(Icons.Default.Notifications, stringResource(I18nR.string.sound_title))
        SettingSwitch(stringResource(I18nR.string.sound_title), settings.sound.masterEnabled) { onSoundUpdate { s -> s.copy(masterEnabled = it) } }
        SettingSwitch(stringResource(I18nR.string.sound_mute), settings.sound.muteMode) { onSoundUpdate { s -> s.copy(muteMode = it) } }
        SettingSwitch("Task Complete", settings.sound.onTaskComplete) { onSoundUpdate { s -> s.copy(onTaskComplete = it) } }
        SettingSwitch("All Complete", settings.sound.onAllComplete) { onSoundUpdate { s -> s.copy(onAllComplete = it) } }
        SettingSwitch("Seed Stopped", settings.sound.onSeedStopped) { onSoundUpdate { s -> s.copy(onSeedStopped = it) } }
        SettingSwitch("Error", settings.sound.onError) { onSoundUpdate { s -> s.copy(onError = it) } }
        SettingSwitch(stringResource(I18nR.string.sound_dnd), settings.sound.dndEnabled) { onSoundUpdate { s -> s.copy(dndEnabled = it) } }
        OutlinedButton(onClick = onPickCustomSound) {
            Icon(Icons.Default.MusicNote, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Custom Sound (SAF)")
        }

        HorizontalDivider()
        SectionTitle(Icons.Default.Upload, stringResource(I18nR.string.global_seeding))
        SettingSwitch(stringResource(I18nR.string.global_seeding), settings.seeding.seedGlobalEnabled, onGlobalSeedToggle)

        HorizontalDivider()
        OutlinedButton(onClick = onRequestBatteryWhitelist, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.BatteryChargingFull, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(I18nR.string.battery_opt_title))
        }
        Text("MIT License · Android 10+ · Phone & Tablet Ready", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SectionTitle(icon: ImageVector, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Text(title, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun SettingSwitch(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}