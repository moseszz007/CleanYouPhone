@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.gathin.phonehome.ui.settings

import android.accessibilityservice.AccessibilityServiceInfo
import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import android.widget.Toast
import com.gathin.phonehome.ui.components.iconShapeFor
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.gathin.phonehome.R
import com.gathin.phonehome.ui.components.rememberWideWindow
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.material.icons.outlined.Search
import com.gathin.phonehome.access.LockAccessibilityService
import com.gathin.phonehome.data.AppInfo
import com.gathin.phonehome.data.model.DockRules
import com.gathin.phonehome.data.model.DrawerBlur
import com.gathin.phonehome.data.model.GestureActions
import com.gathin.phonehome.data.model.HomeMode
import com.gathin.phonehome.data.model.HomeWidgets
import com.gathin.phonehome.data.model.IconShapeOption
import com.gathin.phonehome.data.model.LabelColorModes
import com.gathin.phonehome.data.model.PageEffects
import com.gathin.phonehome.data.model.LauncherSettings
import com.gathin.phonehome.data.model.ThemeMode
import com.gathin.phonehome.data.model.UpdateUiState
import com.gathin.phonehome.data.model.WeatherCities
import com.gathin.phonehome.ui.components.AppIcon
import com.gathin.phonehome.ui.components.GlassDialog
import com.gathin.phonehome.ui.components.GlassSegmented
import com.gathin.phonehome.ui.components.GlassSwitch
import com.gathin.phonehome.ui.components.PinDialog
import com.gathin.phonehome.ui.season.Season
import com.gathin.phonehome.ui.components.rememberContentPadding

