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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gathin.phonehome.data.AppInfo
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
    var showCityDialog by remember { mutableStateOf(false) }
    var showHiddenDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    var backupMessage by remember { mutableStateOf<String?>(null) }
    val createBackup = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val saved = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(onExport().toByteArray(Charsets.UTF_8))
                } != null
            }.getOrDefault(false)
            backupMessage = if (saved) "Настройки сохранены" else "Не удалось сохранить"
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
                text == null -> "Не удалось прочитать файл"
                onRestore(text) -> "Настройки восстановлены"
                else -> "Файл не распознан"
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
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Назад")
                }
                Text(
                    text = "Настройки",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            LazyColumn(modifier = Modifier.weight(1f)) {
                item { SectionTitle("ТЕМА") }
                items(ThemeMode.entries.toList()) { mode ->
                    SettingsRow(
                        title = themeLabel(mode),
                        selected = settings.themeMode == mode,
                        onClick = { onTheme(mode) }
                    )
                }
                item { SectionTitle("СЕТКА") }
                items(listOf(4, 5)) { columns ->
                    SettingsRow(
                        title = "$columns колонки",
                        selected = settings.gridColumns == columns || (settings.gridColumns == 0 && columns == 4),
                        onClick = { onColumns(columns) }
                    )
                }
                item { SectionTitle("РЯДЫ ИЗБРАННОГО") }
                items(listOf(2, 3, 4, 5, 6)) { rows ->
                    SettingsRow(
                        title = "$rows " + (if (rows <= 4) "ряда" else "рядов") + " (4×" + rows + ")",
                        selected = settings.favoriteRows == rows,
                        onClick = { onRows(rows) }
                    )
                }
                item { SectionTitle("РЕЖИМ ДЛЯ ПОЖИЛЫХ") }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clickable(onClick = onOpenSeniorSettings),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Крупный интерфейс и защита",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (settings.senior.enabled) "Включён" else "Открыть",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                item { SectionTitle("ОБОИ") }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clickable(onClick = onOpenWallpapers),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Галерея Wallhaven",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Открыть",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (settings.wallpaperPath != null) {
                    item {
                        TextButton(onClick = onClearWallpaper) { Text("Убрать обои") }
                    }
                }
                item { SectionTitle("ОФОРМЛЕНИЕ") }
                item {
                    SwitchRow(
                        title = "Сезонный фон",
                        checked = settings.seasonalBackdrop,
                        onCheckedChange = onSeasonal
                    )
                }
                item {
                    SwitchRow(
                        title = "Эффект стекла",
                        checked = settings.glassEffect,
                        onCheckedChange = onGlass
                    )
                }
                item { SectionTitle("СЕЗОН") }
                items(Season.entries.toList()) { season ->
                    SettingsRow(
                        title = season.title,
                        selected = settings.seasonChoice == season.key,
                        onClick = { onSeason(season.key) }
                    )
                }
                item { SectionTitle("ПОГОДА") }
                item {
                    SwitchRow(
                        title = "Показывать погоду",
                        checked = settings.weatherEnabled,
                        onCheckedChange = onWeather
                    )
                }
                item {
                    SettingsRow(
                        title = "Город: " + settings.weatherCity,
                        selected = false,
                        onClick = { showCityDialog = true }
                    )
                }
                item { SectionTitle("ПРИЛОЖЕНИЯ") }
                item {
                    SwitchRow(
                        title = "Скрывать подписи",
                        checked = settings.hideLabels,
                        onCheckedChange = onHideLabels
                    )
                }
                item {
                    SettingsRow(
                        title = "Скрытые приложения: " + settings.hiddenPackages.size,
                        selected = false,
                        onClick = { showHiddenDialog = true }
                    )
                }
                item { SectionTitle("ДОК") }
                item {
                    DockEditor(
                        dock = settings.dockPackages,
                        apps = apps,
                        onDock = onDock
                    )
                }
                item { SectionTitle("РЕЗЕРВНАЯ КОПИЯ") }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(
                            onClick = { createBackup.launch("launcher-settings.json") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Сохранить")
                        }
                        TextButton(
                            onClick = { openBackup.launch(arrayOf("application/json", "text/plain")) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Восстановить")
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
                item { SectionTitle("ИЗБРАННОЕ") }
                item {
                    Text(
                        text = "Удерживайте приложение в меню «Все приложения», чтобы закрепить или убрать его с главного экрана.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
                item {
                    TextButton(onClick = onClearFavorites) {
                        Text("Очистить избранное")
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
        title = { Text("Скрытые приложения") },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                item {
                    Text(
                        text = "Скрытые приложения не показываются на главном экране и в меню.",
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
            TextButton(onClick = onDismiss) { Text("Готово") }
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
        title = { Text("Город для погоды") },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                singleLine = true,
                placeholder = { Text("Например, Пенза") },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(value.trim()) }) { Text("Сохранить") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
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
            .clickable(onClick = onClick),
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
                contentDescription = null,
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
        text = "Четыре приложения для нижней панели",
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
                    text = app?.label ?: "Выбрать",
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
            title = { Text("Приложение для дока") },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                    item {
                        TextButton(
                            onClick = {
                                val updated = dock.toMutableList()
                                if (index < updated.size) updated.removeAt(index)
                                onDock(updated)
                                pickIndex = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Убрать из дока")
                        }
                    }
                    items(apps, key = { it.key }) { app ->
                        TextButton(
                            onClick = {
                                val updated = dock.toMutableList()
                                while (updated.size <= index) updated.add("")
                                updated[index] = app.packageName
                                onDock(updated.filter { it.isNotBlank() }.distinct().take(4))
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
                TextButton(onClick = { pickIndex = null }) { Text("Отмена") }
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
            .height(52.dp),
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

private fun themeLabel(mode: ThemeMode): String = when (mode) {
    ThemeMode.SYSTEM -> "Системная"
    ThemeMode.DARK -> "Тёмная"
    ThemeMode.LIGHT -> "Светлая"
    ThemeMode.AMOLED -> "AMOLED (чёрная)"
}
