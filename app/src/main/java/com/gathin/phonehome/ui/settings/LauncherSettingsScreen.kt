package com.gathin.phonehome.ui.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gathin.phonehome.R
import com.gathin.phonehome.data.AppInfo
import com.gathin.phonehome.data.model.HomeMode
import com.gathin.phonehome.data.model.LauncherSettings
import com.gathin.phonehome.data.model.ThemeMode
import com.gathin.phonehome.ui.season.Season

@Composable
fun LauncherSettingsScreen(
    settings: LauncherSettings,
    apps: List<AppInfo>,
    onBack: () -> Unit,
    onTheme: (ThemeMode) -> Unit,
    onColumns: (Int) -> Unit,
    onRows: (Int) -> Unit,
    onHomeMode: (HomeMode) -> Unit,
    onHomePages: (Int) -> Unit,
    onEffects: (Boolean) -> Unit,
    onLightMode: (Boolean) -> Unit,
    onDock: (List<String>) -> Unit,
    onClearFavorites: () -> Unit,
    onSeasonal: (Boolean) -> Unit,
    onSeason: (String) -> Unit,
    onGlass: (Boolean) -> Unit,
    onWeather: (Boolean) -> Unit,
    onWeatherCity: (String) -> Unit,
    onHideLabels: (Boolean) -> Unit,
    onToggleHidden: (AppInfo) -> Unit,
    onExport: () -> String,
    onRestore: (String) -> Boolean,
    onOpenWallpapers: () -> Unit,
    onClearWallpaper: () -> Unit,
    onOpenSeniorSettings: () -> Unit
) {
    BackHandler(onBack = onBack)
    var showCityDialog by remember { mutableStateOf(false) }
    var showHiddenDialog by remember { mutableStateOf(false) }
    var confirmClearFavorites by remember { mutableStateOf(false) }
    var confirmClearWallpaper by remember { mutableStateOf(false) }
    val context = LocalContext.current
    var backupMessage by remember { mutableStateOf<String?>(null) }
    val backupSavedMessage = stringResource(R.string.settings_backup_saved)
    val backupSaveFailedMessage = stringResource(R.string.settings_backup_save_failed)
    val backupReadFailedMessage = stringResource(R.string.settings_backup_read_failed)
    val backupRestoredMessage = stringResource(R.string.settings_backup_restored)
    val backupCorruptMessage = stringResource(R.string.settings_backup_file_corrupt)
    val createBackup = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val saved = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(onExport().toByteArray(Charsets.UTF_8))
                } != null
            }.getOrDefault(false)
            backupMessage = if (saved) backupSavedMessage else backupSaveFailedMessage
        }
    }
    val openBackup = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            backupMessage = when {
                text == null -> backupReadFailedMessage
                runCatching { onRestore(text) }.getOrDefault(false) -> backupRestoredMessage
                else -> backupCorruptMessage
            }
        }
    }
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.settings_back))
                }
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            LazyColumn(modifier = Modifier.weight(1f)) {
                item { SectionTitle(stringResource(R.string.settings_section_theme)) }
                items(ThemeMode.entries.toList()) { mode ->
                    SettingsRow(
                        title = themeLabel(mode),
                        selected = settings.themeMode == mode,
                        onClick = { onTheme(mode) }
                    )
                }
                item { SectionTitle(stringResource(R.string.settings_section_grid)) }
                items(listOf(4, 5)) { columns ->
                    SettingsRow(
                        title = stringResource(R.string.settings_columns_count, columns),
                        selected = settings.gridColumns == columns || (settings.gridColumns == 0 && columns == 4),
                        onClick = { onColumns(columns) }
                    )
                }
                item { SectionTitle(stringResource(R.string.settings_section_home)) }
                items(listOf(HomeMode.ALL_APPS, HomeMode.DRAWER)) { mode ->
                    SettingsRow(
                        title = stringResource(
                            if (mode == HomeMode.ALL_APPS) R.string.home_mode_all_title else R.string.home_mode_drawer_title
                        ),
                        selected = settings.homeMode == mode,
                        onClick = { onHomeMode(mode) }
                    )
                }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.settings_home_pages, settings.homePages),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = { onHomePages(settings.homePages - 1) },
                            enabled = settings.homePages > 1
                        ) { Text("−") }
                        TextButton(
                            onClick = { onHomePages(settings.homePages + 1) },
                            enabled = settings.homePages < 6
                        ) { Text("+") }
                    }
                }
                item { SectionTitle(stringResource(R.string.settings_section_senior)) }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clickable(onClick = onOpenSeniorSettings),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.settings_senior_summary),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (settings.senior.enabled) stringResource(R.string.settings_senior_enabled) else stringResource(R.string.settings_open),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                item { SectionTitle(stringResource(R.string.settings_section_wallpapers)) }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clickable(onClick = onOpenWallpapers),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.settings_wallhaven_gallery),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = stringResource(R.string.settings_open),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (settings.wallpaperPath != null) {
                    item {
                        TextButton(onClick = { confirmClearWallpaper = true }) { Text(stringResource(R.string.settings_remove_wallpaper)) }
                    }
                }
                item { SectionTitle(stringResource(R.string.settings_section_appearance)) }
                item {
                    SwitchRow(
                        title = stringResource(R.string.settings_seasonal_backdrop),
                        checked = settings.seasonalBackdrop,
                        onCheckedChange = onSeasonal
                    )
                }
                item {
                    SwitchRow(
                        title = stringResource(R.string.settings_glass_effect),
                        checked = settings.glassEffect,
                        onCheckedChange = onGlass
                    )
                }
                item {
                    SwitchRow(
                        title = stringResource(R.string.settings_effects),
                        checked = settings.effectsEnabled,
                        onCheckedChange = onEffects
                    )
                }
                item {
                    SwitchRow(
                        title = stringResource(R.string.settings_light_mode),
                        checked = settings.lightMode,
                        onCheckedChange = onLightMode
                    )
                }
                item {
                    Text(
                        text = stringResource(R.string.settings_light_mode_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 8.dp)
                    )
                }
                item { SectionTitle(stringResource(R.string.settings_section_season)) }
                items(Season.entries.toList()) { season ->
                    SettingsRow(
                        title = stringResource(season.titleRes),
                        selected = settings.seasonChoice == season.key,
                        onClick = { onSeason(season.key) }
                    )
                }
                item { SectionTitle(stringResource(R.string.settings_section_weather)) }
                item {
                    SwitchRow(
                        title = stringResource(R.string.settings_show_weather),
                        checked = settings.weatherEnabled,
                        onCheckedChange = onWeather
                    )
                }
                item {
                    SettingsRow(
                        title = stringResource(R.string.settings_city, settings.weatherCity),
                        selected = false,
                        onClick = { showCityDialog = true }
                    )
                }
                item { SectionTitle(stringResource(R.string.settings_section_apps)) }
                item {
                    SwitchRow(
                        title = stringResource(R.string.settings_hide_labels),
                        checked = settings.hideLabels,
                        onCheckedChange = onHideLabels
                    )
                }
                item {
                    SettingsRow(
                        title = stringResource(R.string.settings_hidden_apps_count, settings.hiddenPackages.size),
                        selected = false,
                        onClick = { showHiddenDialog = true }
                    )
                }
                item { SectionTitle(stringResource(R.string.settings_section_dock)) }
                item {
                    DockEditor(
                        dock = settings.dockPackages,
                        apps = apps,
                        onDock = onDock
                    )
                }
                item { SectionTitle(stringResource(R.string.settings_section_backup)) }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(
                            onClick = { createBackup.launch("launcher-settings.json") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.settings_save))
                        }
                        TextButton(
                            onClick = {
                                backupMessage = null
                                openBackup.launch(arrayOf("application/json", "text/plain"))
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.settings_restore))
                        }
                    }
                }
                backupMessage?.let { message ->
                    item {
                        Text(
                            text = message,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                }
                item { SectionTitle(stringResource(R.string.settings_section_favorites)) }
                item {
                    Text(
                        text = stringResource(R.string.settings_favorites_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
                item {
                    TextButton(onClick = { confirmClearFavorites = true }) {
                        Text(stringResource(R.string.settings_clear_favorites))
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
    if (showCityDialog) {
        WeatherCityDialog(
            initial = settings.weatherCity,
            onDismiss = { showCityDialog = false },
            onSave = { city ->
                onWeatherCity(city)
                showCityDialog = false
            }
        )
    }
    if (showHiddenDialog) {
        HiddenAppsDialog(
            apps = apps,
            hidden = settings.hiddenPackages,
            onToggle = onToggleHidden,
            onDismiss = { showHiddenDialog = false }
        )
    }
    if (confirmClearFavorites) {
        AlertDialog(
            onDismissRequest = { confirmClearFavorites = false },
            title = { Text(stringResource(R.string.settings_clear_favorites_confirm)) },
            text = { Text(stringResource(R.string.settings_clear_favorites_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmClearFavorites = false
                        onClearFavorites()
                    }
                ) { Text(stringResource(R.string.settings_clear)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearFavorites = false }) { Text(stringResource(R.string.settings_cancel)) }
            }
        )
    }
    if (confirmClearWallpaper) {
        AlertDialog(
            onDismissRequest = { confirmClearWallpaper = false },
            title = { Text(stringResource(R.string.settings_remove_wallpaper_confirm)) },
            text = { Text(stringResource(R.string.settings_remove_wallpaper_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmClearWallpaper = false
                        onClearWallpaper()
                    }
                ) { Text(stringResource(R.string.settings_remove)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearWallpaper = false }) { Text(stringResource(R.string.settings_cancel)) }
            }
        )
    }
}

@Composable
private fun HiddenAppsDialog(
    apps: List<AppInfo>,
    hidden: Set<String>,
    onToggle: (AppInfo) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_hidden_apps_title)) },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                item {
                    Text(
                        text = stringResource(R.string.settings_hidden_apps_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                items(apps, key = { it.key }) { app ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = app.packageName in hidden,
                            onCheckedChange = { onToggle(app) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.settings_done)) }
        }
    )
}

@Composable
private fun WeatherCityDialog(
    initial: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var value by remember(initial) { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_weather_city_title)) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it.take(64) },
                singleLine = true,
                placeholder = { Text(stringResource(R.string.settings_weather_city_placeholder)) },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(value.trim()) }, enabled = value.isNotBlank()) { Text(stringResource(R.string.settings_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.settings_cancel)) }
        }
    )
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 20.dp, bottom = 4.dp)
    )
}