@Composable
fun LauncherSettingsScreen(
    settings: LauncherSettings,
    apps: List<AppInfo>,
    onBack: () -> Unit,
    onTheme: (ThemeMode) -> Unit,
    onColumns: (Int) -> Unit,
    onRows: (Int) -> Unit,
    onGridRows: (Int) -> Unit = {},
    onFolderColumns: (Int) -> Unit = {},
    onTwoFingerGestures: (Boolean) -> Unit = {},
    onLabelColorMode: (String) -> Unit = {},
    onPageEffect: (String) -> Unit = {},
    onAddNewApps: (Boolean) -> Unit = {},
    onAutoCompact: (Boolean) -> Unit = {},
    onRandomWallpaper: (Boolean) -> Unit = {},
    onHomeMode: (HomeMode) -> Unit,
    onHomePages: (Int) -> Unit,
    onPageIndicator: (Boolean) -> Unit = {},
    onShowRecentInDrawer: (Boolean) -> Unit = {},
    onShowFrequentInDrawer: (Boolean) -> Unit = {},
    onClearLaunchHistory: () -> Unit = {},
    onEffects: (Boolean) -> Unit,
    onLightMode: (Boolean) -> Unit,
    onIconSize: (Int) -> Unit,
    onIconShape: (String) -> Unit = {},
    onLabelSize: (Int) -> Unit,
    onNotificationDots: (Boolean) -> Unit,
    onSwipeUp: (String) -> Unit,
    onSwipeDown: (String) -> Unit,
    onDoubleTapLock: (Boolean) -> Unit,
    onLockDesktop: (Boolean) -> Unit,
    onHomeWidgets: (List<String>) -> Unit,
    onDock: (List<String>) -> Unit,
    onClearFavorites: () -> Unit,
    onSeasonal: (Boolean) -> Unit,
    onSeason: (String) -> Unit,
    onGlass: (Boolean) -> Unit,
    onDynamicColor: (Boolean) -> Unit = {},
    onThemedIcons: (Boolean) -> Unit = {},
    onEnsureDefaultHome: (Boolean) -> Unit = {},
    onDrawerBlur: (Int) -> Unit,
    onWeather: (Boolean) -> Unit,
    onWeatherCity: (String) -> Unit,
    onWeatherCities: (String, List<String>) -> Unit = { _, _ -> },
    onHideLabels: (Boolean) -> Unit,
    onTwoLineLabels: (Boolean) -> Unit,
    onAutoLabelColor: (Boolean) -> Unit,
    onToggleHidden: (AppInfo) -> Unit,
    onSetAppLockPin: (String) -> Unit,
    onClearAppLock: () -> Unit,
    onToggleLocked: (AppInfo) -> Unit,
    onExport: () -> String,
    onRestore: (String) -> Boolean,
    onRestoreAutoBackup: () -> Boolean = { false },
    onOpenWallpapers: () -> Unit,
    onClearWallpaper: () -> Unit,
    onOpenSeniorSettings: () -> Unit,
    onOpenOnboarding: () -> Unit = {},
    updateState: UpdateUiState = UpdateUiState.Idle,
    onCheckUpdates: () -> Unit = {},
    onAutoCheckUpdates: () -> Unit = {},
    active: Boolean = true
) {
    var openCategory by remember { mutableStateOf<String?>(null) }
    var pendingSection by remember { mutableStateOf<String?>(null) }
    val activeCategory = SETTINGS_CATEGORIES.firstOrNull { it.key == openCategory }
    val visibleSections = activeCategory?.sectionKeys ?: emptyList()
    BackHandler(enabled = active) {
        if (openCategory != null) openCategory = null else onBack()
    }
    val listState = rememberLazyListState()
    val sectionPositions = remember { mutableStateMapOf<String, Int>() }
    val settingsScope = rememberCoroutineScope()
    var showSectionSearch by remember { mutableStateOf(false) }
    LaunchedEffect(active) {
        // The screen stays composed offscreen between openings; start at the top every time
        // and quietly refresh the update status when the screen becomes visible.
        if (active) {
            openCategory = null
            pendingSection = null
            onAutoCheckUpdates()
            // Non-suspending: the list is not attached while the hub is shown; scrollToItem would hang here.
            listState.requestScrollToItem(0)
        }
    }
    LaunchedEffect(openCategory) {
        if (openCategory != null) listState.requestScrollToItem(0)
    }
    LaunchedEffect(openCategory, pendingSection) {
        val target = pendingSection ?: return@LaunchedEffect
        if (openCategory == null) return@LaunchedEffect
        repeat(10) {
            withFrameNanos { }
            val pos = sectionPositions[target]
            if (pos != null) {
                listState.scrollToItem(pos)
                pendingSection = null
                return@LaunchedEffect
            }
        }
    }
    var showCityDialog by remember { mutableStateOf(false) }
    var showWhatsNew by remember { mutableStateOf(false) }
    var showCitiesDialog by remember { mutableStateOf(false) }
    var showHiddenDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showLockedDialog by remember { mutableStateOf(false) }
    var confirmClearFavorites by remember { mutableStateOf(false) }
    var confirmClearWallpaper by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val diagnosticsTitle = stringResource(R.string.diagnostics_share_title)
    val appVersion = remember {
        runCatching {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionName?.substringBefore("-") ?: ""
        }.getOrDefault("")
    }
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
        val wideWindow = rememberWideWindow()
        val contentPadding = rememberContentPadding(if (wideWindow) 960 else 720, 20)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = contentPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { if (openCategory != null) openCategory = null else onBack() }) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.settings_back))
                }
                Text(
                    text = if (activeCategory != null) stringResource(activeCategory.titleRes) else stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { showSectionSearch = true }) {
                    Icon(Icons.Outlined.Search, contentDescription = stringResource(R.string.settings_search_hint))
                }
            }
            Row(modifier = Modifier.weight(1f)) {
                if (wideWindow && activeCategory != null) {
                    // Tablet / unfolded foldable: section rail on the left (Material adaptive pattern),
                    // the settings list keeps the rest of the width.
                    SettingsSectionNav(
                        modifier = Modifier
                            .width(216.dp)
                            .fillMaxHeight()
                            .padding(end = 12.dp),
                        sections = SETTINGS_SECTIONS.filter { it.key in visibleSections },
                        onSelect = { key ->
                            // animateScrollToItem can stop as soon as the target becomes visible (wide windows),
                            // so make sure the section header actually ends up at the top of the list.
                            val target = sectionPositions[key] ?: 0
                            settingsScope.launch {
                                listState.animateScrollToItem(target)
                                if (listState.firstVisibleItemIndex != target) {
                                    listState.scrollToItem(target)
                                }
                            }
                        }
                    )
                }
            if (activeCategory == null) {
                SettingsHub(
                    columns = if (wideWindow) 3 else 2,
                    onOpen = { key -> openCategory = key },
                    modifier = Modifier.weight(1f)
                )
            } else {
            LazyColumn(state = listState, modifier = Modifier.weight(1f)) {
                with(SettingsListScope(this, sectionPositions)) {
                if ("sec_theme" in visibleSections) {
                section("sec_theme") { SectionTitle(stringResource(R.string.settings_section_theme)) }
                item {
                    val modes = ThemeMode.entries
                    GlassSegmented(
                        options = modes.map { if (it == ThemeMode.AMOLED) "AMOLED" else themeLabel(it) },
                        selected = modes.indexOf(settings.themeMode).coerceAtLeast(0),
                        onSelect = { index -> onTheme(modes[index]) },
                        modifier = Modifier.padding(top = 4.dp, bottom = 6.dp)
                    )
                }
                }
                if ("sec_grid" in visibleSections) {
                section("sec_grid") { SectionTitle(stringResource(R.string.settings_section_grid)) }
                items(listOf(4, 5)) { columns ->
                    SettingsRow(
                        title = stringResource(R.string.settings_columns_count, columns),
                        selected = settings.gridColumns == columns || (settings.gridColumns == 0 && columns == 4),
                        onClick = { onColumns(columns) }
                    )
                }
                items(listOf(0, 4, 5, 6, 7)) { rows ->
                    SettingsRow(
                        title = if (rows == 0) stringResource(R.string.settings_rows_auto)
                        else stringResource(R.string.settings_rows_count, rows),
                        selected = settings.gridRows == rows,
                        onClick = { onGridRows(rows) }
                    )
                }
                items(listOf(85, 100, 115)) { size ->
                    SettingsRow(
                        title = stringResource(
                            when (size) {
                                85 -> R.string.settings_icon_size_small
                                115 -> R.string.settings_icon_size_large
                                else -> R.string.settings_icon_size_normal
                            }
                        ),
                        selected = settings.iconSize == size,
                        onClick = { onIconSize(size) }
                    )
                }
                items(listOf(90, 100, 115)) { size ->
                    SettingsRow(
                        title = stringResource(
                            when (size) {
                                90 -> R.string.settings_label_size_small
                                115 -> R.string.settings_label_size_large
                                else -> R.string.settings_label_size_normal
                            }
                        ),
                        selected = settings.labelSize == size,
                        onClick = { onLabelSize(size) }
                    )
                }
                items(IconShapeOption.ALL) { option ->
                    ShapeSettingsRow(
                        option = option,
                        selected = IconShapeOption.fromKey(settings.iconShape) == option,
                        onClick = { onIconShape(option.key) }
                    )
                }
                }
                if ("sec_home" in visibleSections) {
                section("sec_home") { SectionTitle(stringResource(R.string.settings_section_home)) }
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
                            .heightIn(min = 52.dp),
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
                item {
                    SwitchRow(
                        title = stringResource(R.string.settings_show_page_indicator),
                        checked = settings.showPageIndicator,
                        onCheckedChange = onPageIndicator
                    )
                }
                item {
                    Text(
                        text = stringResource(R.string.settings_page_effect),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 10.dp, bottom = 2.dp)
                    )
                }
                items(PageEffects.ALL) { effect ->
                    SettingsRow(
                        title = pageEffectLabel(effect),
                        selected = PageEffects.normalize(settings.pageEffect) == effect,
                        onClick = { onPageEffect(effect) }
                    )
                }
                item {
                    SwitchRow(
                        title = stringResource(R.string.settings_add_new_apps),
                        checked = settings.addNewAppsToHome,
                        onCheckedChange = onAddNewApps
                    )
                }
                item {
                    SwitchRow(
                        title = stringResource(R.string.settings_auto_compact_removal),
                        checked = settings.autoCompactAfterRemoval,
                        onCheckedChange = onAutoCompact
                    )
                }
                item {
                    SwitchRow(
                        title = stringResource(R.string.settings_drawer_recent),
                        checked = settings.showRecentInDrawer,
                        onCheckedChange = onShowRecentInDrawer
                    )
                }
                item {
                    SwitchRow(
                        title = stringResource(R.string.settings_drawer_frequent),
                        checked = settings.showFrequentInDrawer,
                        onCheckedChange = onShowFrequentInDrawer
                    )
                }
                item {
                    SettingsRow(
                        title = stringResource(R.string.settings_clear_launch_history),
                        selected = false,
                        onClick = onClearLaunchHistory
                    )
                }
                item {
                    SwitchRow(
                        title = stringResource(R.string.settings_lock_desktop),
                        checked = settings.lockDesktop,
                        onCheckedChange = onLockDesktop
                    )
                }
                item {
                    DefaultHomeAndImportRows(
                        ensureDefaultHome = settings.ensureDefaultHome,
                        onEnsureDefaultHome = onEnsureDefaultHome
                    )
                }
                }
                if ("sec_widgets" in visibleSections) {
                section("sec_widgets") { SectionTitle(stringResource(R.string.settings_section_widgets)) }
                items(HomeWidgets.ALL) { token ->
                    SettingsRow(
                        title = stringResource(
                            when (token) {
                                HomeWidgets.CLOCK_TILE -> R.string.widget_clock_tile
                                HomeWidgets.CLOCK_DIGITAL -> R.string.widget_clock_digital
                                HomeWidgets.WEATHER_TILE -> R.string.widget_weather_tile
                                HomeWidgets.WEATHER_FORECAST -> R.string.widget_weather_forecast
                                else -> R.string.widget_clock_weather
                            }
                        ),
                        selected = token in settings.homeWidgets,
                        onClick = {
                            val updated = if (token in settings.homeWidgets) {
                                settings.homeWidgets - token
                            } else {
                                settings.homeWidgets + token
                            }
                            onHomeWidgets(updated)
                        }
                    )
                }
                }
                if ("sec_gestures" in visibleSections) {
                section("sec_gestures") { SectionTitle(stringResource(R.string.settings_section_gestures)) }
                item {
                    Text(
                        text = stringResource(R.string.settings_swipe_up),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                    )
                }
                items(GestureActions.UP_OPTIONS) { action ->
                    SettingsRow(
                        title = gestureActionLabel(action),
                        selected = settings.swipeUpAction == action,
                        onClick = { onSwipeUp(action) }
                    )
                }
                item {
                    Text(
                        text = stringResource(R.string.settings_swipe_down),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 10.dp, bottom = 2.dp)
                    )
                }
                items(GestureActions.DOWN_OPTIONS) { action ->
                    SettingsRow(
                        title = gestureActionLabel(action),
                        selected = settings.swipeDownAction == action,
                        onClick = { onSwipeDown(action) }
                    )
                }
                item {
                    SwitchRow(
                        title = stringResource(R.string.settings_double_tap_lock),
                        checked = settings.doubleTapLock,
                        onCheckedChange = onDoubleTapLock
                    )
                }
                item {
                    val twoFingerHint = stringResource(R.string.two_finger_hint)
                    SwitchRow(
                        title = stringResource(R.string.settings_two_finger_gestures),
                        checked = settings.twoFingerGestures,
                        onCheckedChange = { enabled ->
                            onTwoFingerGestures(enabled)
                            if (enabled) Toast.makeText(context, twoFingerHint, Toast.LENGTH_LONG).show()
                        }
                    )
                }
                item {
                    var accessibilityOn by remember {
                        mutableStateOf(LockAccessibilityService.isConnected() || isAccessibilityServiceEnabled(context))
                    }
                    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                        accessibilityOn = LockAccessibilityService.isConnected() || isAccessibilityServiceEnabled(context)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clickable {
                                runCatching { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.settings_accessibility_access),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = stringResource(if (accessibilityOn) R.string.settings_status_on else R.string.settings_status_off),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                }
                if ("sec_notifications" in visibleSections) {
                section("sec_notifications") { SectionTitle(stringResource(R.string.settings_section_notifications)) }
                item {
                    SwitchRow(
                        title = stringResource(R.string.settings_notification_dots),
                        checked = settings.notificationDots,
                        onCheckedChange = onNotificationDots
                    )
                }
                item {
                    var listenerOn by remember {
                        mutableStateOf(NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName))
                    }
                    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                        listenerOn = NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clickable {
                                runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.settings_notification_access),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = stringResource(if (listenerOn) R.string.settings_status_on else R.string.settings_status_off),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                }
                if ("sec_senior" in visibleSections) {
                section("sec_senior") { SectionTitle(stringResource(R.string.settings_section_senior)) }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clickable(onClickLabel = stringResource(R.string.settings_open), onClick = onOpenSeniorSettings),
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
                }
                if ("sec_wallpapers" in visibleSections) {
                section("sec_wallpapers") { SectionTitle(stringResource(R.string.settings_section_wallpapers)) }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clickable(onClickLabel = stringResource(R.string.settings_open), onClick = onOpenWallpapers),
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
                item {
                    SwitchRow(
                        title = stringResource(R.string.settings_random_wallpaper),
                        checked = settings.randomWallpaper,
                        onCheckedChange = onRandomWallpaper
                    )
                }
                if (settings.wallpaperPath != null) {
                    item {
                        TextButton(onClick = { confirmClearWallpaper = true }) { Text(stringResource(R.string.settings_remove_wallpaper)) }
                    }
                }
                }
                if ("sec_appearance" in visibleSections) {
                section("sec_appearance") { SectionTitle(stringResource(R.string.settings_section_appearance)) }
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
                    Text(
                        text = stringResource(R.string.settings_glass_effect_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 8.dp)
                    )
                }
                if (android.os.Build.VERSION.SDK_INT >= 31) {
                    item {
                        SwitchRow(
                            title = stringResource(R.string.settings_dynamic_color),
                            checked = settings.dynamicColor,
                            onCheckedChange = onDynamicColor
                        )
                    }
                }
                if (android.os.Build.VERSION.SDK_INT >= 33) {
                    item {
                        SwitchRow(
                            title = stringResource(R.string.settings_themed_icons),
                            checked = settings.themedIcons,
                            onCheckedChange = onThemedIcons
                        )
                    }
                }
                item {
                    val blurValues = listOf(DrawerBlur.MIN, DrawerBlur.DEFAULT, DrawerBlur.MAX)
                    val blurIndex = when {
                        settings.drawerBlur <= 35 -> 0
                        settings.drawerBlur >= 75 -> 2
                        else -> 1
                    }
                    Text(
                        text = stringResource(R.string.settings_drawer_blur),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp, bottom = 6.dp)
                    )
                    GlassSegmented(
                        options = listOf(
                            stringResource(R.string.settings_drawer_blur_weak),
                            stringResource(R.string.settings_drawer_blur_medium),
                            stringResource(R.string.settings_drawer_blur_strong)
                        ),
                        selected = blurIndex,
                        onSelect = { index -> onDrawerBlur(blurValues[index]) },
                        modifier = Modifier.padding(bottom = 6.dp)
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
                }
                if ("sec_season" in visibleSections) {
                section("sec_season") { SectionTitle(stringResource(R.string.settings_section_season)) }
                items(Season.entries.toList()) { season ->
                    SettingsRow(
                        title = stringResource(season.titleRes),
                        selected = settings.seasonChoice == season.key,
                        onClick = { onSeason(season.key) }
                    )
                }
                }
                if ("sec_weather" in visibleSections) {
                section("sec_weather") { SectionTitle(stringResource(R.string.settings_section_weather)) }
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
                item {
                    SettingsRow(
                        title = stringResource(R.string.settings_weather_cities_count, settings.weatherCities.size),
                        selected = false,
                        onClick = { showCitiesDialog = true }
                    )
                }
                }
                if ("sec_apps" in visibleSections) {
                section("sec_apps") { SectionTitle(stringResource(R.string.settings_section_apps)) }
                item {
                    SwitchRow(
                        title = stringResource(R.string.settings_hide_labels),
                        checked = settings.hideLabels,
                        onCheckedChange = onHideLabels
                    )
                }
                item {
                    SwitchRow(
                        title = stringResource(R.string.settings_two_line_labels),
                        checked = settings.twoLineLabels,
                        onCheckedChange = onTwoLineLabels
                    )
                }
                items(LabelColorModes.ALL) { mode ->
                    SettingsRow(
                        title = labelColorModeLabel(mode),
                        selected = LabelColorModes.normalize(settings.labelColorMode) == mode,
                        onClick = { onLabelColorMode(mode) }
                    )
                }
                item {
                    Text(
                        text = stringResource(R.string.settings_folder_columns_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 10.dp, bottom = 2.dp)
                    )
                }
                items(listOf(0, 3, 4)) { cols ->
                    SettingsRow(
                        title = if (cols == 0) stringResource(R.string.settings_folder_columns_auto)
                        else stringResource(R.string.settings_folder_columns_count, cols),
                        selected = settings.folderColumns == cols,
                        onClick = { onFolderColumns(cols) }
                    )
                }
                item {
                    SettingsRow(
                        title = stringResource(R.string.settings_hidden_apps_count, settings.hiddenPackages.size),
                        selected = false,
                        onClick = { showHiddenDialog = true }
                    )
                }
                }
                if ("sec_dock" in visibleSections) {
                section("sec_dock") { SectionTitle(stringResource(R.string.settings_section_dock)) }
                item {
                    DockEditor(
                        dock = settings.dockPackages,
                        apps = apps,
                        onDock = onDock
                    )
                }
                }
                if ("sec_app_lock" in visibleSections) {
                section("sec_app_lock") { SectionTitle(stringResource(R.string.settings_section_app_lock)) }
                item {
                    SettingsRow(
                        title = stringResource(
                            if (settings.appLockPinHash.isEmpty()) R.string.settings_lock_pin_off else R.string.settings_lock_pin_on
                        ),
                        selected = false,
                        onClick = { showPinDialog = true }
                    )
                }
                item {
                    SettingsRow(
                        title = stringResource(R.string.settings_locked_apps_count, settings.lockedPackages.size),
                        selected = false,
                        onClick = { showLockedDialog = true }
                    )
                }
                item {
                    SettingsRow(
                        title = stringResource(R.string.settings_onboarding),
                        selected = false,
                        onClick = onOpenOnboarding
                    )
                }
                }
                if ("sec_backup" in visibleSections) {
                section("sec_backup") { SectionTitle(stringResource(R.string.settings_section_backup)) }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TextButton(
                            onClick = { createBackup.launch("launcher-settings.json") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.settings_save), maxLines = 1)
                        }
                        TextButton(
                            onClick = {
                                backupMessage = null
                                openBackup.launch(arrayOf("application/json", "text/plain"))
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.settings_restore), maxLines = 1)
                        }
                        TextButton(
                            onClick = {
                                backupMessage = if (onRestoreAutoBackup()) {
                                    backupRestoredMessage
                                } else {
                                    backupReadFailedMessage
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.settings_auto_restore), maxLines = 1)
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
                }
                if ("sec_favorites" in visibleSections) {
                section("sec_favorites") { SectionTitle(stringResource(R.string.settings_section_favorites)) }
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
                }
                if ("sec_updates" in visibleSections) {
                section("sec_updates") { SectionTitle(stringResource(R.string.settings_section_updates)) }
                if (appVersion.isNotEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.settings_app_version, appVersion),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                }
                item {
                    when (updateState) {
                        UpdateUiState.Idle -> SettingsRow(
                            title = stringResource(R.string.settings_check_updates),
                            selected = false,
                            onClick = onCheckUpdates
                        )
                        UpdateUiState.Checking -> Text(
                            text = stringResource(R.string.settings_update_checking),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                        is UpdateUiState.UpToDate -> Text(
                            text = stringResource(R.string.settings_update_up_to_date),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClickLabel = stringResource(R.string.settings_check_updates), onClick = onCheckUpdates)
                                .padding(vertical = 12.dp)
                        )
                        is UpdateUiState.Available -> Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = stringResource(R.string.settings_update_available, updateState.latest),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                            TextButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, updateState.url.toUri())
                                        )
                                    }
                                }
                            ) {
                                Text(stringResource(R.string.settings_update_open))
                            }
                        }
                        UpdateUiState.Error -> Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = stringResource(R.string.settings_update_error),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                            TextButton(onClick = onCheckUpdates) {
                                Text(stringResource(R.string.settings_check_updates))
                            }
                        }
                    }
                }
                }
                if ("sec_about" in visibleSections) {
                section("sec_about") { SectionTitle(stringResource(R.string.settings_section_about)) }
                item {
                    SettingsRow(
                        title = stringResource(R.string.settings_whats_new),
                        selected = false,
                        onClick = { showWhatsNew = true }
                    )
                }
                item {
                    SettingsRow(
                        title = stringResource(R.string.settings_export_diagnostics),
                        selected = false,
                        onClick = {
                            val text = buildString {
                                appendLine("CleanYouPhone ${appVersion.ifEmpty { "?" }}")
                                appendLine("${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}, Android ${android.os.Build.VERSION.RELEASE} (SDK ${android.os.Build.VERSION.SDK_INT})")
                                appendLine("Locale: ${java.util.Locale.getDefault()}")
                                appendLine("Mode: ${settings.homeMode}")
                                appendLine("Apps: ${apps.size}, folders: ${settings.folders.size}, favorites: ${settings.favoritePackages.size}")
                                appendLine("Accessibility service: ${com.gathin.phonehome.access.LayoutImport.isAccessibilityEnabled(context)}")
                                appendLine("Ensure default home: ${settings.ensureDefaultHome}")
                            }
                            runCatching {
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, diagnosticsTitle)
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }
                                context.startActivity(
                                    Intent.createChooser(send, diagnosticsTitle)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }
                    )
                }
                item { Spacer(Modifier.height(24.dp)) }
                }
                }
            }
            }
            }
        }
    }
    if (showSectionSearch) {
        SettingsSectionSearchDialog(
            onDismiss = { showSectionSearch = false },
            onSelect = { key ->
                showSectionSearch = false
                val cat = categoryForSection(key)
                if (cat != null) {
                    pendingSection = key
                    openCategory = cat.key
                }
            }
        )
    }
    if (showWhatsNew) {
        com.gathin.phonehome.ui.components.WhatsNewDialog(onDismiss = { showWhatsNew = false })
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
    if (showCitiesDialog) {
        WeatherCitiesDialog(
            active = settings.weatherCity,
            cities = settings.weatherCities,
            onSelect = { city -> onWeatherCities(city, settings.weatherCities) },
            onAdd = { city ->
                onWeatherCities(city, WeatherCities.add(city, settings.weatherCities, city))
            },
            onRemove = { city ->
                val (newActive, list) = WeatherCities.remove(settings.weatherCity, settings.weatherCities, city)
                onWeatherCities(newActive, list)
            },
            onDismiss = { showCitiesDialog = false }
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
    if (showPinDialog) {
        PinDialog(
            title = stringResource(R.string.pin_title_set),
            confirmLabel = stringResource(R.string.settings_save),
            message = stringResource(R.string.pin_message_lock),
            allowClear = settings.appLockPinHash.isNotEmpty(),
            onClear = {
                onClearAppLock()
                showPinDialog = false
            },
            onDismiss = { showPinDialog = false },
            onConfirm = { pin ->
                onSetAppLockPin(pin)
                showPinDialog = false
            }
        )
    }
    if (showLockedDialog) {
        LockedAppsDialog(
            apps = apps,
            locked = settings.lockedPackages,
            onToggle = onToggleLocked,
            onDismiss = { showLockedDialog = false }
        )
    }
    if (confirmClearFavorites) {
        GlassDialog(
            onDismissRequest = { confirmClearFavorites = false },
            title = stringResource(R.string.settings_clear_favorites_confirm),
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
        GlassDialog(
            onDismissRequest = { confirmClearWallpaper = false },
            title = stringResource(R.string.settings_remove_wallpaper_confirm),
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
    GlassDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.settings_hidden_apps_title),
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
                    val rowInteraction = remember { MutableInteractionSource() }
                    val rowPressed by rowInteraction.collectIsPressedAsState()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .toggleable(
                                value = app.packageName in hidden,
                                role = Role.Switch,
                                indication = null,
                                interactionSource = rowInteraction,
                                onValueChange = { onToggle(app) }
                            ),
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
                        GlassSwitch(
                            checked = app.packageName in hidden,
                            onCheckedChange = null,
                            pressed = rowPressed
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
private fun LockedAppsDialog(
    apps: List<AppInfo>,
    locked: Set<String>,
    onToggle: (AppInfo) -> Unit,
    onDismiss: () -> Unit
) {
    val sorted = remember(apps) { apps.sortedBy { it.label.lowercase() } }
    GlassDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.locked_apps_title),
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                items(sorted, key = { it.key }) { app ->
                    val rowInteraction = remember { MutableInteractionSource() }
                    val rowPressed by rowInteraction.collectIsPressedAsState()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .toggleable(
                                value = app.packageName in locked,
                                role = Role.Switch,
                                indication = null,
                                interactionSource = rowInteraction,
                                onValueChange = { onToggle(app) }
                            ),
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
                        GlassSwitch(
                            checked = app.packageName in locked,
                            onCheckedChange = null,
                            pressed = rowPressed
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
private fun WeatherCitiesDialog(
    active: String,
    cities: List<String>,
    onSelect: (String) -> Unit,
    onAdd: (String) -> Unit,
    onRemove: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var newCity by remember { mutableStateOf("") }
    GlassDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.settings_weather_cities_title),
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                cities.forEach { city ->
                    val isActive = city.equals(active, ignoreCase = true)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp)
                            .clickable { onSelect(city) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = city,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (isActive) {
                            Icon(
                                Icons.Outlined.Check,
                                contentDescription = stringResource(R.string.settings_selected),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (cities.size > 1) {
                            IconButton(onClick = { onRemove(city) }) {
                                Icon(
                                    Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.settings_weather_remove_city, city)
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newCity,
                        onValueChange = { newCity = it.take(64) },
                        singleLine = true,
                        placeholder = { Text(stringResource(R.string.settings_weather_city_placeholder)) },
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            val city = newCity.trim()
                            if (city.isNotEmpty()) {
                                onAdd(city)
                                newCity = ""
                            }
                        },
                        enabled = newCity.isNotBlank()
                    ) {
                        Text(stringResource(R.string.settings_weather_add_city))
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
    GlassDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.settings_weather_city_title),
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
private fun gestureActionLabel(action: String): String = stringResource(
    when (action) {
        GestureActions.DRAWER -> R.string.gesture_drawer
        GestureActions.SEARCH -> R.string.gesture_search
        GestureActions.NOTIFICATIONS -> R.string.gesture_notifications
        GestureActions.RECENTS -> R.string.gesture_recents
        else -> R.string.gesture_none
    }
)

@SuppressLint("BatteryLife")
@Composable
private fun DefaultHomeAndImportRows(
    ensureDefaultHome: Boolean,
    onEnsureDefaultHome: (Boolean) -> Unit
) {
    val context = LocalContext.current
    var roleTick by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val roleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { roleTick++ }
    val roleManager = remember {
        if (android.os.Build.VERSION.SDK_INT >= 29) context.getSystemService(android.app.role.RoleManager::class.java) else null
    }
    val isDefault = remember(roleTick) {
        runCatching {
            val rm = roleManager
            if (android.os.Build.VERSION.SDK_INT >= 29 && rm != null &&
                rm.isRoleAvailable(android.app.role.RoleManager.ROLE_HOME)
            ) {
                rm.isRoleHeld(android.app.role.RoleManager.ROLE_HOME)
            } else {
                val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                context.packageManager.resolveActivity(intent, android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)
                    ?.activityInfo?.packageName == context.packageName
            }
        }.getOrDefault(false)
    }
    fun requestHome() {
        val rm = roleManager
        val launched = android.os.Build.VERSION.SDK_INT >= 29 && rm != null &&
            rm.isRoleAvailable(android.app.role.RoleManager.ROLE_HOME) &&
            runCatching {
                roleLauncher.launch(rm.createRequestRoleIntent(android.app.role.RoleManager.ROLE_HOME))
                true
            }.getOrDefault(false)
        if (!launched) {
            runCatching {
                context.startActivity(
                    Intent(android.provider.Settings.ACTION_HOME_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }
    var showImportDialog by remember { mutableStateOf(false) }
    var accessibilityOn by remember { mutableStateOf(false) }
    var batteryTick by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { batteryTick++ }
    val batteryUnrestricted = remember(batteryTick) {
        runCatching {
            val pm = context.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
            pm.isIgnoringBatteryOptimizations(context.packageName)
        }.getOrDefault(false)
    }
    Column {
        SwitchRow(
            title = stringResource(R.string.settings_ensure_default_home),
            checked = ensureDefaultHome,
            onCheckedChange = onEnsureDefaultHome
        )
        SettingsRow(
            title = stringResource(
                if (isDefault) R.string.settings_home_default_ok else R.string.settings_make_home_default
            ),
            selected = isDefault,
            onClick = { if (!isDefault) requestHome() }
        )
        SettingsRow(
            title = stringResource(R.string.settings_import_layout),
            selected = false,
            onClick = {
                accessibilityOn = com.gathin.phonehome.access.LayoutImport.isAccessibilityEnabled(context)
                showImportDialog = true
            }
        )
        SettingsRow(
            title = stringResource(
                if (batteryUnrestricted) R.string.settings_battery_unrestricted_ok
                else R.string.settings_battery_unrestricted
            ),
            selected = batteryUnrestricted,
            onClick = {
                if (!batteryUnrestricted) {
                    val launched = runCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                                .setData("package:${context.packageName}".toUri())
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                        true
                    }.getOrDefault(false)
                    if (!launched) {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                }
            }
        )
    }
    if (showImportDialog) {
        val accessOn = com.gathin.phonehome.access.LayoutImport.isAccessibilityEnabled(context)
        GlassDialog(
            onDismissRequest = { showImportDialog = false },
            title = stringResource(R.string.layout_import_title),
            confirmButton = {
                TextButton(onClick = {
                    if (!accessOn) {
                        runCatching {
                            context.startActivity(
                                Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    } else {
                        com.gathin.phonehome.access.LayoutImport.setActive(context, true)
                        showImportDialog = false
                        runCatching {
                            context.startActivity(
                                Intent(android.provider.Settings.ACTION_HOME_SETTINGS)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                }) {
                    Text(
                        stringResource(
                            if (accessOn) R.string.layout_import_start else R.string.layout_import_enable_access
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text(stringResource(R.string.dialog_close), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            text = {
                Column {
                    Text(
                        text = stringResource(R.string.layout_import_steps),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(
                            if (accessOn) R.string.layout_import_access_on else R.string.layout_import_access_off
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (accessOn) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.error
                    )
                }
            }
        )
    }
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
            .heightIn(min = 52.dp)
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
    val slotCount = DockRules.MAX_APPS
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
        repeat(slotCount) { index ->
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
                    AppIcon(
                        app = app,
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
        GlassDialog(
            onDismissRequest = { pickIndex = null },
            title = stringResource(R.string.settings_dock_pick_title),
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
                                while (current.size < slotCount) current.add("")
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
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .toggleable(
                value = checked,
                interactionSource = interaction,
                indication = null,
                role = Role.Switch,
                onValueChange = onCheckedChange
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f)
        )
        // The whole row is the toggle; the switch itself is visual only to avoid a double focus,
        // and stretches its knob with the row's press state (liquid glass feedback).
        GlassSwitch(checked = checked, onCheckedChange = null, pressed = pressed)
    }
}

private fun isAccessibilityServiceEnabled(context: Context): Boolean {
    return try {
        val manager = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? android.view.accessibility.AccessibilityManager
            ?: return false
        val expected = ComponentName(context, LockAccessibilityService::class.java)
        manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK).any { info ->
            val serviceInfo = info.resolveInfo?.serviceInfo
            serviceInfo != null && serviceInfo.packageName == expected.packageName && serviceInfo.name == expected.className
        }
    } catch (e: Exception) {
        false
    }
}

@Composable
private fun pageEffectLabel(effect: String): String = stringResource(
    when (effect) {
        PageEffects.FADE -> R.string.settings_page_effect_fade
        PageEffects.ZOOM -> R.string.settings_page_effect_zoom
        else -> R.string.settings_page_effect_none
    }
)

@Composable
private fun ShapeSettingsRow(option: IconShapeOption, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick)
            .semantics { this.selected = selected },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = iconShapeLabel(option),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .padding(end = 10.dp)
                .size(26.dp)
                .clip(iconShapeFor(option, 26.dp))
                .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f))
        )
        if (selected) {
            Icon(
                Icons.Outlined.Check,
                contentDescription = stringResource(R.string.settings_selected),
                tint = MaterialTheme.colorScheme.primary
            )
        } else {
            Spacer(Modifier.size(24.dp))
        }
    }
}

@Composable
private fun iconShapeLabel(option: IconShapeOption): String = stringResource(
    when (option) {
        IconShapeOption.ROUNDED -> R.string.settings_icon_shape_rounded
        IconShapeOption.SQUIRCLE -> R.string.settings_icon_shape_squircle
        IconShapeOption.CIRCLE -> R.string.settings_icon_shape_circle
        IconShapeOption.SQUARE -> R.string.settings_icon_shape_square
        IconShapeOption.TEARDROP -> R.string.settings_icon_shape_teardrop
    }
)

@Composable
private fun labelColorModeLabel(mode: String): String = stringResource(
    when (mode) {
        LabelColorModes.WHITE -> R.string.settings_label_color_white
        LabelColorModes.BLACK -> R.string.settings_label_color_black
        else -> R.string.settings_auto_label_color
    }
)

@Composable
private fun themeLabel(mode: ThemeMode): String = when (mode) {
    ThemeMode.SYSTEM -> stringResource(R.string.settings_theme_system)
    ThemeMode.DARK -> stringResource(R.string.settings_theme_dark)
    ThemeMode.LIGHT -> stringResource(R.string.settings_theme_light)
    ThemeMode.AMOLED -> stringResource(R.string.settings_theme_amoled)
}
