package com.gathin.phonehome.ui.home

import com.gathin.phonehome.ui.components.WidgetOrderDialog
import androidx.compose.animation.core.FastOutSlowInEasing
import android.appwidget.AppWidgetHost
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.gathin.phonehome.R
import com.gathin.phonehome.data.AppInfo
import com.gathin.phonehome.data.model.FolderData
import com.gathin.phonehome.data.model.GridPaging
import com.gathin.phonehome.data.model.HomeAppWidget
import com.gathin.phonehome.data.model.HomeItem
import com.gathin.phonehome.data.model.PageEffects
import com.gathin.phonehome.data.model.HomeWidgets
import com.gathin.phonehome.data.weather.WeatherData
import com.gathin.phonehome.ui.components.BuiltInWidgetsColumn
import com.gathin.phonehome.ui.components.ClockWeatherCard
import com.gathin.phonehome.ui.components.ClockWidget
import com.gathin.phonehome.ui.components.DockBar
import com.gathin.phonehome.ui.components.FolderPopup
import com.gathin.phonehome.ui.components.HomeGrid
import com.gathin.phonehome.ui.components.HomeMenuPopup
import com.gathin.phonehome.ui.components.HomeWidgetActions
import com.gathin.phonehome.ui.components.HomeWidgetActionsDialog
import com.gathin.phonehome.ui.components.IosClockTile
import com.gathin.phonehome.ui.components.IosWeatherForecastTile
import com.gathin.phonehome.ui.components.IosWeatherTile
import com.gathin.phonehome.ui.components.LocalEffectsEnabled
import com.gathin.phonehome.ui.components.LocalHomePageParallax
import com.gathin.phonehome.ui.components.LocalHomeWidgetShiftPx
import com.gathin.phonehome.ui.components.LocalLaunchReveal
import com.gathin.phonehome.ui.components.LocalTwoLineLabels
import com.gathin.phonehome.ui.components.rememberWideWindow
import kotlin.math.abs

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    homeItems: List<HomeItem>,
    dockApps: List<AppInfo>,
    columns: Int,
    landscape: Boolean,
    sidePanelWidth: Dp = 260.dp,
    accent: Color?,
    weather: WeatherData?,
    showLabels: Boolean,
    reorderMode: Boolean,
    onReorder: (List<String>) -> Unit,
    onDoneReorder: () -> Unit,
    onLaunch: (AppInfo) -> Unit,
    onLongPress: (AppInfo, Rect?) -> Unit,
    onRemove: (AppInfo) -> Unit,
    allApps: List<AppInfo>,
    onRemoveFromFolder: (FolderData, AppInfo) -> Unit,
    onDeleteFolder: (FolderData) -> Unit,
    onRenameFolder: (FolderData, String) -> Unit,
    onAddToFolder: (FolderData, AppInfo) -> Unit = { _, _ -> },
    onReorderFolder: (String, List<String>) -> Unit = { _, _ -> },
    onToggleFolderLarge: (String, Boolean) -> Unit = { _, _ -> },
    onDropToFolder: (FolderData, AppInfo) -> Unit = { _, _ -> },
    onCombineToFolder: (AppInfo, AppInfo) -> Unit = { _, _ -> },
    onMoveToDock: (AppInfo, Int?) -> Unit,
    allAppsMode: Boolean = false,    homePages: Int = 1,
    homeWidgets: List<String> = emptyList(),
    onHomeWidgets: (List<String>) -> Unit = {},
    onSetHomePages: (Int) -> Unit = {},
    onOpenDashboard: () -> Unit = {},
    onOpenLeftDragProgress: (Float) -> Unit = {},
    onOpenLeftDragEnd: (Boolean) -> Unit = {},
    onDoubleTapEmpty: (() -> Unit)? = null,
    onOpenDrawer: () -> Unit,
    onExpandNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWallpapers: () -> Unit,
    onOpenSearch: (() -> Unit)? = null,
    onRefresh: () -> Unit,
    onCompactHome: () -> Unit,
    onEditScreen: () -> Unit = {},
    onAutoFolders: () -> Unit = {},
    onAutoArrange: () -> Unit = {},
    editingLocked: Boolean = false,
    homeEpoch: Int = 0,
    homePressTick: Int = 0,
    appWidgetHost: AppWidgetHost? = null,
    onAddWidget: () -> Unit = {},
    onDeleteWidget: (HomeAppWidget) -> Unit = {},
    onWidgetResize: (HomeAppWidget, Int, Int) -> Unit = { _, _, _ -> },
    onClockClick: () -> Unit = {},
    onWeatherClick: (() -> Unit)? = null,
    showPageIndicator: Boolean = true,
    onFolderOpen: () -> Unit = {},
    gridRows: Int = 0,
    folderColumns: Int = 0,
    twoFingerGestures: Boolean = false,
    onTwoFingerSwipeUp: () -> Unit = {},
    onTwoFingerSwipeDown: () -> Unit = {},
    pageEffect: String = PageEffects.NONE
) {
    var menuAnchor by remember { mutableStateOf<Offset?>(null) }
    var clockOrigin by remember { mutableStateOf(Offset.Zero) }
    var dockBounds by remember { mutableStateOf<Rect?>(null) }
    val dockRectProvider = remember { { dockBounds } }
    var dockSlotRects by remember { mutableStateOf<List<Rect>>(emptyList()) }
    val dockSlotsProvider = remember { { dockSlotRects } }
    val onDockSlotsChanged: (List<Rect>) -> Unit = remember {
        { rects -> if (rects != dockSlotRects) dockSlotRects = rects }
    }
    var dockHighlight by remember { mutableStateOf(false) }
    var gridDragOverlay by remember { mutableStateOf(false) }
    var widgetMenu by remember { mutableStateOf<HomeAppWidget?>(null) }
    var widgetOrderOpen by remember { mutableStateOf(false) }
    var openFolderId by remember { mutableStateOf<String?>(null) }
    var page by remember { mutableIntStateOf(0) }
    // Edit-mode multi-select: tap an app to toggle it, then batch-remove selected apps.
    var editSelection by remember { mutableStateOf(setOf<String>()) }
    LaunchedEffect(reorderMode) { if (!reorderMode) editSelection = emptySet() }
    val pageParallax = LocalHomePageParallax.current
    val launchReveal = LocalLaunchReveal.current
    val allAppsModeNow by rememberUpdatedState(allAppsMode)
    var gridPageCount by remember { mutableIntStateOf(1) }
    var neededPagesCount by remember { mutableIntStateOf(1) }
    var widgetWidthPx by remember { mutableFloatStateOf(0f) }
    val widgetVisible = page == 0
    var widgetNaturalHeightPx by remember { mutableFloatStateOf(0f) }
    val openFolder = openFolderId?.let { id ->
        homeItems.filterIsInstance<HomeItem.Folder>().firstOrNull { it.folder.id == id }?.folder
    }
    LaunchedEffect(openFolderId, homeItems) {
        if (openFolderId != null && homeItems.filterIsInstance<HomeItem.Folder>().none { it.folder.id == openFolderId }) {
            openFolderId = null
        }
    }
    LaunchedEffect(homeEpoch) {
        // Returning home from an app keeps the current page (no jump); only transient overlays close.
        menuAnchor = null
        openFolderId = null
    }
    LaunchedEffect(homePressTick) {
        // Stock-like HOME key: pressing Home while already on the desktop returns to the first page.
        if (homePressTick > 0) page = 0
    }
    LaunchedEffect(allAppsMode) { page = 0 }
    // The dock stays visible and remains a drop target in edit mode (above the edit panel).
    val clockMenuModifier = Modifier.pointerInput(Unit) {
        detectTapGestures(onLongPress = { pos -> menuAnchor = clockOrigin + pos })
    }
    val openDrawerNow by rememberUpdatedState(onOpenDrawer)
    val expandNotificationsNow by rememberUpdatedState(onExpandNotifications)
    val leftProgressNow = rememberUpdatedState(onOpenLeftDragProgress)
    val leftEndNow = rememberUpdatedState(onOpenLeftDragEnd)
    val dirSign = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
    val swipeThresholdPx = with(LocalDensity.current) { 24.dp.toPx() }
    val swipeModifier = Modifier.pointerInput(swipeThresholdPx) {
        var drag = 0f
        var fired = false
        detectVerticalDragGestures(
            onDragStart = {
                drag = 0f
                fired = false
            },
            onDragEnd = { drag = 0f },
            onVerticalDrag = { _, delta ->
                drag += delta
                if (!fired && drag < -swipeThresholdPx) {
                    fired = true
                    if (!allAppsModeNow) openDrawerNow()
                } else if (!fired && drag > swipeThresholdPx) {
                    fired = true
                    expandNotificationsNow()
                }
            }
        )
    }
    val widgetPageThresholdPx = with(LocalDensity.current) { 38.dp.toPx() }
    val touchSlopPx = with(LocalDensity.current) { 8.dp.toPx() }
    // Single gesture handler for the widget area: picks the dominant axis first, so diagonal
    // swipes no longer get eaten by competing horizontal/vertical detectors, and pages flip
    // with a shorter drag.
    val widgetGestureModifier = Modifier.pointerInput(dirSign, swipeThresholdPx, widgetPageThresholdPx) {
        var total = 0f
        var verticalDrag = 0f
        var decided = false
        var horizontal = false
        var firedVertical = false
        var dashboardActive = false
        var dashboardWasActive = false
        fun widthPx(): Float = widgetWidthPx.coerceAtLeast(1f)
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val pointerId = down.id
            total = 0f
            verticalDrag = 0f
            decided = false
            horizontal = false
            firedVertical = false
            dashboardActive = false
            dashboardWasActive = false
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (event.changes.count { it.pressed } > 1) break
                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                if (!change.pressed) break
                total += change.position.x - change.previousPosition.x
                verticalDrag += change.position.y - change.previousPosition.y
                if (!decided) {
                    if (abs(total) > touchSlopPx || abs(verticalDrag) > touchSlopPx) {
                        decided = true
                        horizontal = abs(total) > abs(verticalDrag)
                    } else {
                        continue
                    }
                }
                if (!horizontal) {
                    change.consume()
                    if (!firedVertical && verticalDrag < -swipeThresholdPx) {
                        firedVertical = true
                        if (!allAppsModeNow) openDrawerNow()
                    } else if (!firedVertical && verticalDrag > swipeThresholdPx) {
                        firedVertical = true
                        expandNotificationsNow()
                    }
                    continue
                }
                change.consume()
                val dx = total * dirSign
                if (page == 0 && dx > 0f) {
                    dashboardActive = true
                    dashboardWasActive = true
                    pageParallax.position = 0f
                    leftProgressNow.value((dx / widthPx()).coerceIn(0f, 1f))
                } else if (dashboardActive) {
                    dashboardActive = false
                    leftEndNow.value(false)
                    pageParallax.position = page.toFloat()
                } else if (page == 0 && dx < 0f && gridPageCount > 1) {
                    pageParallax.position = (-dx / widthPx()).coerceIn(0f, 1f)
                }
            }
            if (decided && horizontal) {
                val dx = total * dirSign
                if (dashboardActive) {
                    dashboardActive = false
                    pageParallax.position = page.toFloat()
                    leftEndNow.value(dx / widthPx() >= 0.12f)
                } else if (dashboardWasActive) {
                    dashboardWasActive = false
                    leftEndNow.value(false)
                    pageParallax.position = page.toFloat()
                } else {
                    val target = when {
                        dx <= -widgetPageThresholdPx -> page + 1
                        dx >= widgetPageThresholdPx -> page - 1
                        else -> page
                    }
                    if (target != page && target in 0 until gridPageCount) {
                        page = target
                        pageParallax.position = target.toFloat()
                    } else {
                        pageParallax.position = page.toFloat()
                    }
                }
            }
        }
    }
    // Stable system-bar insets: while the lock screen is up, OEMs sometimes report 0 insets for
    // a frame and then the real values on unlock, which shifted the whole home vertically.
    // Keep the last non-zero values so unlocking never moves icons up/down.
    val insetDensity = LocalDensity.current
    val topInsetNow = WindowInsets.systemBars.getTop(insetDensity)
    val bottomInsetNow = WindowInsets.systemBars.getBottom(insetDensity)
    val stableTopInset = remember { mutableIntStateOf(topInsetNow) }
    val stableBottomInset = remember { mutableIntStateOf(bottomInsetNow) }
    SideEffect {
        if (topInsetNow > 0 && topInsetNow != stableTopInset.intValue) stableTopInset.intValue = topInsetNow
        if (bottomInsetNow > 0 && bottomInsetNow != stableBottomInset.intValue) stableBottomInset.intValue = bottomInsetNow
    }
    val pageFxEffects = LocalEffectsEnabled.current
    val pageFx = remember { Animatable(1f) }
    LaunchedEffect(page, pageEffect, pageFxEffects) {
        if (!pageFxEffects || pageEffect == PageEffects.NONE) {
            pageFx.snapTo(1f)
        } else {
            pageFx.snapTo(0f)
            pageFx.animateTo(
                1f,
                androidx.compose.animation.core.tween(
                    durationMillis = com.gathin.phonehome.ui.theme.Motion.FastMs,
                    easing = FastOutSlowInEasing
                )
            )
        }
    }
    val twoFingerThresholdPx = with(LocalDensity.current) { 40.dp.toPx() }
    val twoFingerUpNow by rememberUpdatedState(onTwoFingerSwipeUp)
    val twoFingerDownNow by rememberUpdatedState(onTwoFingerSwipeDown)
    // Two-finger vertical swipe on the home screen: down = notifications, up = app drawer.
    // Runs in the Initial pass and consumes events once a second finger is down, so the
    // single-finger grid/page handlers cancel instead of firing as well.
    val twoFingerModifier = if (twoFingerGestures) {
        Modifier.pointerInput(twoFingerThresholdPx) {
            awaitEachGesture {
                val first = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                var secondSeen = false
                var startY = 0f
                var fired = false
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val pressed = event.changes.filter { it.pressed }
                    if (pressed.size >= 2 && !secondSeen) {
                        secondSeen = true
                        startY = pressed.map { it.position.y }.average().toFloat()
                    }
                    if (secondSeen) {
                        event.changes.forEach { it.consume() }
                        if (pressed.isEmpty()) break
                        val avgY = pressed.map { it.position.y }.average().toFloat()
                        val dy = avgY - startY
                        if (!fired && dy > twoFingerThresholdPx) {
                            fired = true
                            twoFingerDownNow()
                        } else if (!fired && dy < -twoFingerThresholdPx) {
                            fired = true
                            twoFingerUpNow()
                        }
                    } else {
                        val c = event.changes.firstOrNull { it.id == first.id }
                        if (c == null || !c.pressed) break
                    }
                }
            }
        }
    } else {
        Modifier
    }
    val base = Modifier
        .fillMaxSize()
        .padding(
            top = with(insetDensity) { stableTopInset.intValue.toDp() },
            bottom = with(insetDensity) { stableBottomInset.intValue.toDp() }
        )
        .padding(horizontal = 26.dp)
        .then(twoFingerModifier)

    val wideWindow = rememberWideWindow()
    if (landscape) {
        val widePanel = sidePanelWidth >= 300.dp
        val panelTileSize = if (widePanel) 176.dp else 140.dp
        Row(modifier = base) {
            Column(
                modifier = Modifier
                    .width(sidePanelWidth)
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(12.dp))
                Box(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned {
                                val r = it.boundsInRoot()
                                clockOrigin = r.topLeft
                                widgetWidthPx = r.width
                            }
                            .graphicsLayer {
                                // Widgets appear by sliding down from above (no fade); page drag still shifts them.
                                val p = (1f - pageParallax.position.coerceIn(0f, 1f)).coerceIn(0f, 1f)
                                val r = launchReveal?.fraction(0.02f, 0.46f) ?: 1f
                                alpha = p
                                translationY = -(1f - p) * 30.dp.toPx() - (1f - r) * size.height
                            }
                            .then(if (widgetVisible) clockMenuModifier else Modifier)
                            .then(widgetGestureModifier)
                    ) {
                        val landscapeClockWeather = if (HomeWidgets.WEATHER_TILE in homeWidgets || HomeWidgets.WEATHER_FORECAST in homeWidgets) null else weather
                        if (HomeWidgets.CLOCK_WEATHER in homeWidgets) {
                            ClockWeatherCard(
                                modifier = Modifier.fillMaxWidth(),
                                accent = accent,
                                weather = landscapeClockWeather,
                                compact = !widePanel,
                                active = widgetVisible,
                                onClockClick = { onClockClick() },
                                onWeatherClick = onWeatherClick
                            )
                        } else if (HomeWidgets.CLOCK_TILE in homeWidgets) {
                            IosClockTile(
                                Modifier.size(panelTileSize),
                                active = widgetVisible,
                                onClick = { onClockClick() }
                            )
                        } else if (HomeWidgets.CLOCK_DIGITAL in homeWidgets) {
                            ClockWidget(
                                modifier = Modifier.size(panelTileSize),
                                active = widgetVisible,
                                onClick = { onClockClick() }
                            )
                        } else if (HomeWidgets.WEATHER_TILE in homeWidgets) {
                            IosWeatherTile(
                                weather = weather,
                                modifier = Modifier.size(panelTileSize),
                                onWeatherClick = onWeatherClick
                            )
                        } else if (HomeWidgets.WEATHER_FORECAST in homeWidgets) {
                            IosWeatherForecastTile(
                                weather = weather,
                                modifier = Modifier.size(panelTileSize),
                                onWeatherClick = onWeatherClick
                            )
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { dockBounds = it.boundsInRoot() }
                        .then(swipeModifier)
                ) {
                    DockBar(
                        apps = dockApps,
                        onLaunch = onLaunch,
                        onLongPress = onLongPress,
                        modifier = Modifier.fillMaxWidth(),
                        accent = accent,
                        highlight = dockHighlight,
                        editMode = reorderMode,
                        onReorder = { app, index -> onMoveToDock(app, index) },
                        onSlotsChanged = onDockSlotsChanged
                    )
                }
                Spacer(Modifier.height(12.dp))
            }
            Spacer(Modifier.width(16.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    val rowStep = when {
                        !showLabels -> 78.dp
                        LocalTwoLineLabels.current -> 110.dp
                        else -> 98.dp
                    }
                    // Reserve the 18dp page indicator plus a small breathing gap, and count the
                    // 8dp gap between rows (HomeGrid spacingPx) when deciding how many rows fit.
                    val gridHeight = (maxHeight - 24.dp).value.coerceAtLeast(1f)
                    val autoRows = GridPaging.fitRows(gridHeight, rowStep.value, 8f)
                    val fitRows = if (gridRows > 0) minOf(autoRows, gridRows) else autoRows
                    val neededPages = GridPaging.pageRanges(homeItems, columns, fitRows).size.coerceAtLeast(1)
                    val pageCount = maxOf(neededPages, homePages.coerceIn(1, 6))
                    LaunchedEffect(pageCount, neededPages) {
                        gridPageCount = pageCount
                        neededPagesCount = neededPages
                        if (page > pageCount - 1) page = pageCount - 1
                    }
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth().graphicsLayer {
    val fx = pageFx.value
    when (pageEffect) {
        PageEffects.FADE -> alpha = 0.35f + 0.65f * fx
        PageEffects.ZOOM -> {
            val s = 0.94f + 0.06f * fx
            scaleX = s
            scaleY = s
        }
    }
}) {
                            HomeGrid(
                                items = homeItems,
                                allApps = allApps,
                                columns = columns,
                                rows = fitRows,
                                page = page,
                                pageCount = pageCount,
                                showLabels = showLabels,
                                editingLocked = editingLocked,
                                reorderMode = reorderMode,
                                allAppsMode = allAppsMode,
                                onLaunch = onLaunch,
                                onLongPress = onLongPress,
                                onRemove = onRemove,
                                onOpenFolder = { openFolderId = it.id },
                                onDeleteFolder = onDeleteFolder,
                                onReorder = onReorder,
                                onDoneReorder = onDoneReorder,
                                onSwipeUp = { if (!allAppsMode) onOpenDrawer() },
                                onSwipeDown = onExpandNotifications,
                                onOpenLeftPage = onOpenDashboard,
                                onLeftDragProgress = onOpenLeftDragProgress,
                                onLeftDragEnd = onOpenLeftDragEnd,
                                onDoubleTapEmpty = onDoubleTapEmpty,
                                onEmptyLongPress = { pos -> menuAnchor = pos },
                                onPageChange = { page = it },
                                onAddPage = { if (pageCount < 6) onSetHomePages(pageCount + 1) },
                                dockDropRect = dockRectProvider,
                                dockSlots = dockSlotsProvider,
                                appWidgetHost = appWidgetHost,
                                widgetActions = HomeWidgetActions(
                                    onDelete = onDeleteWidget,
                                    onLongPress = { widget, _ -> widgetMenu = widget },
                                    onResize = { widget, cols, rows -> onWidgetResize(widget, cols, rows) }
                                ),
                                onDockHover = { over -> dockHighlight = over },
                                onDropToDock = onMoveToDock,
                                onDropToFolder = onDropToFolder,
                                onCombineToFolder = onCombineToFolder,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        if (showPageIndicator) {
                            PageIndicator(page = page, pageCount = pageCount)
                        }
                    }
                }
            }
        }
    } else {
        val portraitDensity = LocalDensity.current
        val widgetGapPx = with(portraitDensity) { 14.dp.toPx() }
        val widgetBlockPx = widgetNaturalHeightPx + widgetGapPx
        val widgetBlockDp = with(portraitDensity) { widgetBlockPx.toDp() }
        val widgetShiftState = remember { mutableFloatStateOf(0f) }
        SideEffect { widgetShiftState.floatValue = widgetBlockPx }
        // The grid area is ALWAYS full height. The widget is an overlay above page 0; page 0's
        // grid layer is shifted down by the widget height inside graphicsLayer, and the shift
        // animates with pageParallax (no per-frame layout/recomposition, no jump at page settle).
        CompositionLocalProvider(LocalHomeWidgetShiftPx provides widgetShiftState) {
            Column(modifier = base) {
                Spacer(Modifier.height(20.dp))
                Box(
                    modifier = Modifier
                        .then(if (wideWindow) Modifier.widthIn(max = 640.dp).align(Alignment.CenterHorizontally) else Modifier)
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize().zIndex(if (gridDragOverlay) 2f else 0f)) {
                        val rowStep = when {
                            !showLabels -> 78.dp
                            LocalTwoLineLabels.current -> 110.dp
                            else -> 98.dp
                        }
                        // Reserve the 18dp page indicator plus a small breathing gap, and count the
                        // 8dp gap between rows (HomeGrid spacingPx) when deciding how many rows fit.
                        val indicatorReserve = 24.dp
                        val fullContentHeight = maxHeight.coerceAtLeast(1.dp)
                        val autoFullRows = GridPaging.fitRows(
                            (fullContentHeight - indicatorReserve).value.coerceAtLeast(1f),
                            rowStep.value,
                            8f
                        )
                        val fullRows = if (gridRows > 0) minOf(autoFullRows, gridRows) else autoFullRows
                        val firstPageHeight = (fullContentHeight - widgetBlockDp - indicatorReserve).coerceAtLeast(1.dp)
                        val autoFitRows = GridPaging.fitRows(firstPageHeight.value, rowStep.value, 8f)
                        val fitRows = if (gridRows > 0) minOf(autoFitRows, gridRows) else autoFitRows
                        val safeFullRows = fullRows.coerceAtLeast(fitRows)
                        val neededPages = GridPaging.pageRanges(homeItems, columns, fitRows, safeFullRows).size.coerceAtLeast(1)
                        val pageCount = maxOf(neededPages, homePages.coerceIn(1, 6))
                        LaunchedEffect(pageCount, neededPages) {
                            gridPageCount = pageCount
                            neededPagesCount = neededPages
                            if (page > pageCount - 1) page = pageCount - 1
                        }
                        Column(modifier = Modifier.fillMaxSize()) {
                            Box(modifier = Modifier.weight(1f).fillMaxWidth().graphicsLayer {
    val fx = pageFx.value
    when (pageEffect) {
        PageEffects.FADE -> alpha = 0.35f + 0.65f * fx
        PageEffects.ZOOM -> {
            val s = 0.94f + 0.06f * fx
            scaleX = s
            scaleY = s
        }
    }
}) {
                                CompositionLocalProvider(
                                    com.gathin.phonehome.ui.components.LocalEditSelection provides
                                        com.gathin.phonehome.ui.components.EditSelectionState(
                                            selected = editSelection,
                                            toggle = { app ->
                                                editSelection = if (app.packageName in editSelection) {
                                                    editSelection - app.packageName
                                                } else {
                                                    editSelection + app.packageName
                                                }
                                            }
                                        )
                                ) {
                                HomeGrid(
                                    items = homeItems,
                                    allApps = allApps,
                                    columns = columns,
                                    rows = fitRows,
                                    fullRows = safeFullRows,
                                    page = page,
                                    pageCount = pageCount,
                                    showLabels = showLabels,
                                    editingLocked = editingLocked,
                                    reorderMode = reorderMode,
                                    allAppsMode = allAppsMode,
                                    onLaunch = onLaunch,
                                    onLongPress = onLongPress,
                                    onRemove = onRemove,
                                    onOpenFolder = { openFolderId = it.id },
                                    onDeleteFolder = onDeleteFolder,
                                    onReorder = onReorder,
                                    onDoneReorder = onDoneReorder,
                                    onSwipeUp = { if (!allAppsMode) onOpenDrawer() },
                                    onSwipeDown = onExpandNotifications,
                                    onOpenLeftPage = onOpenDashboard,
                                    onLeftDragProgress = onOpenLeftDragProgress,
                                    onLeftDragEnd = onOpenLeftDragEnd,
                                    onDoubleTapEmpty = onDoubleTapEmpty,
                                    onEmptyLongPress = { pos -> menuAnchor = pos },
                                    onPageChange = { page = it },
                                    onAddPage = { if (pageCount < 6) onSetHomePages(pageCount + 1) },
                                    dockDropRect = dockRectProvider,
                                    dockSlots = dockSlotsProvider,
                                    appWidgetHost = appWidgetHost,
                                    widgetActions = HomeWidgetActions(
                                        onDelete = onDeleteWidget,
                                        onLongPress = { widget, _ -> widgetMenu = widget },
                                        onResize = { widget, cols, rows -> onWidgetResize(widget, cols, rows) }
                                    ),
                                    onDockHover = { over -> dockHighlight = over },
                                    onDropToDock = onMoveToDock,
                                    onDropToFolder = onDropToFolder,
                                    onCombineToFolder = onCombineToFolder,
                                    onDragOverlayChanged = { gridDragOverlay = it },
                                    modifier = Modifier.fillMaxSize()
                                )
                                }
                            }
                            if (showPageIndicator) {
                                PageIndicator(page = page, pageCount = pageCount)
                            }
                        }
                    }
                    // Widget overlay above page 0. It is only composed while page 0 is current so
                    // it can never intercept taps on icons of other pages; leaving page 0 fades it
                    // with the finger via pageParallax, returning to page 0 fades it in smoothly.
                    if (widgetVisible) {
                        val widgetEffects = LocalEffectsEnabled.current
                        // Start from 0 alpha on (re)entering page 0: previously the Animatable
                        // started at 1f and was snapped to 0 inside LaunchedEffect, so the widget
                        // flashed at full opacity for one frame before fading in.
                        val widgetEnter = remember { Animatable(0f) }
                        LaunchedEffect(Unit) {
                            widgetEnter.animateTo(1f, tween(durationMillis = if (widgetEffects) 220 else 0, easing = FastOutSlowInEasing))
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .then(if (wideWindow) Modifier.widthIn(max = 640.dp) else Modifier)
                                .fillMaxWidth()
                                .then(clockMenuModifier)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onSizeChanged { widgetNaturalHeightPx = it.height.toFloat() }
                                    .onGloballyPositioned {
                                        val r = it.boundsInRoot()
                                        clockOrigin = r.topLeft
                                        widgetWidthPx = r.width
                                    }
                                    .graphicsLayer {
                                        // Slide down from above on entrance / unlock / page return — no alpha fade.
                                        val p = (1f - pageParallax.position.coerceIn(0f, 1f)).coerceIn(0f, 1f)
                                        val r = launchReveal?.fraction(0.02f, 0.46f) ?: 1f
                                        val enter = widgetEnter.value
                                        alpha = p
                                        translationY = -(1f - p) * 30.dp.toPx() -
                                            (1f - r) * size.height - (1f - enter) * size.height
                                    }
                                    .then(widgetGestureModifier)
                            ) {
                                BuiltInWidgetsColumn(
                                    widgets = homeWidgets,
                                    weather = weather,
                                    accent = accent,
                                    modifier = Modifier.fillMaxWidth(),
                                    active = true,
                                    onClockClick = { onClockClick() },
                                    onWeatherClick = onWeatherClick
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .then(if (wideWindow) Modifier.widthIn(max = 560.dp).align(Alignment.CenterHorizontally) else Modifier)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Dock is visible and editable in both modes: in edit mode apps can be dragged
                    // into it from the grid and reordered inside it; the edit panel sits below.
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { dockBounds = it.boundsInRoot() }
                            .then(if (reorderMode) Modifier else swipeModifier)
                    ) {
                        DockBar(
                            apps = dockApps,
                            onLaunch = onLaunch,
                            onLongPress = onLongPress,
                            modifier = Modifier.fillMaxWidth(),
                            accent = accent,
                            highlight = dockHighlight,
                            editMode = reorderMode,
                            onReorder = { app, index -> onMoveToDock(app, index) },
                            onSlotsChanged = onDockSlotsChanged
                        )
                    }
                    // Stock-like bottom edit panel, slides in smoothly when edit mode opens.
                    AnimatedEditPanel(
                        visible = reorderMode,
                        selectedCount = editSelection.size,
                        onRemoveSelected = {
                            val selected = editSelection
                            editSelection = emptySet()
                            homeItems.filterIsInstance<HomeItem.App>()
                                .map { it.app }
                                .filter { it.packageName in selected }
                                .forEach { onRemove(it) }
                        },
                        onCancelSelection = { editSelection = emptySet() },
                        onWallpapers = onOpenWallpapers,
                        onWidgets = onAddWidget,
                        onSettings = onOpenSettings,
                        onDone = onDoneReorder
                    )
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }
    if (menuAnchor != null) {
        HomeMenuPopup(
            anchor = menuAnchor?.let { Rect(it, it) },
            onSettings = {
                menuAnchor = null
                onOpenSettings()
            },
            onSearch = onOpenSearch?.let { openSearch ->
                {
                    menuAnchor = null
                    openSearch()
                }
            },
            onWallpapers = {
                menuAnchor = null
                onOpenWallpapers()
            },
            onRefresh = {
                menuAnchor = null
                onRefresh()
            },
            onCompact = {
                menuAnchor = null
                onCompactHome()
            },
            onEdit = {
                menuAnchor = null
                onEditScreen()
            },
            onAutoFolders = {
                menuAnchor = null
                onAutoFolders()
            },
            onAutoArrange = {
                menuAnchor = null
                onAutoArrange()
            },
            onAddWidget = {
                menuAnchor = null
                onAddWidget()
            },
            onWidgetOrder = if (widgetVisible && homeWidgets.isNotEmpty()) {
                {
                    menuAnchor = null
                    widgetOrderOpen = true
                }
            } else {
                null
            },
            onAddPage = if (gridPageCount < 6) {
                {
                    menuAnchor = null
                    val next = (gridPageCount + 1).coerceAtMost(6)
                    onSetHomePages(next)
                    page = (next - 1).coerceAtLeast(0)
                }
            } else {
                null
            },
            onRemoveEmptyPage = if (gridPageCount > 1 && gridPageCount > neededPagesCount) {
                {
                    menuAnchor = null
                    onSetHomePages((gridPageCount - 1).coerceAtLeast(1))
                }
            } else {
                null
            },
            onDismiss = { menuAnchor = null }
        )
    }
    if (widgetOrderOpen && homeWidgets.isNotEmpty()) {
        WidgetOrderDialog(
            widgets = homeWidgets,
            onMove = { from, to ->
                val list = homeWidgets.filter { it in HomeWidgets.ALL }.toMutableList()
                if (from in list.indices && to in list.indices) {
                    val item = list.removeAt(from)
                    list.add(to, item)
                    onHomeWidgets(list)
                }
            },
            onDismiss = { widgetOrderOpen = false }
        )
    }
    widgetMenu?.let { widget ->
        HomeWidgetActionsDialog(
            widget = widget,
            onResize = { cols, rows ->
                widgetMenu = null
                onWidgetResize(widget, cols, rows)
            },
            onDelete = {
                widgetMenu = null
                onDeleteWidget(widget)
            },
            onDismiss = { widgetMenu = null }
        )
    }
    openFolder?.let { folder ->
        LaunchedEffect(folder.id) { onFolderOpen() }
        val allFolders = homeItems.filterIsInstance<HomeItem.Folder>().map { it.folder }
        val orderedApps = folder.packages.mapNotNull { pkg -> allApps.firstOrNull { it.packageName == pkg } }
        // Apps already placed in any folder (or in the dock) cannot be added again:
        // hide them from the picker instead of showing dead tiles.
        val appsInFolders = homeItems.filterIsInstance<HomeItem.Folder>()
            .flatMap { it.folder.packages }
            .toSet()
        val dockPackagesNow = dockApps.map { it.packageName }.toSet()
        val availableApps = allApps.filter {
            it.packageName !in appsInFolders && it.packageName !in dockPackagesNow
        }
            .filter { app -> allFolders.none { app.packageName in it.packages } }
            .distinctBy { it.packageName }
        FolderPopup(
            folder = folder,
            apps = orderedApps,
            availableApps = availableApps,
            columnsSetting = folderColumns,
            onLaunch = { app ->
                openFolderId = null
                onLaunch(app)
            },
            onRemove = { app -> onRemoveFromFolder(folder, app) },
            onAdd = { app -> onAddToFolder(folder, app) },
            onReorder = { packages -> onReorderFolder(folder.id, packages) },
            onToggleLarge = { large -> onToggleFolderLarge(folder.id, large) },
            onDelete = {
                onDeleteFolder(folder)
                openFolderId = null
            },
            onRename = { name -> onRenameFolder(folder, name) },
            onDismiss = { openFolderId = null }
        )
    }
}

@Composable
private fun AnimatedEditPanel(
    visible: Boolean,
    onWallpapers: () -> Unit,
    onWidgets: () -> Unit,
    onSettings: () -> Unit,
    onDone: () -> Unit,
    selectedCount: Int = 0,
    onRemoveSelected: () -> Unit = {},
    onCancelSelection: () -> Unit = {}
) {
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(tween(220)) { it } + fadeIn(tween(220)),
            exit = slideOutVertically(tween(160)) { it } + fadeOut(tween(120))
        ) {
            if (selectedCount > 0) {
                SelectionPanel(
                    selectedCount = selectedCount,
                    onRemoveSelected = onRemoveSelected,
                    onCancelSelection = onCancelSelection
                )
            } else {
                EditModePanel(
                    onWallpapers = onWallpapers,
                    onWidgets = onWidgets,
                    onSettings = onSettings,
                    onDone = onDone
                )
            }
        }
    }
}

@Composable
private fun SelectionPanel(
    selectedCount: Int,
    onRemoveSelected: () -> Unit,
    onCancelSelection: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.edit_selected_count, selectedCount),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        androidx.compose.material3.TextButton(onClick = onRemoveSelected) {
            Text(stringResource(R.string.edit_remove_selected))
        }
        androidx.compose.material3.TextButton(onClick = onCancelSelection) {
            Text(stringResource(R.string.settings_cancel))
        }
    }
}

