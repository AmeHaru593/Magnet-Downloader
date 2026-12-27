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
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SecTitle(Icons.Default.Palette, "Theme")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val themes = listOf(
                Triple(AppThemeMode.MINIMAL_BLACK, Icons.Default.DarkMode, stringResource(I18nR.string.theme_black)),
                Triple(AppThemeMode.MINIMAL_WHITE, Icons.Default.LightMode, stringResource(I18nR.string.theme_white)),
                Triple(AppThemeMode.GENTLE, Icons.Default.Favorite, stringResource(I18nR.string.theme_gentle)),
                Triple(AppThemeMode.SAKURA_CREAM, Icons.Default.LocalFlorist, "櫻花奶霜"),
                Triple(AppThemeMode.LAVENDER_MIST, Icons.Default.AutoAwesome, "薰衣草霧"),
                Triple(AppThemeMode.MINT_SODA, Icons.Default.Eco, "海鹽薄荷"),
                Triple(AppThemeMode.PEACH_TEA, Icons.Default.WbSunny, "蜜桃烏龍"),
                Triple(AppThemeMode.SYSTEM, Icons.Default.BrightnessAuto, stringResource(I18nR.string.theme_system))
            )
            themes.forEach { (m, ic, lb) ->
                FilterChip(
                    selected = settings.themeMode == m,
                    onClick = { onThemeChange(m) },
                    label = { Text(lb, maxLines = 1) },
                    leadingIcon = { Icon(ic, null, Modifier.size(18.dp)) }
                )
            }
        }
        HorizontalDivider()
        SecTitle(Icons.Default.Language, stringResource(I18nR.string.language))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AppLanguage.entries.forEach { l ->
                FilterChip(
                    selected = settings.language == l,
                    onClick = { onLanguageChange(l) },
                    label = { Text(if (l == AppLanguage.SYSTEM) stringResource(I18nR.string.theme_system) else l.nativeName, maxLines = 1) }
                )
            }
        }
        HorizontalDivider()
        SecTitle(Icons.Default.Notifications, stringResource(I18nR.string.sound_title))
        SwRow(stringResource(I18nR.string.sound_title), settings.sound.masterEnabled) { onSoundUpdate { s -> s.copy(masterEnabled = it) } }
        SwRow(stringResource(I18nR.string.sound_mute), settings.sound.muteMode) { onSoundUpdate { s -> s.copy(muteMode = it) } }
        SwRow(stringResource(I18nR.string.sound_dnd), settings.sound.dndEnabled) { onSoundUpdate { s -> s.copy(dndEnabled = it) } }
        OutlinedButton(onPickCustomSound) {
            Icon(Icons.Default.MusicNote, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Custom Sound (SAF)")
        }
        HorizontalDivider()
        SecTitle(Icons.Default.Upload, stringResource(I18nR.string.global_seeding))
        SwRow(stringResource(I18nR.string.global_seeding), settings.seeding.seedGlobalEnabled, onGlobalSeedToggle)
        HorizontalDivider()
        OutlinedButton(onRequestBatteryWhitelist, Modifier.fillMaxWidth()) {
            Icon(Icons.Default.BatteryChargingFull, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(stringResource(I18nR.string.battery_opt_title))
        }
    }
}

@Composable private fun SecTitle(ic: ImageVector, t: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(ic, null, tint = MaterialTheme.colorScheme.primary); Text(t, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable private fun SwRow(t: String, c: Boolean, cb: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(t, Modifier.weight(1f)); Switch(c, cb)
    }
}
