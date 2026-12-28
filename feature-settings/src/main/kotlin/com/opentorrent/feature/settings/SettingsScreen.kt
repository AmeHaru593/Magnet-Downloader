package com.opentorrent.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.opentorrent.i18n.R as I18nR
import com.opentorrent.model.*

private val SUPPORTED_LOCALES: List<Pair<String, String>> = listOf(
    "" to "SYSTEM",
    "en" to "English",
    "zh-CN" to "简体中文",
    "zh-TW" to "繁體中文",
    "ja" to "日本語",
    "ko" to "한국어",
    "vi" to "Tiếng Việt",
    "id" to "Bahasa Indonesia",
    "es" to "Español",
    "ar" to "العربية",
    "fr" to "Français",
    "ms" to "Bahasa Melayu",
    "my" to "မြန်မာ",
    "sw" to "Kiswahili",
    "pt" to "Português",
    "tl" to "Filipino / Tagalog"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onThemeChange: (AppThemeMode) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onGlobalSeedToggle: (Boolean) -> Unit,
    onSoundUpdate: ((SoundSettings) -> SoundSettings) -> Unit,
    onRequestBatteryWhitelist: () -> Unit,
    onPickCustomSound: () -> Unit,
    downloadDir: String = "",
    onPickDownloadDir: () -> Unit = {},
    selectedLocaleTag: String = "",
    onSelectLocaleTag: (String) -> Unit = {},
    autoCloseOnComplete: Boolean = false,
    onToggleAutoCloseOnComplete: (Boolean) -> Unit = {}
) {
    var showLangDialog by remember { mutableStateOf(false) }
    val systemLabel = stringResource(I18nR.string.theme_system)
    val currentLangLabel = SUPPORTED_LOCALES.firstOrNull { it.first == selectedLocaleTag }?.second
        ?.let { if (it == "SYSTEM") systemLabel else it }
        ?: systemLabel

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SecTitle(Icons.Default.Palette, stringResource(I18nR.string.theme_title))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val themes = listOf(
                Triple(AppThemeMode.MINIMAL_BLACK, Icons.Default.DarkMode, stringResource(I18nR.string.theme_black)),
                Triple(AppThemeMode.MINIMAL_WHITE, Icons.Default.LightMode, stringResource(I18nR.string.theme_white)),
                Triple(AppThemeMode.GENTLE, Icons.Default.Favorite, stringResource(I18nR.string.theme_gentle)),
                Triple(AppThemeMode.SAKURA_CREAM, Icons.Default.LocalFlorist, stringResource(I18nR.string.theme_sakura)),
                Triple(AppThemeMode.LAVENDER_MIST, Icons.Default.AutoAwesome, stringResource(I18nR.string.theme_lavender)),
                Triple(AppThemeMode.MINT_SODA, Icons.Default.Eco, stringResource(I18nR.string.theme_mint)),
                Triple(AppThemeMode.PEACH_TEA, Icons.Default.WbSunny, stringResource(I18nR.string.theme_peach)),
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
        OutlinedButton(onClick = { showLangDialog = true }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Translate, null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(currentLangLabel, modifier = Modifier.weight(1f))
            Icon(Icons.Default.ArrowDropDown, null)
        }
        HorizontalDivider()
        SecTitle(Icons.Default.Folder, stringResource(I18nR.string.download_location))
        if (downloadDir.isNotBlank()) {
            Text(downloadDir, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, softWrap = true)
        }
        OutlinedButton(onPickDownloadDir, Modifier.fillMaxWidth()) {
            Icon(Icons.Default.FolderOpen, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(I18nR.string.select_download_folder))
        }
        HorizontalDivider()
        SwRow(stringResource(I18nR.string.auto_close_on_complete), autoCloseOnComplete, onToggleAutoCloseOnComplete)
        HorizontalDivider()
        OutlinedButton(onRequestBatteryWhitelist, Modifier.fillMaxWidth()) {
            Icon(Icons.Default.BatteryChargingFull, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(I18nR.string.battery_opt_title))
        }
    }

    if (showLangDialog) {
        AlertDialog(
            onDismissRequest = { showLangDialog = false },
            title = { Text("${stringResource(I18nR.string.tab_settings)} · ${stringResource(I18nR.string.language)}") },
            text = {
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                    items(SUPPORTED_LOCALES, key = { it.first }) { (tag, name) ->
                        val label = if (name == "SYSTEM") systemLabel else name
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                onSelectLocaleTag(tag)
                                showLangDialog = false
                            }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedLocaleTag == tag,
                                onClick = {
                                    onSelectLocaleTag(tag)
                                    showLangDialog = false
                                }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLangDialog = false }) {
                    Text(stringResource(I18nR.string.cancel))
                }
            }
        )
    }
}

@Composable private fun SecTitle(ic: ImageVector, t: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(ic, null, tint = MaterialTheme.colorScheme.primary)
        Text(t, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable private fun SwRow(t: String, c: Boolean, cb: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(t, Modifier.weight(1f))
        Switch(c, cb)
    }
}