@Composable
private fun SettingsRow(title: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clickable(onClick = onClick)
            .semantics { this.selected = selected },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Icon(
                Icons.Outlined.Check,
                contentDescription = stringResource(R.string.settings_selected),
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun DockEditor(
    dock: List<String>,
    apps: List<AppInfo>,
    onDock: (List<String>) -> Unit
) {
    var pickIndex by remember { mutableStateOf<Int?>(null) }
    Text(
        text = stringResource(R.string.settings_dock_hint),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 8.dp)
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        repeat(4) { index ->
            val pkg = dock.getOrNull(index)
            val app = apps.firstOrNull { it.packageName == pkg }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { pickIndex = index }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (app != null) {
                    Image(
                        bitmap = app.icon,
                        contentDescription = app.label,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null)
                    }
                }
                Text(
                    text = app?.label ?: stringResource(R.string.settings_choose),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
    val index = pickIndex
    if (index != null) {
        AlertDialog(
            onDismissRequest = { pickIndex = null },
            title = { Text(stringResource(R.string.settings_dock_pick_title)) },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                    item {
                        TextButton(
                            onClick = {
                                val current = dock.filter { it.isNotBlank() }.toMutableList()
                                if (index < current.size) current.removeAt(index)
                                onDock(current)
                                pickIndex = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.settings_dock_remove))
                        }
                    }
                    items(apps, key = { it.key }) { app ->
                        TextButton(
                            onClick = {
                                val current = dock.filter { it.isNotBlank() }.toMutableList()
                                while (current.size < 4) current.add("")
                                val existing = current.indexOf(app.packageName)
                                if (existing >= 0) {
                                    val tmp = current[index]
                                    current[index] = app.packageName
                                    current[existing] = tmp
                                } else {
                                    current[index] = app.packageName
                                }
                                onDock(current.filter { it.isNotBlank() })
                                pickIndex = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(app.label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pickIndex = null }) { Text(stringResource(R.string.settings_cancel)) }
            }
        )
    }
}

@Composable
private fun SwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun themeLabel(mode: ThemeMode): String = when (mode) {
    ThemeMode.SYSTEM -> stringResource(R.string.settings_theme_system)
    ThemeMode.DARK -> stringResource(R.string.settings_theme_dark)
    ThemeMode.LIGHT -> stringResource(R.string.settings_theme_light)
    ThemeMode.AMOLED -> stringResource(R.string.settings_theme_amoled)
}
