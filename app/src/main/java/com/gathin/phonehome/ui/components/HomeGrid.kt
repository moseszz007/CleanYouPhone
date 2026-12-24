package com.gathin.phonehome.ui.components

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.gathin.phonehome.R
import com.gathin.phonehome.data.AppInfo
import com.gathin.phonehome.data.model.DockRules
import com.gathin.phonehome.data.model.FolderData
import com.gathin.phonehome.data.model.GridPaging
import com.gathin.phonehome.data.model.HomeItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeGrid(
    items: List<HomeItem>,
    allApps: List<AppInfo>,
    columns: Int,
    rows: Int = 2,
    page: Int = 0,
    pageCount: Int = 1,
    showLabels: Boolean = true,
    reorderMode: Boolean = false,
    editingLocked: Boolean = false,
    allAppsMode: Boolean = false,
    onLaunch: (AppInfo) -> Unit,
    onLongPress: (AppInfo, Rect?) -> Unit,
    onRemove: (AppInfo) -> Unit,
    onOpenFolder: (FolderData) -> Unit,
    onDeleteFolder: (FolderData) -> Unit,
    onReorder: (List<String>) -> Unit,
    onDoneReorder: () -> Unit,
    onSwipeUp: () -> Unit,
    onSwipeDown: () -> Unit,
    onOpenLeftPage: (() -> Unit)? = null,
    onLeftDragProgress: (Float) -> Unit = {},
    onLeftDragEnd: (Boolean) -> Unit = {},
    onDoubleTapEmpty: (() -> Unit)? = null,
    onEmptyLongPress: ((Offset) -> Unit)? = null,
    onPageChange: (Int) -> Unit = {},
    onAddPage: (() -> Unit)? = null,
    dockDropRect: Rect? = null,
    onDockHover: (Boolean) -> Unit = {},
    onDropToDock: (AppInfo, Int?) -> Unit = { _, _ -> },
    onDropToFolder: (FolderData, AppInfo) -> Unit = { _, _ -> },
    onCombineToFolder: (AppInfo, AppInfo) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    if (items.isEmpty() && !reorderMode && !allAppsMode && page == 0) {
        Text(
            text = stringResource(R.string.home_empty_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier
        )
        return
    }
    var order by remember { mutableStateOf(items) }
    val pageRanges = remember(order, columns, rows) { GridPaging.pageRanges(order, columns, rows) }
    var draggingKey by remember { mutableStateOf<String?>(null) }
    var dragActive by remember { mutableStateOf(false) }
    var draggingItem by remember { mutableStateOf<HomeItem?>(null) }
    var hoverFolderKey by remember { mutableStateOf<String?>(null) }
    var combineKey by remember { mutableStateOf<String?>(null) }
    var combineArmed by remember { mutableStateOf(false) }
    var containerOrigin by remember { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var dragLocal by remember { mutableStateOf(Offset.Zero) }
    var deleteTargetRect by remember { mutableStateOf<Rect?>(null) }
    var cellHeightPx by remember { mutableStateOf(0f) }
    var itemGestureActive by remember { mutableStateOf(false) }
    var dragEdgeDir by remember { mutableStateOf(0) }
    var reorderDirty by remember { mutableStateOf(false) }
    var pressedKey by remember { mutableStateOf<String?>(null) }
    var lastEmptyTapAt by remember { mutableLongStateOf(0L) }
    val effects = LocalEffectsEnabled.current
    val slotBounds = remember { HashMap<Int, Rect>() }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val dirSign = if (rtl) -1f else 1f
    val gridState = rememberLazyGridState()
    val pageShift = remember { Animatable(0f) }
    var swipeDrag by remember { mutableFloatStateOf(0f) }
    var swipeSettleJob by remember { mutableStateOf<Job?>(null) }
    val gridScope = rememberCoroutineScope()
    var lastAnimatedPage by remember { mutableStateOf(page) }
    LaunchedEffect(page, dirSign) {
        if (page == lastAnimatedPage) return@LaunchedEffect
        val previous = lastAnimatedPage
        lastAnimatedPage = page
        if (!effects) {
            pageShift.snapTo(0f)
            return@LaunchedEffect
        }
        val direction = (if (page > previous) 1f else -1f) * dirSign
        pageShift.snapTo(direction * 0.10f)
        pageShift.animateTo(0f, tween(durationMillis = 150, easing = FastOutSlowInEasing))
    }
    val currentPage = rememberUpdatedState(page)
    val currentPageCount = rememberUpdatedState(pageCount)
    val pageStartNow = rememberUpdatedState(pageRanges.getOrNull(page)?.first ?: 0)
    val pageEndNow = rememberUpdatedState((pageRanges.getOrNull(page)?.last ?: -1) + 1)
    val launchNow = rememberUpdatedState(onLaunch)
    val longPressNow = rememberUpdatedState(onLongPress)
    val openFolderNow = rememberUpdatedState(onOpenFolder)
    val deleteFolderNow = rememberUpdatedState(onDeleteFolder)
    val removeNow = rememberUpdatedState(onRemove)
    val reorderNow = rememberUpdatedState(onReorder)
    val pageChangeNow = rememberUpdatedState(onPageChange)
    val openLeftNow = rememberUpdatedState(onOpenLeftPage)
    val leftDragProgressNow = rememberUpdatedState(onLeftDragProgress)
    val leftDragEndNow = rememberUpdatedState(onLeftDragEnd)
    val doubleTapEmptyNow = rememberUpdatedState(onDoubleTapEmpty)
    val emptyLongPressNow = rememberUpdatedState(onEmptyLongPress)
    val addPageNow = rememberUpdatedState(onAddPage)
    val dockRect = rememberUpdatedState(dockDropRect)
    val hoverToDock = rememberUpdatedState(onDockHover)
    val dropToDock = rememberUpdatedState(onDropToDock)
    val dropToFolder = rememberUpdatedState(onDropToFolder)
    val combineToFolder = rememberUpdatedState(onCombineToFolder)
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val rtlNow = rememberUpdatedState(rtl)
    val overlaySize = with(density) { 80.dp.toPx() }
    val edgeZonePx = with(density) { 24.dp.toPx() }
    val swipeThresholdPx = with(density) { 20.dp.toPx() }

    LaunchedEffect(items, reorderMode) {
        if (!reorderMode && draggingKey == null) order = items
    }

    LaunchedEffect(columns, rows, showLabels) {
        cellHeightPx = 0f
    }

    LaunchedEffect(dragEdgeDir, draggingKey) {
        val dir = dragEdgeDir
        if (dir != 0 && draggingKey != null) {
            delay(500L)
            if (dragEdgeDir == dir && draggingKey != null) {
                val current = currentPage.value
                val count = currentPageCount.value
                val target = current + dir
                if (target in 0 until count) {
                    pageChangeNow.value(target)
                } else if (dir > 0 && target == count && count < 6) {
                    addPageNow.value?.invoke()
                    pageChangeNow.value(target)
                }
                dragEdgeDir = 0
            }
        }
    }

    LaunchedEffect(combineKey, draggingKey) {
        val key = combineKey
        if (key != null && draggingKey != null) {
            delay(600L)
            if (combineKey == key && draggingKey != null) {
                combineArmed = true
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }

    fun clearDragState() {
        hoverToDock.value(false)
        dragActive = false
        draggingKey = null
        draggingItem = null
        deleteTargetRect = null
        itemGestureActive = false
        hoverFolderKey = null
        combineKey = null
        combineArmed = false
        dragEdgeDir = 0
        reorderDirty = false
        pressedKey = null
    }

    fun trimmedOrder(list: List<HomeItem>): List<HomeItem> = list.dropLastWhile { it is HomeItem.Gap }

    fun slotAtPointer(pointerRoot: Offset): Int? {
        val start = pageStartNow.value
        val end = pageEndNow.value
        for (g in start until end) {
            val rect = slotBounds[g] ?: continue
            if (rect.contains(pointerRoot)) return g
        }
        return null
    }

    fun swapSlots(fromGlobal: Int, toGlobal: Int) {
        if (fromGlobal < 0 || toGlobal < 0 || fromGlobal == toGlobal) return
        if (toGlobal >= order.size || fromGlobal >= order.size) return
        val list = order.toMutableList()
        val tmp = list[fromGlobal]
        list[fromGlobal] = list[toGlobal]
        list[toGlobal] = tmp
        order = list
        reorderDirty = true
    }

    fun moveToSlot(item: HomeItem, targetGlobal: Int) {
        val from = order.indexOfFirst { it.key == item.key }
        if (from < 0 || targetGlobal == from) return
        val list = order.toMutableList()
        list[from] = HomeItem.Gap("hole-" + UUID.randomUUID().toString())
        while (list.size <= targetGlobal) list.add(HomeItem.Gap("pad-" + UUID.randomUUID().toString()))
        list[targetGlobal] = item
        val clean = trimmedOrder(list)
        order = clean
        reorderNow.value(clean.map { it.token })
    }

    fun finishDrop(
        item: HomeItem,
        pointerRoot: Offset,
        overDock: Boolean,
        deleteRect: Rect?,
        combineTarget: HomeItem.App? = null
    ) {
        val myGlobal = order.indexOfFirst { it.key == item.key }
        val global = slotAtPointer(pointerRoot)
        val entry = global?.let { g -> order.getOrNull(g) ?: HomeItem.Gap("empty") }
        val aboveGrid = pointerRoot.y < containerOrigin.y
        val overDelete = deleteRect?.contains(pointerRoot) == true
        val slots = DockRules.MAX_APPS
        val dockSlot = dockRect.value?.let { rect ->
            if (rect.width > 0f) {
                (((pointerRoot.x - rect.left) / (rect.width / slots.toFloat())).toInt()).coerceIn(0, slots - 1)
            } else {
                0
            }
        } ?: 0
        when {
            overDock && item is HomeItem.App -> {
                val clean = trimmedOrder(order.filterNot { it.key == item.key })
                order = clean
                reorderNow.value(clean.map { it.token })
                dropToDock.value(item.app, dockSlot)
            }
            !allAppsMode && global == null && (overDelete || aboveGrid) -> {
                val clean = trimmedOrder(order.filterNot { it.key == item.key })
                order = clean
                when (item) {
                    is HomeItem.App -> removeNow.value(item.app)
                    is HomeItem.Folder -> deleteFolderNow.value(item.folder)
                    else -> Unit
                }
            }
            entry is HomeItem.Folder && item is HomeItem.App -> {
                val clean = trimmedOrder(order.filterNot { it.key == item.key })
                order = clean
                reorderNow.value(clean.map { it.token })
                dropToFolder.value(entry.folder, item.app)
            }
            combineTarget != null && item is HomeItem.App && combineTarget.key != item.key -> {
                val clean = trimmedOrder(order.filterNot { it.key == item.key })
                order = clean
                combineToFolder.value(combineTarget.app, item.app)
            }
            global != null && global != myGlobal -> {
                val target = order.getOrNull(global)
                if (target == null || target is HomeItem.Gap) {
                    moveToSlot(item, global)
                } else if (myGlobal >= 0) {
                    swapSlots(myGlobal, global)
                    val clean = trimmedOrder(order)
                    order = clean
                    reorderNow.value(clean.map { it.token })
                }
            }
            else -> {
                if (reorderDirty) {
                    val clean = trimmedOrder(order)
                    order = clean
                    reorderNow.value(clean.map { it.token })
                }
            }
        }
    }

    val swipeUp by rememberUpdatedState(onSwipeUp)
    val swipeDown by rememberUpdatedState(onSwipeDown)
    val swipeConnection = remember(density) {
        var accumulated = 0f
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || draggingKey != null) return Offset.Zero
                if (itemGestureActive || reorderMode) return Offset.Zero
                if (available.y < 0f && !gridState.canScrollForward) {
                    accumulated += available.y
                    if (accumulated < -swipeThresholdPx) {
                        accumulated = 0f
                        swipeUp()
                    }
                    return Offset(0f, available.y)
                }
                if (available.y > 0f && !gridState.canScrollBackward) {
                    accumulated += available.y
                    if (accumulated > swipeThresholdPx) {
                        accumulated = 0f
                        swipeDown()
                    }
                    return Offset(0f, available.y)
                }
                accumulated = 0f
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                accumulated = 0f
                return Velocity.Zero
            }
        }
    }

    suspend fun AwaitPointerEventScope.runDrag(
        pointerId: PointerId,
        item: HomeItem,
        startPointerRoot: Offset,
        dragBase: Offset,
        startActive: Boolean
    ) {
        var pointerRoot = startPointerRoot
        var lastOverDock = false
        var moved = startActive
        var movedDistance = if (startActive) Float.MAX_VALUE else 0f
        val slop = viewConfiguration.touchSlop
        itemGestureActive = true
        dragActive = startActive
        reorderDirty = false
        pressedKey = null
        draggingKey = item.key
        draggingItem = item
        dragLocal = dragBase
        dragEdgeDir = 0
        hoverFolderKey = null
        combineKey = null
        combineArmed = false
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        try {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                if (!change.pressed) {
                    change.consume()
                    break
                }
                val delta = Offset(
                    change.position.x - change.previousPosition.x,
                    change.position.y - change.previousPosition.y
                )
                change.consume()
                if (delta != Offset.Zero) {
                    movedDistance += delta.getDistance()
                    if (movedDistance > slop) {
                        moved = true
                        if (!dragActive) dragActive = true
                    }
                    pointerRoot += delta
                    dragLocal = dragBase + (pointerRoot - startPointerRoot)
                    val myGlobal = order.indexOfFirst { it.key == item.key }
                    val slot = slotAtPointer(pointerRoot)
                    val entry = slot?.let { g -> order.getOrNull(g) }
                    val folderKey = if (item is HomeItem.App && entry is HomeItem.Folder) entry.key else null
                    if (folderKey != hoverFolderKey) hoverFolderKey = folderKey
                    val appKey = if (item is HomeItem.App && entry is HomeItem.App && entry.key != item.key) {
                        entry.key
                    } else {
                        null
                    }
                    if (appKey != combineKey) {
                        combineKey = appKey
                        combineArmed = false
                    }
                    if (dragActive && slot != null && slot != myGlobal && myGlobal >= 0) {
                        val target = order.getOrNull(slot)
                        if (target != null && target !is HomeItem.Gap) {
                            val overFolder = item is HomeItem.App && target is HomeItem.Folder
                            val waitingForCombine = item is HomeItem.App && target is HomeItem.App
                            if (!overFolder && !waitingForCombine) swapSlots(myGlobal, slot)
                        }
                    }
                    val overDock = item is HomeItem.App && dockRect.value?.contains(pointerRoot) == true
                    if (overDock != lastOverDock) {
                        lastOverDock = overDock
                        hoverToDock.value(overDock)
                    }
                    val rightEdge = containerOrigin.x + containerSize.width
                    val rawDir = when {
                        pointerRoot.x > rightEdge - edgeZonePx -> 1
                        pointerRoot.x < containerOrigin.x + edgeZonePx -> -1
                        else -> 0
                    }
                    val dir = rawDir * (if (rtlNow.value) -1 else 1)
                    if (dir != dragEdgeDir) dragEdgeDir = dir
                }
            }
            if (moved) {
                val combineTarget = if (combineArmed && combineKey != null) {
                    val g = slotAtPointer(pointerRoot)
                    val e = g?.let { order.getOrNull(it) }
                    if (e is HomeItem.App && e.key == combineKey && e.key != item.key) e else null
                } else {
                    null
                }
                finishDrop(item, pointerRoot, lastOverDock, deleteTargetRect, combineTarget)
            } else {
                val myGlobal = order.indexOfFirst { it.key == item.key }
                val anchor = myGlobal.takeIf { it >= 0 }?.let { g ->
                    slotBounds[g]
                }
                when (item) {
                    is HomeItem.App -> longPressNow.value(item.app, anchor)
                    is HomeItem.Folder -> openFolderNow.value(item.folder)
                    else -> Unit
                }
            }
        } finally {
            if (draggingKey == item.key) clearDragState()
        }
    }

    Box(
        modifier = modifier
            .onGloballyPositioned {
                val rect = it.boundsInRoot()
                containerOrigin = rect.topLeft
                containerSize = IntSize(rect.width.toInt(), rect.height.toInt())
            }
            .pointerInput(reorderMode, editingLocked, dirSign) {
                val pageThreshold = 56.dp.toPx()
                awaitEachGesture {
                    try {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val pointerId = down.id
                    val downRoot = containerOrigin + down.position
                    val startGlobal = slotAtPointer(downRoot)
                    val startEntry = startGlobal?.let { g -> order.getOrNull(g) }
                    val startItem: HomeItem? = when (startEntry) {
                        is HomeItem.App -> startEntry
                        is HomeItem.Folder -> startEntry
                        else -> null
                    }
                    if (startItem != null) pressedKey = startItem.key
                    val slop = viewConfiguration.touchSlop
                    if (reorderMode) {
                        if (startItem == null) return@awaitEachGesture
                        val startLocal = down.position
                        var total = Offset.Zero
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: return@awaitEachGesture
                            if (!change.pressed) return@awaitEachGesture
                            total += Offset(
                                change.position.x - change.previousPosition.x,
                                change.position.y - change.previousPosition.y
                            )
                            if (total.getDistance() > slop) {
                                change.consume()
                                val pointerLocal = startLocal + total
                                val pointerRoot = containerOrigin + pointerLocal
                                val dragBase = pointerLocal - Offset(overlaySize / 2f, overlaySize / 2f)
                                runDrag(pointerId, startItem, pointerRoot, dragBase, startActive = true)
                                return@awaitEachGesture
                            }
                        }
                    }
                    val longPressTimeout = viewConfiguration.longPressTimeoutMillis
                    var totalX = 0f
                    var totalY = 0f
                    val early = withTimeoutOrNull(longPressTimeout) {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == pointerId }
                            if (change == null || !change.pressed) return@withTimeoutOrNull "up"
                            if (change.isConsumed) return@withTimeoutOrNull "consumed"
                            totalX += change.position.x - change.previousPosition.x
                            totalY += change.position.y - change.previousPosition.y
                            if (abs(totalX) > slop || abs(totalY) > slop) {
                                return@withTimeoutOrNull if (abs(totalX) > abs(totalY)) "swipe" else "vertical"
                            }
                        }
                        @Suppress("UNREACHABLE_CODE") "timeout"
                    }
                    when (early) {
                        "up" -> {
                            if (startItem != null) {
                                when (startItem) {
                                    is HomeItem.App -> launchNow.value(startItem.app)
                                    is HomeItem.Folder -> openFolderNow.value(startItem.folder)
                                    else -> Unit
                                }
                            } else {
                                val callback = doubleTapEmptyNow.value
                                if (callback != null) {
                                    val now = SystemClock.uptimeMillis()
                                    if (now - lastEmptyTapAt <= 350L) {
                                        lastEmptyTapAt = 0L
                                        callback()
                                    } else {
                                        lastEmptyTapAt = now
                                    }
                                }
                            }
                            return@awaitEachGesture
                        }
                        "vertical", "consumed" -> return@awaitEachGesture
                        "swipe" -> {
                            var dx = totalX * dirSign
                            var handled = false
                            var dashboardDragging = false
                            val maxDrag = (containerSize.width * 0.42f).coerceAtLeast(1f)
                            val widthPx = containerSize.width.toFloat().coerceAtLeast(1f)
                            fun isDashboardDir(value: Float): Boolean =
                                value > 0f && currentPage.value == 0 && openLeftNow.value != null
                            fun applyDrag(value: Float) {
                                if (isDashboardDir(value)) {
                                    dashboardDragging = true
                                    swipeDrag = 0f
                                    leftDragProgressNow.value((value / widthPx).coerceIn(0f, 1f))
                                    return
                                }
                                val canFollow = if (value < 0f) {
                                    currentPage.value + 1 < currentPageCount.value
                                } else {
                                    currentPage.value > 0
                                }
                                val clamped = value.coerceIn(-maxDrag, maxDrag)
                                swipeDrag = if (canFollow) clamped * dirSign else clamped * 0.22f * dirSign
                            }
                            fun finishDashboard(commit: Boolean) {
                                dashboardDragging = false
                                leftDragEndNow.value(commit)
                            }
                            fun fire(direction: Float) {
                                if (direction < 0f) {
                                    val next = currentPage.value + 1
                                    if (next < currentPageCount.value) pageChangeNow.value(next)
                                } else {
                                    val prev = currentPage.value - 1
                                    if (prev >= 0) pageChangeNow.value(prev) else openLeftNow.value?.invoke()
                                }
                            }
                            swipeSettleJob?.cancel()
                            swipeDrag = 0f
                            applyDrag(dx)
                            if (dx <= -pageThreshold) {
                                handled = true
                                swipeDrag = 0f
                                fire(-1f)
                            } else if (dx >= pageThreshold) {
                                handled = true
                                swipeDrag = 0f
                                if (isDashboardDir(dx)) {
                                    leftDragProgressNow.value((dx / widthPx).coerceIn(0f, 1f))
                                    finishDashboard(true)
                                } else {
                                    fire(1f)
                                }
                            }
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                if (!change.pressed) break
                                val deltaX = change.position.x - change.previousPosition.x
                                change.consume()
                                if (!handled) {
                                    dx += deltaX * dirSign
                                    if (dx <= -pageThreshold) {
                                        handled = true
                                        swipeDrag = 0f
                                        fire(-1f)
                                    } else if (dx >= pageThreshold) {
                                        handled = true
                                        swipeDrag = 0f
                                        if (isDashboardDir(dx)) {
                                            finishDashboard(true)
                                        } else {
                                            fire(1f)
                                        }
                                    } else {
                                        applyDrag(dx)
                                    }
                                }
                            }
                            if (dashboardDragging && !handled) {
                                finishDashboard(false)
                            } else if (!handled) {
                                val start = swipeDrag
                                swipeSettleJob = gridScope.launch {
                                    val anim = Animatable(start)
                                    anim.animateTo(0f, tween(durationMillis = 200, easing = FastOutSlowInEasing)) {
                                        swipeDrag = value
                                    }
                                }
                            }
                            return@awaitEachGesture
                        }
                    }
                    if (startItem == null) {
                        val pressedChange = currentEvent.changes.firstOrNull { it.id == pointerId }
                        if (!editingLocked && pressedChange != null && pressedChange.pressed) {
                            emptyLongPressNow.value?.invoke(containerOrigin + pressedChange.position)
                        }
                        return@awaitEachGesture
                    }
                    if (editingLocked) return@awaitEachGesture
                    val startSlot = startGlobal ?: return@awaitEachGesture
                    val pressedChange = currentEvent.changes.firstOrNull { it.id == pointerId }
                    if (pressedChange == null || !pressedChange.pressed) return@awaitEachGesture
                    val tileRect = slotBounds[startSlot] ?: return@awaitEachGesture
                    val startPointerRoot = containerOrigin + pressedChange.position
                    val dragBase = tileRect.topLeft - containerOrigin + Offset(
                        (tileRect.width - overlaySize) / 2f,
                        (tileRect.height - overlaySize) / 2f
                    )
                    runDrag(pointerId, startItem, startPointerRoot, dragBase, startActive = false)
                    } finally {
                        pressedKey = null
                    }
                }
            }
    ) {
        val pageStart = pageRanges.getOrNull(page)?.first ?: 0
        val pageRange = pageRanges.getOrNull(page)
        val displayItems: List<HomeItem> = if (pageRange != null) {
            order.subList(pageRange.first, (pageRange.last + 1).coerceAtMost(order.size))
        } else {
            emptyList()
        }
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(columns),
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(swipeConnection)
                .graphicsLayer {
                    translationX = pageShift.value * containerSize.width.toFloat() + swipeDrag
                },
            contentPadding = PaddingValues(vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            userScrollEnabled = !reorderMode
        ) {
            if (reorderMode) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "reorder-header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.home_drag_hint),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        if (onAddPage != null && pageCount < 6) {
                            TextButton(onClick = {
                                onAddPage.invoke()
                                onPageChange(page + 1)
                            }) {
                                Text(stringResource(R.string.home_add_page))
                            }
                        }
                        TextButton(onClick = onDoneReorder) { Text(stringResource(R.string.settings_done)) }
                    }
                }
            }
            itemsIndexed(
                items = displayItems,
                key = { _, entry -> entry.key },
                span = { _, entry ->
                    GridItemSpan(if (entry is HomeItem.Folder && entry.folder.large) 2 else 1)
                }
            ) { local, entry ->
                if (entry is HomeItem.Gap) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(
                                if (cellHeightPx > 0f) with(density) { cellHeightPx.toDp() }
                                else if (showLabels) 89.dp else 68.dp
                            )
                            .onGloballyPositioned { slotBounds[pageStart + local] = it.boundsInRoot() }
                    )
                } else {
                    val folderDescription = if (entry is HomeItem.Folder) {
                        stringResource(R.string.home_folder_description, entry.folder.name)
                    } else ""
                    val highlightedFolder = entry is HomeItem.Folder && hoverFolderKey == entry.key
                    val highlightedCombine = entry is HomeItem.App && combineKey == entry.key
                    val highlighted = highlightedFolder || highlightedCombine
                    val combineArmedNow = highlightedCombine && combineArmed
                    val pressed = pressedKey == entry.key && draggingKey == null
                    val pressScale by animateFloatAsState(
                        targetValue = if (effects && pressed) 0.93f else 1f,
                        animationSpec = tween(durationMillis = 110),
                        label = "tilePressScale"
                    )
                    val tileModifier = Modifier
                        .onGloballyPositioned {
                            val rect = it.boundsInRoot()
                            slotBounds[pageStart + local] = rect
                            if (cellHeightPx == 0f) cellHeightPx = it.size.height.toFloat()
                        }
                        .semantics {
                            when (entry) {
                                is HomeItem.App -> {
                                    contentDescription = entry.app.label
                                    onClick { launchNow.value(entry.app); true }
                                    onLongClick {
                                        val g = order.indexOfFirst { it.key == entry.key }
                                        val anchor = if (g >= 0) slotBounds[g] else null
                                        longPressNow.value(entry.app, anchor)
                                        true
                                    }
                                }
                                is HomeItem.Folder -> {
                                    contentDescription = folderDescription
                                    onClick { openFolderNow.value(entry.folder); true }
                                    onLongClick { openFolderNow.value(entry.folder); true }
                                }
                                else -> Unit
                            }
                        }
                    Box(
                        modifier = tileModifier
                            .then(
                                if (highlighted) {
                                    Modifier.border(
                                        if (combineArmedNow) 3.dp else 2.dp,
                                        MaterialTheme.colorScheme.primary.copy(
                                            alpha = if (highlightedCombine && !combineArmedNow) 0.55f else 1f
                                        ),
                                        RoundedCornerShape(22.dp)
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .graphicsLayer {
                                alpha = if (dragActive && draggingKey == entry.key) 0f else 1f
                                scaleX = pressScale
                                scaleY = pressScale
                            }
                    ) {
                        ItemContent(
                            item = entry,
                            allApps = allApps,
                            showLabels = showLabels,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
        if (!allAppsMode && dragActive && draggingKey != null) {
            val deleteLiftY = if (containerOrigin.y > with(density) { 140.dp.toPx() }) {
                (-72).dp
            } else {
                0.dp
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = deleteLiftY)
                    .padding(top = 4.dp)
                    .size(76.dp)
                    .zIndex(3f)
                    .clip(CircleShape)
                    .background(Color(0xFFD64545))
                    .onGloballyPositioned { deleteTargetRect = it.boundsInRoot() },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("×", color = Color.White, fontSize = 30.sp)
                    Text(stringResource(R.string.folder_delete_action), color = Color.White, fontSize = 10.sp)
                }
            }
        }
        if (dragActive) draggingItem?.let { dragged ->
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            dragLocal.x.roundToInt(),
                            dragLocal.y.roundToInt()
                        )
                    }
                    .size(80.dp)
                    .zIndex(2f)
                    .graphicsLayer {
                        val lift = if (effects) 1.15f else 1.05f
                        scaleX = lift
                        scaleY = lift
                        shadowElevation = with(density) { if (effects) 16.dp.toPx() else 4.dp.toPx() }
                        shape = RoundedCornerShape(16.dp)
                        clip = false
                    }
            ) {
                ItemContent(
                    item = dragged,
                    allApps = allApps,
                    showLabels = false,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun ItemContent(
    item: HomeItem,
    allApps: List<AppInfo>,
    showLabels: Boolean,
    modifier: Modifier = Modifier
) {
    when (item) {
        is HomeItem.App -> TileContent(
            app = item.app,
            showLabel = showLabels,
            modifier = modifier
        )
        is HomeItem.Folder -> FolderTile(
            folder = item.folder,
            apps = allApps,
            modifier = modifier,
            showLabel = showLabels,
            interactive = false
        )
        is HomeItem.Gap -> Box(modifier = modifier)
    }
}

@Composable
private fun TileContent(
    app: AppInfo,
    showLabel: Boolean = true,
    modifier: Modifier = Modifier
) {
    val iconScale = LocalIconScale.current
    val labelScale = LocalLabelScale.current
    val badgeCount = LocalNotificationBadges.current[app.packageName] ?: 0
    val locked = app.packageName in LocalLockedPackages.current
    Column(
        modifier = modifier.padding(vertical = if (showLabel) 8.dp else 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.Center) {
            Image(
                bitmap = app.icon,
                contentDescription = null,
                modifier = Modifier
                    .size((56 * iconScale).dp)
                    .clip(RoundedCornerShape(18.dp))
            )
            if (badgeCount > 0) {
                NotificationBadge(
                    count = badgeCount,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 2.dp, y = (-2).dp)
                )
            }
            if (locked) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = (-2).dp, y = 2.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color(0xCC000000)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }
        if (showLabel) {
            Text(
                text = app.label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = (11 * labelScale).sp,
                    shadow = Shadow(Color.Black.copy(alpha = 0.7f), Offset(0f, 1.5f), 6f)
                ),
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 5.dp)
            )
        }
    }
}