@Composable
private fun EditModePanel(
    onWallpapers: () -> Unit,
    onWidgets: () -> Unit,
    onSettings: () -> Unit,
    onDone: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        EditPanelButton(Icons.Outlined.Wallpaper, stringResource(R.string.edit_panel_wallpapers), onWallpapers, Modifier.weight(1f))
        EditPanelButton(Icons.Outlined.Widgets, stringResource(R.string.edit_panel_widgets), onWidgets, Modifier.weight(1f))
        EditPanelButton(Icons.Outlined.Settings, stringResource(R.string.edit_panel_settings), onSettings, Modifier.weight(1f))
        EditPanelButton(Icons.Outlined.Check, stringResource(R.string.edit_panel_done), onDone, Modifier.weight(1f))
    }
}

@Composable
private fun EditPanelButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun PageIndicator(
    page: Int,
    pageCount: Int,
    modifier: Modifier = Modifier
) {
    val effects = LocalEffectsEnabled.current
    val description = stringResource(R.string.page_indicator_description, page + 1, pageCount.coerceAtLeast(1))
    val ink = MaterialTheme.colorScheme.onBackground
    val density = LocalDensity.current
    val dotPx = with(density) { 6.dp.toPx() }
    val gapPx = with(density) { 6.dp.toPx() }
    val pillPx = with(density) { 16.dp.toPx() }
    // Liquid rod: the active capsule slides between pages with a soft spring and stretches while it travels.
    val pos = remember { Animatable(page.toFloat()) }
    LaunchedEffect(page, effects) {
        if (!effects) {
            pos.snapTo(page.toFloat())
        } else {
            pos.animateTo(page.toFloat(), spring(dampingRatio = 0.62f, stiffness = 420f))
        }
    }
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(18.dp)
            .then(
                if (pageCount > 1) {
                    Modifier.semantics { contentDescription = description }
                } else {
                    Modifier
                }
            )
    ) {
        if (pageCount <= 1) return@Canvas
        val totalW = dotPx * pageCount + gapPx * (pageCount - 1)
        val startX = (size.width - totalW) / 2f
        val cy = size.height / 2f
        val current = pos.value
        for (index in 0 until pageCount) {
            val cx = startX + index * (dotPx + gapPx) + dotPx / 2f
            val near = kotlin.math.abs(current - index).coerceIn(0f, 1f)
            if (near > 0.02f) {
                drawCircle(color = ink.copy(alpha = 0.30f * near), radius = dotPx / 2f, center = Offset(cx, cy))
            }
        }
        val travel = kotlin.math.abs(current - page.toFloat())
        val stretch = (travel * 12.dp.toPx()).coerceAtMost(12.dp.toPx())
        val pillWidth = pillPx + stretch
        val centerX = startX + current * (dotPx + gapPx) + dotPx / 2f
        drawRoundRect(
            color = ink.copy(alpha = 0.86f),
            topLeft = Offset(centerX - pillWidth / 2f, cy - dotPx / 2f),
            size = Size(pillWidth, dotPx),
            cornerRadius = CornerRadius(dotPx / 2f)
        )
    }
}
