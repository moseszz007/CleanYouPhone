package com.gathin.phonehome.ui.components

import com.gathin.phonehome.ui.theme.ScrimStrong
import com.gathin.phonehome.ui.theme.DangerRed
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.os.Build
import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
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
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import com.gathin.phonehome.R
import androidx.compose.ui.graphics.luminance
import com.gathin.phonehome.data.AppInfo
import com.gathin.phonehome.data.model.DockRules
import com.gathin.phonehome.data.model.FolderData
import com.gathin.phonehome.data.model.GridPaging
import com.gathin.phonehome.data.model.GridPlacement
import com.gathin.phonehome.data.model.HomeAppWidget
import com.gathin.phonehome.data.model.HomeItem
import com.gathin.phonehome.data.model.HomeParallax
import com.gathin.phonehome.data.model.WidgetResize
import com.gathin.phonehome.data.model.WidgetSpan
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeGrid(
    items: List<HomeItem>,
    allApps: List<AppInfo>,
    columns: Int,
    modifier: Modifier = Modifier,
    rows: Int = 2,
    fullRows: Int = rows,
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
    dockDropRect: (() -> Rect?)? = null,
    dockSlots: (() -> List<Rect>)? = null,
    onDockHover: (Boolean) -> Unit = {},
    onDropToDock: (AppInfo, Int?) -> Unit = { _, _ -> },
    onDropToFolder: (FolderData, AppInfo) -> Unit = { _, _ -> },
    onCombineToFolder: (AppInfo, AppInfo) -> Unit = { _, _ -> },
    appWidgetHost: AppWidgetHost? = null,
    widgetActions: HomeWidgetActions = HomeWidgetActions(),
    onDragOverlayChanged: ((Boolean) -> Unit)? = null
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
    val pageRanges = remember(order, columns, rows, fullRows) {
        GridPaging.pageRanges(order, columns, rows, fullRows)
    }
    var draggingKey by remember { mutableStateOf<String?>(null) }
    var dragActive by remember { mutableStateOf(false) }
    var draggingItem by remember { mutableStateOf<HomeItem?>(null) }
    var hoverFolderKey by remember { mutableStateOf<String?>(null) }
    var combineKey by remember { mutableStateOf<String?>(null) }
    var combineArmed by remember { mutableStateOf(false) }
    var folderDropKey by remember { mutableStateOf<String?>(null) }
    var folderDropArmed by remember { mutableStateOf(false) }
    var containerOrigin by remember { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var dragLocal by remember { mutableStateOf(Offset.Zero) }
    var deleteTargetRect by remember { mutableStateOf<Rect?>(null) }
    var infoTargetRect by remember { mutableStateOf<Rect?>(null) }
    var uninstallTargetRect by remember { mutableStateOf<Rect?>(null) }
    val quickActions = LocalHomeQuickActions.current
    val pinchEdit = LocalHomePinchEdit.current
    val lockedDesktopHint = LocalLockedDesktopHint.current
    var cellHeightPx by remember { mutableFloatStateOf(0f) }
    var itemGestureActive by remember { mutableStateOf(false) }
    var dragEdgeDir by remember { mutableIntStateOf(0) }
    var reorderDirty by remember { mutableStateOf(false) }
    var pressedKey by remember { mutableStateOf<String?>(null) }
    var lastEmptyTapAt by remember { mutableLongStateOf(0L) }
    val effects = LocalEffectsEnabled.current
    val parallax = LocalHomePageParallax.current
    val widgetShiftPx = LocalHomeWidgetShiftPx.current
    val slotBounds = remember { HashMap<Int, Rect>() }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val dirSign = if (rtl) -1f else 1f
    var swipeDrag by remember { mutableFloatStateOf(0f) }
    var swipeSettleJob by remember { mutableStateOf<Job?>(null) }
    var returnJob by remember { mutableStateOf<Job?>(null) }
    // When dragging, the page content slides down to make room for the quick targets at the top
    // so the buttons sit ABOVE the icons and never cover them.
    val quickInset by animateDpAsState(
        // Edit mode has no quick targets: the page content doesn't shift there.
        targetValue = if (dragActive && draggingKey != null && !reorderMode) 68.dp else 0.dp,
        animationSpec = tween(durationMillis = 140),
        label = "quickTargetInset"
    )
    // While dragging, the grid layer (quick targets + dragged icon) must be drawn above the widget overlay.
    val dragOverlayActive = dragActive && draggingKey != null && !reorderMode
    LaunchedEffect(dragOverlayActive) { onDragOverlayChanged?.invoke(dragOverlayActive) }
    DisposableEffect(Unit) {
        onDispose { onDragOverlayChanged?.invoke(false) }
    }
    // Smooth stock-like entry into edit mode (grid gently zooms in from 0.94).
    val editScale = remember { Animatable(1f) }
    LaunchedEffect(reorderMode) {
        if (reorderMode) {
            editScale.snapTo(0.94f)
            editScale.animateTo(1f, tween(durationMillis = 200, easing = FastOutSlowInEasing))
        } else {
            editScale.snapTo(1f)
        }
    }
    val gridScope = rememberCoroutineScope()
    val currentPage = rememberUpdatedState(page)
    val currentPageCount = rememberUpdatedState(pageCount)
    val pageStartNow = rememberUpdatedState(pageRanges.getOrNull(page)?.first ?: 0)
    val pageEndNow = rememberUpdatedState((pageRanges.getOrNull(page)?.last ?: -1) + 1)
    val launchNow = rememberUpdatedState(onLaunch)
    val longPressNow = rememberUpdatedState(onLongPress)
    val editSelectionNow = rememberUpdatedState(LocalEditSelection.current)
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
    val dockRect = dockDropRect
    val dockSlotRects = dockSlots
    val hoverToDock = rememberUpdatedState(onDockHover)
    val dropToDock = rememberUpdatedState(onDropToDock)
    val dropToFolder = rememberUpdatedState(onDropToFolder)
    val combineToFolder = rememberUpdatedState(onCombineToFolder)
    val widgetActionsNow = rememberUpdatedState(widgetActions)
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val rtlNow = rememberUpdatedState(rtl)
    val currentColumns = rememberUpdatedState(columns)
    val currentRows = rememberUpdatedState(if (page == 0) rows else fullRows)
    val gridContext = LocalContext.current
    val widgetManager = remember { AppWidgetManager.getInstance(gridContext) }
    var resizePreview by remember { mutableStateOf<WidgetResizePreview?>(null) }
    val spacingPx = with(density) { 8.dp.toPx() }
    val overlaySize = with(density) { 80.dp.toPx() }
    val edgeZonePx = with(density) { 24.dp.toPx() }
    val swipeThresholdPx = with(density) { 20.dp.toPx() }
    val resizeHandleHitPx = with(density) { 44.dp.toPx() }

    fun widgetResizable(widget: HomeAppWidget): Boolean {
        val info = runCatching { widgetManager.getAppWidgetInfo(widget.id) }.getOrNull() ?: return false
        return info.resizeMode != 0
    }

    fun reportParallax(dragPx: Float, pageIndex: Int = currentPage.value) {
        parallax.position = HomeParallax.fraction(
            page = pageIndex,
            dragPx = dragPx,
            widthPx = containerSize.width.toFloat(),
            rtl = rtlNow.value
        )
    }

    LaunchedEffect(page) {
        if (swipeDrag == 0f) parallax.position = page.toFloat()
    }

    LaunchedEffect(items, reorderMode) {
        if (!reorderMode && draggingKey == null) order = items
    }

    LaunchedEffect(columns, rows, fullRows, showLabels) {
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
            // Long deliberate hover (~1 s) before two apps merge into a folder. A quick drop
            // while swapping icons therefore swaps them instead of accidentally creating a folder.
            delay(1000L)
            if (combineKey == key && draggingKey != null) {
                combineArmed = true
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }

    LaunchedEffect(folderDropKey, draggingKey) {
        val key = folderDropKey
        if (key != null && draggingKey != null) {
            delay(550L)
            if (folderDropKey == key && draggingKey != null) {
                folderDropArmed = true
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
        infoTargetRect = null
        uninstallTargetRect = null
        itemGestureActive = false
        hoverFolderKey = null
        combineKey = null
        combineArmed = false
        folderDropKey = null
        folderDropArmed = false
        dragEdgeDir = 0
        reorderDirty = false
        pressedKey = null
    }

    fun trimmedOrder(list: List<HomeItem>): List<HomeItem> = list.dropLastWhile { it is HomeItem.Gap }

    /**
     * Replaces an item with an empty cell instead of removing it, so the remaining icons keep
     * their positions (stock launcher edit-mode behaviour). The cell can be cleaned later with
     * "Убрать пустые ячейки".
     */
    fun leavingHole(list: List<HomeItem>, key: String): List<HomeItem> {
        if (list.none { it.key == key }) return trimmedOrder(list)
        return trimmedOrder(list.map {
            if (it.key == key) HomeItem.Gap("hole-" + UUID.randomUUID().toString()) else it
        })
    }

    fun slotRectFor(g: Int): Rect? {
        val base = slotBounds[g] ?: return null
        val item = order.getOrNull(g)
        return if (item is HomeItem.Folder && item.folder.large && cellHeightPx > 0f) {
            val fullHeight = 2 * cellHeightPx + spacingPx
            if (base.height < fullHeight) {
                Rect(base.left, base.top, base.right, base.top + fullHeight)
            } else {
                base
            }
        } else {
            base
        }
    }

    fun slotAtPoint(pointRoot: Offset): Int? {
        val start = pageStartNow.value
        val end = pageEndNow.value
        for (g in start until end) {
            val rect = slotRectFor(g) ?: continue
            if (rect.contains(pointRoot)) return g
        }
        return null
    }

    /**
     * Folder hit-test for the dragged icon CENTER with an enlarged zone (1.3x the folder bounds)
     * so folders are easy to hit, like in stock launchers. Returns the folder item or null.
     */
    fun folderAtPoint(pointRoot: Offset): HomeItem.Folder? {
        val start = pageStartNow.value
        val end = pageEndNow.value
        var best: HomeItem.Folder? = null
        var bestArea = Float.MAX_VALUE
        for (g in start until end) {
            val item = order.getOrNull(g) as? HomeItem.Folder ?: continue
            val rect = slotRectFor(g) ?: continue
            val hit = DragMath.folderHitRect(rect)
            if (hit.contains(pointRoot)) {
                val area = rect.width * rect.height
                if (area < bestArea) {
                    bestArea = area
                    best = item
                }
            }
        }
        return best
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

    /**
     * Applies the drop using the CENTER of the dragged icon (not the finger position).
     * Returns true when the drop was consumed/applied; false means the drag is cancelled and
     * the icon must return to its original slot.
     */
    fun finishDrop(
        item: HomeItem,
        centerRoot: Offset,
        overDock: Boolean,
        deleteRect: Rect?,
        combineTarget: HomeItem.App? = null,
        folderTarget: HomeItem.Folder? = null,
        hoverFolderUnarmed: Boolean = false
    ): Boolean {
        // Quick targets ("О приложении" / "Удалить") exist only in normal drag mode; edit mode
        // uses the bottom edit panel instead and must not react to stale target rectangles.
        if (item is HomeItem.App && !reorderMode) {
            if (infoTargetRect?.contains(centerRoot) == true) {
                quickActions.onAppInfo(item.app)
                return true
            }
            if (uninstallTargetRect?.contains(centerRoot) == true) {
                quickActions.onUninstall(item.app)
                return true
            }
        }
        val myGlobal = order.indexOfFirst { it.key == item.key }
        val global = slotAtPoint(centerRoot)
        val aboveGrid = centerRoot.y < containerOrigin.y
        val overDelete = !reorderMode && deleteRect?.contains(centerRoot) == true
        val slots = DockRules.MAX_APPS
        val slotRects = dockSlotRects?.invoke().orEmpty()
        val dockSlot = if (slotRects.isNotEmpty()) {
            slotRects.indices.minByOrNull { i -> abs(slotRects[i].center.x - centerRoot.x) } ?: 0
        } else {
            dockRect?.invoke()?.let { rect ->
                if (rect.width > 0f) {
                    (((centerRoot.x - rect.left) / (rect.width / slots.toFloat())).toInt()).coerceIn(0, slots - 1)
                } else {
                    0
                }
            } ?: 0
        }
        // An unarmed folder hover is not a valid drop: cancel and let the icon fly back.
        if (hoverFolderUnarmed && item is HomeItem.App) return false
        when {
            overDock && item is HomeItem.App -> {
                val clean = leavingHole(order, item.key)
                order = clean
                reorderNow.value(clean.map { it.token })
                dropToDock.value(item.app, dockSlot)
                return true
            }
            !allAppsMode && (overDelete || (global == null && aboveGrid)) -> {
                val clean = leavingHole(order, item.key)
                order = clean
                reorderNow.value(clean.map { it.token })
                when (item) {
                    is HomeItem.App -> removeNow.value(item.app)
                    is HomeItem.Folder -> deleteFolderNow.value(item.folder)
                    is HomeItem.AppWidget -> widgetActionsNow.value.onDelete(item.widget)
                    else -> Unit
                }
                return true
            }
            folderTarget != null && item is HomeItem.App -> {
                val clean = leavingHole(order, item.key)
                order = clean
                reorderNow.value(clean.map { it.token })
                dropToFolder.value(folderTarget.folder, item.app)
                return true
            }
            combineTarget != null && item is HomeItem.App && combineTarget.key != item.key -> {
                val clean = leavingHole(order, item.key)
                order = clean
                reorderNow.value(clean.map { it.token })
                combineToFolder.value(combineTarget.app, item.app)
                return true
            }
            global != null && global != myGlobal -> {
                val target = order.getOrNull(global)
                if (target == null || target is HomeItem.Gap) {
                    moveToSlot(item, global)
                    return true
                } else if (myGlobal >= 0) {
                    swapSlots(myGlobal, global)
                    val clean = trimmedOrder(order)
                    order = clean
                    reorderNow.value(clean.map { it.token })
                    return true
                } else {
                    return false
                }
            }
            else -> {
                // Dropped back on its own cell: nothing to change, no fly-back needed.
                if (global != null && global == myGlobal) return true
                return false
            }
        }
    }

    val swipeUp by rememberUpdatedState(onSwipeUp)
    val swipeDown by rememberUpdatedState(onSwipeDown)

    /** Animates a cancelled drag's overlay smoothly back to its original slot, then reveals it. */
    fun startReturnAnimation(targetLocal: Offset) {
        returnJob?.cancel()
        val from = dragLocal
        returnJob = gridScope.launch {
            if (effects && (targetLocal - from).getDistance() > 0.5f) {
                val anim = Animatable(0f)
                anim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing)
                ) {
                    dragLocal = Offset(
                        from.x + (targetLocal.x - from.x) * value,
                        from.y + (targetLocal.y - from.y) * value
                    )
                }
            } else {
                dragLocal = targetLocal
            }
            clearDragState()
            returnJob = null
        }
    }

    suspend fun AwaitPointerEventScope.runDrag(
        pointerId: PointerId,
        item: HomeItem,
        startPointerRoot: Offset,
        itemCenterRoot: Offset,
        startActive: Boolean
    ) {
        var pointerRoot = startPointerRoot
        var lastOverDock = false
        val slop = viewConfiguration.touchSlop
        // Vector from the icon center to the finger at grab time. Preserved for the whole drag
        // so the icon moves exactly with the finger without jumping to its tip.
        val grabOffset = DragMath.grabOffset(startPointerRoot, itemCenterRoot)
        val originalOrder = order
        val originalGlobal = order.indexOfFirst { it.key == item.key }
        val startPage = currentPage.value
        val startCenterRoot = itemCenterRoot
        var active = false
        var returning = false

        fun centerRootNow(): Offset = DragMath.dragCenter(pointerRoot, grabOffset)

        fun localForCenter(centerRoot: Offset): Offset =
            DragMath.overlayTopLeft(centerRoot, containerOrigin, overlaySize)

        fun activateDrag() {
            if (active) return
            active = true
            itemGestureActive = true
            dragActive = true
            reorderDirty = false
            pressedKey = null
            draggingKey = item.key
            draggingItem = item
            dragLocal = localForCenter(centerRootNow())
            dragEdgeDir = 0
            hoverFolderKey = null
            combineKey = null
            combineArmed = false
            folderDropKey = null
            folderDropArmed = false
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }

        fun fireLongPress() {
            val anchor = originalGlobal.takeIf { it >= 0 }?.let { g -> slotBounds[g] }
            when (item) {
                is HomeItem.App -> longPressNow.value(item.app, anchor)
                is HomeItem.Folder -> openFolderNow.value(item.folder)
                is HomeItem.AppWidget -> widgetActionsNow.value.onLongPress(item.widget, anchor)
                else -> Unit
            }
        }

        fun returnToOrigin(): Boolean {
            order = originalOrder
            reorderDirty = false
            hoverFolderKey = null
            combineKey = null
            combineArmed = false
            folderDropKey = null
            folderDropArmed = false
            hoverToDock.value(false)
            val targetCenterRoot = slotBounds[originalGlobal]?.center ?: startCenterRoot
            val targetLocal = localForCenter(targetCenterRoot)
            if (currentPage.value != startPage) pageChangeNow.value(startPage)
            // Animate from the non-restricted grid scope; keep the overlay visible until done.
            startReturnAnimation(targetLocal)
            return true
        }

        try {
            if (startActive) {
                activateDrag()
            } else {
                // Long press reached: arm the gesture, but do not start dragging until the finger
                // actually moves past touch slop (prevents accidental grabs on a hold/tap).
                var movedDistance = 0f
                var released = false
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                    if (!change.pressed) {
                        change.consume()
                        released = true
                        break
                    }
                    val delta = Offset(
                        change.position.x - change.previousPosition.x,
                        change.position.y - change.previousPosition.y
                    )
                    change.consume()
                    if (delta != Offset.Zero) {
                        pointerRoot += delta
                        movedDistance += delta.getDistance()
                        if (movedDistance > slop) {
                            activateDrag()
                            break
                        }
                    }
                }
                if (!active) {
                    if (released) fireLongPress()
                    return
                }
            }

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
                if (delta == Offset.Zero) continue
                pointerRoot += delta
                // All targeting is computed from the CENTER of the dragged icon, not the finger.
                val center = centerRootNow()
                dragLocal = localForCenter(center)
                val myGlobal = order.indexOfFirst { it.key == item.key }
                val folderHit = if (item is HomeItem.App) folderAtPoint(center) else null
                if (folderHit != null) {
                    hoverFolderKey = folderHit.key
                    if (folderDropKey != folderHit.key) {
                        folderDropKey = folderHit.key
                        // Edit mode is explicit: dropping into a folder works immediately there.
                        folderDropArmed = reorderMode
                    }
                    combineKey = null
                    combineArmed = false
                } else {
                    if (hoverFolderKey != null) hoverFolderKey = null
                    folderDropKey = null
                    folderDropArmed = false
                    // No live swaps while moving: only the final drop position is applied, so a
                    // fast drag across the grid never churns through intermediate cells.
                    val slot = slotAtPoint(center)
                    val target = slot?.let { g -> order.getOrNull(g) }
                    if (item is HomeItem.App && target is HomeItem.App && target.key != item.key) {
                        if (combineKey != target.key) {
                            combineKey = target.key
                            // Folder creation always needs a deliberate ~1 s hover (also in edit
                            // mode), so dropping on another icon normally swaps positions.
                            combineArmed = false
                        }
                    } else {
                        combineKey = null
                        combineArmed = false
                    }
                }
                val overDock = item is HomeItem.App && dockRect?.invoke()?.contains(center) == true
                if (overDock != lastOverDock) {
                    lastOverDock = overDock
                    hoverToDock.value(overDock)
                }
                val rightEdge = containerOrigin.x + containerSize.width
                val rawDir = when {
                    center.x > rightEdge - edgeZonePx -> 1
                    center.x < containerOrigin.x + edgeZonePx -> -1
                    else -> 0
                }
                val dir = rawDir * (if (rtlNow.value) -1 else 1)
                if (dir != dragEdgeDir) dragEdgeDir = dir
            }
            val center = centerRootNow()
            val hoveredFolder = if (item is HomeItem.App) folderAtPoint(center) else null
            val folderTarget = if (
                hoveredFolder != null && folderDropArmed && folderDropKey == hoveredFolder.key
            ) {
                hoveredFolder
            } else {
                null
            }
            val folderUnarmed = hoveredFolder != null && folderTarget == null
            val combineTarget = if (combineArmed && combineKey != null && item is HomeItem.App) {
                order.firstOrNull { it is HomeItem.App && it.key == combineKey } as? HomeItem.App
            } else {
                null
            }
            val committed = finishDrop(
                item = item,
                centerRoot = center,
                overDock = lastOverDock,
                deleteRect = deleteTargetRect,
                combineTarget = combineTarget,
                folderTarget = folderTarget,
                hoverFolderUnarmed = folderUnarmed
            )
            if (!committed) returning = returnToOrigin()
        } finally {
            if (!returning) clearDragState()
        }
    }

    suspend fun AwaitPointerEventScope.runResize(
        pointerId: PointerId,
        item: HomeItem.AppWidget,
        slotRect: Rect
    ) {
        val widget = item.widget
        val densityScale = density.density.coerceAtLeast(0.1f)
        val startCols = widget.colSpan.coerceIn(1, 4)
        val startRows = widget.rowSpan.coerceIn(1, 4)
        val cellWpx = ((slotRect.width - spacingPx * (startCols - 1)) / startCols).coerceAtLeast(1f)
        val rowHpx = ((slotRect.height - spacingPx * (startRows - 1)) / startRows).coerceAtLeast(1f)
        val info = runCatching { widgetManager.getAppWidgetInfo(widget.id) }.getOrNull()
        val maxResizeW = if (Build.VERSION.SDK_INT >= 31) info?.maxResizeWidth ?: 0 else 0
        val maxResizeH = if (Build.VERSION.SDK_INT >= 31) info?.maxResizeHeight ?: 0 else 0
        val baseLimits = WidgetResize.limits(
            cellWidthDp = cellWpx / densityScale,
            cellHeightDp = rowHpx / densityScale,
            columns = currentColumns.value,
            rows = currentRows.value,
            minWidthDp = (info?.minWidth ?: 0) / densityScale,
            minHeightDp = (info?.minHeight ?: 0) / densityScale,
            minResizeWidthDp = (info?.minResizeWidth ?: 0) / densityScale,
            minResizeHeightDp = (info?.minResizeHeight ?: 0) / densityScale,
            maxResizeWidthDp = maxResizeW / densityScale,
            maxResizeHeightDp = maxResizeH / densityScale
        )
        val resizeMode = info?.resizeMode ?: (AppWidgetProviderInfo.RESIZE_HORIZONTAL or AppWidgetProviderInfo.RESIZE_VERTICAL)
        val limits = baseLimits.copy(
            minCols = if (resizeMode and AppWidgetProviderInfo.RESIZE_HORIZONTAL != 0) baseLimits.minCols else startCols,
            maxCols = if (resizeMode and AppWidgetProviderInfo.RESIZE_HORIZONTAL != 0) baseLimits.maxCols else startCols,
            minRows = if (resizeMode and AppWidgetProviderInfo.RESIZE_VERTICAL != 0) baseLimits.minRows else startRows,
            maxRows = if (resizeMode and AppWidgetProviderInfo.RESIZE_VERTICAL != 0) baseLimits.maxRows else startRows
        )
        val previewLeft = slotRect.left - containerOrigin.x
        val previewTop = slotRect.top - containerOrigin.y
        val mirrored = rtlNow.value
        var dragX = 0f
        var dragY = 0f
        var span = WidgetSpan(startCols, startRows)
        itemGestureActive = true
        pressedKey = null
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        resizePreview = WidgetResizePreview(item.key, previewLeft, previewTop, slotRect.width, slotRect.height)
        try {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                if (!change.pressed) {
                    change.consume()
                    break
                }
                dragX += change.position.x - change.previousPosition.x
                dragY += change.position.y - change.previousPosition.y
                change.consume()
                val next = WidgetResize.snap(
                    startCols = startCols,
                    startRows = startRows,
                    startWidthPx = slotRect.width,
                    startHeightPx = slotRect.height,
                    dragX = if (mirrored) -dragX else dragX,
                    dragY = dragY,
                    cellWidthPx = cellWpx,
                    cellHeightPx = rowHpx,
                    gapPx = spacingPx,
                    limits = limits
                )
                if (next != span) {
                    span = next
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    val newWidth = span.cols * cellWpx + (span.cols - 1) * spacingPx
                    val newHeight = span.rows * rowHpx + (span.rows - 1) * spacingPx
                    resizePreview = WidgetResizePreview(
                        key = item.key,
                        leftPx = if (mirrored) previewLeft + slotRect.width - newWidth else previewLeft,
                        topPx = previewTop,
                        widthPx = newWidth,
                        heightPx = newHeight
                    )
                }
            }
        } finally {
            resizePreview = null
            itemGestureActive = false
            pressedKey = null
        }
        if (span.cols != startCols || span.rows != startRows) {
            val resized = HomeItem.AppWidget(widget.copy(colSpan = span.cols, rowSpan = span.rows))
            order = order.map { entry ->
                if (entry is HomeItem.AppWidget && entry.widget.id == widget.id) resized else entry
            }
            widgetActionsNow.value.onResize(widget, span.cols, span.rows)
        }
    }

    Box(
        modifier = modifier
            .onGloballyPositioned {
                val rect = it.boundsInRoot()
                containerOrigin = rect.topLeft
                containerSize = IntSize(rect.width.toInt(), rect.height.toInt())
            }
            // Stock-like edit mode entry: pinch in with two fingers (like zooming out) opens the
            // edit screen. Single-finger events are left untouched for normal home gestures.
            .pointerInput(reorderMode, editingLocked, pinchEdit) {
                if (reorderMode || editingLocked || pinchEdit == null) return@pointerInput
                awaitEachGesture {
                    var initialDistance = 0f
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val pressed = event.changes.filter { it.pressed }
                        if (pressed.size < 2) {
                            if (pressed.isEmpty()) break
                            continue
                        }
                        val distance = (pressed[0].position - pressed[1].position).getDistance()
                        if (initialDistance == 0f) {
                            initialDistance = distance
                        } else {
                            val shrink = initialDistance - distance
                            if (distance < initialDistance * 0.82f || shrink > 150.dp.toPx()) {
                                pressed.forEach { it.consume() }
                                pinchEdit?.invoke()
                                break
                            }
                            pressed.forEach { it.consume() }
                        }
                    }
                }
            }
            .pointerInput(reorderMode, editingLocked, dirSign) {
                val pageThreshold = 40.dp.toPx()
                val flingMinPx = 24.dp.toPx()
                val flingMinDpPerSec = 650f
                awaitEachGesture {
                    try {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    returnJob?.let { job ->
                        job.cancel()
                        returnJob = null
                        clearDragState()
                    }
                    val pointerId = down.id
                    val downRoot = containerOrigin + down.position
                    val startGlobal = slotAtPoint(downRoot)
                    val startEntry = startGlobal?.let { g -> order.getOrNull(g) }
                    val startItem: HomeItem? = when (startEntry) {
                        is HomeItem.App -> startEntry
                        is HomeItem.Folder -> startEntry
                        is HomeItem.AppWidget -> startEntry
                        else -> null
                    }
                    if (startItem != null) pressedKey = startItem.key
                    val slop = viewConfiguration.touchSlop
                    if (reorderMode) {
                        if (startItem == null) {
                            // Edit mode: swipe with one finger on empty space flips pages, so
                            // icons can be placed on any page without leaving edit mode.
                            var dx = 0f
                            var started = false
                            var lastUptime = down.uptimeMillis
                            val maxDrag = containerSize.width.toFloat().coerceAtLeast(1f) * 0.92f
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                if (!change.pressed) break
                                lastUptime = change.uptimeMillis
                                val deltaX = change.position.x - change.previousPosition.x
                                change.consume()
                                dx += deltaX * dirSign
                                if (!started && abs(dx) > slop) started = true
                                if (started) {
                                    swipeDrag = dx.coerceIn(-maxDrag, maxDrag) * dirSign
                                    reportParallax(swipeDrag)
                                }
                            }
                            if (started) {
                                val widthPx = containerSize.width.toFloat().coerceAtLeast(1f)
                                val durationMs = (lastUptime - down.uptimeMillis).coerceAtLeast(1L)
                                val speedDpPerSec = (abs(dx) / density.density) / (durationMs / 1000f)
                                val dir = when {
                                    dx <= -pageThreshold -> -1
                                    dx >= pageThreshold -> 1
                                    abs(dx) >= flingMinPx && speedDpPerSec >= flingMinDpPerSec ->
                                        if (dx < 0f) -1 else 1
                                    else -> 0
                                }
                                val targetPage = currentPage.value + (if (dir < 0) 1 else -1)
                                if (dir != 0 && targetPage in 0 until currentPageCount.value) {
                                    swipeSettleJob?.cancel()
                                    swipeSettleJob = gridScope.launch {
                                        val targetOffset = dir * dirSign * widthPx
                                        val remaining = abs(targetOffset - swipeDrag).coerceAtLeast(1f)
                                        val duration = if (effects) {
                                            (230f * remaining / widthPx).toInt().coerceIn(110, 240)
                                        } else {
                                            0
                                        }
                                        val anim = Animatable(swipeDrag)
                                        anim.animateTo(
                                            targetValue = targetOffset,
                                            animationSpec = tween(durationMillis = duration, easing = FastOutSlowInEasing)
                                        ) {
                                            swipeDrag = value
                                            reportParallax(value)
                                        }
                                        swipeDrag = 0f
                                        reportParallax(0f, targetPage)
                                        pageChangeNow.value(targetPage)
                                        swipeSettleJob = null
                                    }
                                } else {
                                    swipeSettleJob?.cancel()
                                    val start = swipeDrag
                                    swipeSettleJob = gridScope.launch {
                                        if (start != 0f) {
                                            val anim = Animatable(start)
                                            val duration = if (effects) {
                                                (180f * abs(start) / widthPx).toInt().coerceIn(90, 180)
                                            } else {
                                                0
                                            }
                                            anim.animateTo(
                                                targetValue = 0f,
                                                animationSpec = tween(durationMillis = duration, easing = FastOutSlowInEasing)
                                            ) {
                                                swipeDrag = value
                                                reportParallax(value)
                                            }
                                        }
                                        swipeDrag = 0f
                                        reportParallax(0f)
                                        swipeSettleJob = null
                                    }
                                }
                            }
                            return@awaitEachGesture
                        }
                        if (startEntry is HomeItem.AppWidget) {
                            val slotRect = startGlobal?.let { slotBounds[it] }
                            val handleHit = slotRect != null && run {
                                val handleLeft = if (rtlNow.value) slotRect.left else slotRect.right - resizeHandleHitPx
                                val handleRight = if (rtlNow.value) slotRect.left + resizeHandleHitPx else slotRect.right
                                Rect(
                                    handleLeft,
                                    slotRect.bottom - resizeHandleHitPx,
                                    handleRight,
                                    slotRect.bottom
                                ).contains(downRoot)
                            }
                            if (handleHit && widgetResizable(startEntry.widget)) {
                                runResize(pointerId, startEntry, slotRect!!)
                                return@awaitEachGesture
                            }
                        }
                        val startLocal = down.position
                        var total = Offset.Zero
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: return@awaitEachGesture
                            if (!change.pressed) {
                                // Edit mode: tapping a folder opens it so its contents can be edited.
                                // Tapping an app toggles its multi-select state (batch remove).
                                if (total.getDistance() <= slop) {
                                    when (startItem) {
                                        is HomeItem.Folder -> openFolderNow.value(startItem.folder)
                                        is HomeItem.App -> editSelectionNow.value?.toggle?.invoke(startItem.app)
                                        else -> Unit
                                    }
                                }
                                return@awaitEachGesture
                            }
                            total += Offset(
                                change.position.x - change.previousPosition.x,
                                change.position.y - change.previousPosition.y
                            )
                            if (total.getDistance() > slop) {
                                change.consume()
                                val pointerLocal = startLocal + total
                                val pointerRoot = containerOrigin + pointerLocal
                                // slotBounds are already in root coordinates (boundsInRoot).
                                val centerRoot = startGlobal?.let { g ->
                                    slotBounds[g]?.center
                                } ?: pointerRoot
                                runDrag(pointerId, startItem, pointerRoot, centerRoot, startActive = true)
                                return@awaitEachGesture
                            }
                        }
                    }
                    // A real finger jitters while holding: keep a forgiving movement tolerance
                    // before the hold turns into a page swipe, and pick the icon up sooner.
                    val longPressTimeout = minOf(viewConfiguration.longPressTimeoutMillis, 320L)
                    val holdSlop = max(slop, 18.dp.toPx())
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
                            if (abs(totalX) > holdSlop || abs(totalY) > holdSlop) {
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
                        "consumed" -> return@awaitEachGesture
                        "vertical" -> {
                            var dy = totalY
                            var fired = false
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                if (!change.pressed) break
                                val deltaY = change.position.y - change.previousPosition.y
                                change.consume()
                                dy += deltaY
                                if (!fired && dy < -swipeThresholdPx) {
                                    fired = true
                                    swipeUp()
                                } else if (!fired && dy > swipeThresholdPx) {
                                    fired = true
                                    swipeDown()
                                }
                            }
                            return@awaitEachGesture
                        }
                        "swipe" -> {
                            var dx = totalX * dirSign
                            var dashboardDragging = false
                            var dashboardWasActive = false
                            val widthPx = containerSize.width.toFloat().coerceAtLeast(1f)
                            val maxDrag = widthPx * 0.92f
                            fun isDashboardDir(value: Float): Boolean =
                                value > 0f && currentPage.value == 0 && openLeftNow.value != null
                            fun applyDrag(value: Float) {
                                if (isDashboardDir(value)) {
                                    dashboardDragging = true
                                    dashboardWasActive = true
                                    swipeDrag = 0f
                                    reportParallax(0f)
                                    leftDragProgressNow.value((value / widthPx).coerceIn(0f, 1f))
                                    return
                                }
                                dashboardDragging = false
                                val dir = if (value < 0f) -1 else 1
                                val canFollow = if (dir < 0) {
                                    currentPage.value + 1 < currentPageCount.value
                                } else {
                                    currentPage.value > 0
                                }
                                val clamped = value.coerceIn(-maxDrag, maxDrag)
                                swipeDrag = if (canFollow) clamped * dirSign else clamped * 0.18f * dirSign
                                reportParallax(swipeDrag)
                            }
                            fun settleBack() {
                                val start = swipeDrag
                                swipeSettleJob = gridScope.launch {
                                    if (start != 0f) {
                                        val anim = Animatable(start)
                                        val duration = if (effects) {
                                            (180f * abs(start) / widthPx).toInt().coerceIn(90, 180)
                                        } else {
                                            0
                                        }
                                        anim.animateTo(0f, tween(durationMillis = duration, easing = FastOutSlowInEasing)) {
                                            swipeDrag = value
                                            reportParallax(value)
                                        }
                                    }
                                    swipeDrag = 0f
                                    reportParallax(0f)
                                    swipeSettleJob = null
                                }
                            }
                            swipeSettleJob?.cancel()
                            swipeSettleJob = null
                            swipeDrag = 0f
                            applyDrag(dx)
                            var lastUptime = down.uptimeMillis
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                if (!change.pressed) break
                                lastUptime = change.uptimeMillis
                                val deltaX = change.position.x - change.previousPosition.x
                                change.consume()
                                dx += deltaX * dirSign
                                applyDrag(dx)
                            }
                            if (dashboardDragging) {
                                val shouldOpen = dx / widthPx >= 0.12f
                                dashboardDragging = false
                                leftDragEndNow.value(shouldOpen)
                            } else {
                                if (dashboardWasActive) leftDragEndNow.value(false)
                                val durationMs = (lastUptime - down.uptimeMillis).coerceAtLeast(1L)
                                val speedDpPerSec = (abs(dx) / density.density) / (durationMs / 1000f)
                                val dir = when {
                                    dx <= -pageThreshold -> -1
                                    dx >= pageThreshold -> 1
                                    abs(dx) >= flingMinPx && speedDpPerSec >= flingMinDpPerSec ->
                                        if (dx < 0f) -1 else 1
                                    else -> 0
                                }
                                if (dir != 0) {
                                    val targetPage = currentPage.value + (if (dir < 0) 1 else -1)
                                    if (targetPage in 0 until currentPageCount.value) {
                                        swipeSettleJob = gridScope.launch {
                                            val targetOffset = dir * dirSign * widthPx
                                            val remaining = abs(targetOffset - swipeDrag).coerceAtLeast(1f)
                                            val duration = if (effects) {
                                                (230f * remaining / widthPx).toInt().coerceIn(110, 240)
                                            } else {
                                                0
                                            }
                                            val anim = Animatable(swipeDrag)
                                            anim.animateTo(
                                                targetValue = targetOffset,
                                                animationSpec = tween(durationMillis = duration, easing = FastOutSlowInEasing)
                                            ) {
                                                swipeDrag = value
                                                reportParallax(value)
                                            }
                                            swipeDrag = 0f
                                            reportParallax(0f, targetPage)
                                            pageChangeNow.value(targetPage)
                                            swipeSettleJob = null
                                        }
                                    } else {
                                        settleBack()
                                    }
                                } else {
                                    settleBack()
                                }
                            }
                            return@awaitEachGesture
                        }
                    }
                    if (startItem == null) {
                        val pressedChange = currentEvent.changes.firstOrNull { it.id == pointerId }
                        // Always allow the empty-area menu, even when the desktop is "locked"
                        // (editing is blocked, but the user must still be able to open settings
                        // and turn the lock off again).
                        if (pressedChange != null && pressedChange.pressed) {
                            emptyLongPressNow.value?.invoke(containerOrigin + pressedChange.position)
                        }
                        return@awaitEachGesture
                    }
                    if (editingLocked) {
                        if (startItem != null) lockedDesktopHint?.invoke()
                        return@awaitEachGesture
                    }
                    val startSlot = startGlobal ?: return@awaitEachGesture
                    val pressedChange = currentEvent.changes.firstOrNull { it.id == pointerId }
                    if (pressedChange == null || !pressedChange.pressed) return@awaitEachGesture
                    val tileRect = slotBounds[startSlot] ?: return@awaitEachGesture
                    val startPointerRoot = containerOrigin + pressedChange.position
                    // slotBounds are root coordinates already; the icon center is tileRect.center.
                    runDrag(pointerId, startItem, startPointerRoot, tileRect.center, startActive = false)
                    } finally {
                        pressedKey = null
                    }
                }
            }
    ) {
        val pageLayers = remember(order, pageRanges, page, pageCount, columns, rows, fullRows) {
            val result = ArrayList<PageLayerData>(3)
            for (pg in (page - 1)..(page + 1)) {
                if (pg < 0 || pg >= pageCount) continue
                val range = pageRanges.getOrNull(pg) ?: continue
                if (range.isEmpty()) continue
                val pageItems = order.subList(range.first, (range.last + 1).coerceAtMost(order.size))
                result += PageLayerData(
                    page = pg,
                    start = range.first,
                    items = pageItems,
                    placements = GridPaging.placements(pageItems, columns, if (pg == 0) rows else fullRows)
                )
            }
            result
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .offset { IntOffset(0, quickInset.roundToPx()) }
                .graphicsLayer {
                    if (reorderMode) {
                        scaleX = editScale.value
                        scaleY = editScale.value
                        transformOrigin = TransformOrigin(0.5f, 0f)
                    }
                }
        ) {
            if (reorderMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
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
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                pageLayers.forEach { layer ->
                    val isCurrent = layer.page == page
                    key(layer.page) {
                        GridPageLayer(
                            items = layer.items,
                            placements = layer.placements,
                            pageStart = if (isCurrent) layer.start else 0,
                            allApps = allApps,
                            showLabels = showLabels,
                            columns = columns,
                            spacingPx = spacingPx,
                            effects = effects,
                            registerBounds = isCurrent,
                            slotBounds = slotBounds,
                            cellHeightPx = cellHeightPx,
                            onBounds = if (isCurrent) {
                                { index, rect, single ->
                                    slotBounds[index] = rect
                                    if (single && rect.height > cellHeightPx) cellHeightPx = rect.height
                                }
                            } else {
                                { _, _, _ -> }
                            },
                            hoverFolderKey = if (isCurrent) ({ hoverFolderKey }) else ({ null }),
                            combineKey = if (isCurrent) ({ combineKey }) else ({ null }),
                            combineArmed = if (isCurrent) {
                                ({ combineArmed || (folderDropArmed && folderDropKey != null) })
                            } else {
                                ({ false })
                            },
                            pressedKey = if (isCurrent) ({ pressedKey }) else ({ null }),
                            draggingKey = if (isCurrent) ({ draggingKey }) else ({ null }),
                            dragActive = if (isCurrent) ({ dragActive }) else ({ false }),
                            onLaunch = if (isCurrent) ({ app -> launchNow.value(app) }) else ({}),
                            onLongPress = if (isCurrent) {
                                { app, anchor -> longPressNow.value(app, anchor) }
                            } else {
                                { _, _ -> }
                            },
                            onOpenFolder = if (isCurrent) ({ folder -> openFolderNow.value(folder) }) else ({}),
                            slotFor = if (isCurrent) {
                                { key ->
                                    val g = order.indexOfFirst { it.key == key }
                                    if (g >= 0) slotBounds[g] else null
                                }
                            } else {
                                { null }
                            },
                            appWidgetHost = if (isCurrent) appWidgetHost else null,
                            reorderMode = reorderMode && isCurrent,
                            widgetResizable = { w -> widgetResizable(w) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    val base = (layer.page - page) * containerSize.width.toFloat() * dirSign
                                    translationX = base + swipeDrag
                                    alpha = if (isCurrent || swipeDrag != 0f) 1f else 0f
                                    // Page 0 keeps the widget offset in layout; as the pages slide
                                    // (parallax position 0..1) it smoothly glides up to the final
                                    // full-height grid position instead of jumping at page settle.
                                    if (layer.page == 0) {
                                        val p = parallax.position.coerceIn(0f, 1f)
                                        translationY = widgetShiftPx.floatValue * (1f - p)
                                    }
                                }
                        )
                    }
                }
            }
        }
        if (dragActive && draggingKey != null && !reorderMode) {
            val draggedApp = (draggingItem as? HomeItem.App)?.app
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 4.dp)
                    .zIndex(3f),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (draggedApp != null) {
                    QuickTargetButton(
                        label = stringResource(R.string.dialog_about_app),
                        icon = Icons.Outlined.Info,
                        background = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.onGloballyPositioned { infoTargetRect = it.boundsInRoot() }
                    )
                    if (!draggedApp.isSystem) {
                        QuickTargetButton(
                            label = stringResource(R.string.dialog_uninstall),
                            icon = Icons.Outlined.Delete,
                            background = DangerRed,
                            modifier = Modifier.onGloballyPositioned { uninstallTargetRect = it.boundsInRoot() }
                        )
                    } else if (!allAppsMode) {
                        QuickTargetButton(
                            label = stringResource(R.string.folder_delete_action),
                            icon = Icons.Outlined.Delete,
                            background = DangerRed,
                            modifier = Modifier.onGloballyPositioned { deleteTargetRect = it.boundsInRoot() }
                        )
                    }
                } else if (!allAppsMode) {
                    QuickTargetButton(
                        label = stringResource(R.string.folder_delete_action),
                        icon = Icons.Outlined.Delete,
                        background = DangerRed,
                        modifier = Modifier.onGloballyPositioned { deleteTargetRect = it.boundsInRoot() }
                    )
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
                    .zIndex(4f)
                    .graphicsLayer {
                        val lift = if (effects) 1.15f else 1.05f
                        scaleX = lift
                        scaleY = lift
                        shadowElevation = with(density) { if (effects) 16.dp.toPx() else 4.dp.toPx() }
                        shape = RoundedCornerShape(16.dp)
                        clip = false
                    },
                contentAlignment = Alignment.Center
            ) {
                if (dragged is HomeItem.App) {
                    val s = (56 * LocalIconScale.current).dp
                    AppIcon(
                        app = dragged.app,
                        contentDescription = null,
                        modifier = Modifier
                            .size(s)
                            .clip(iconShapeFor(LocalIconShape.current, s))
                    )
                } else {
                    ItemContent(
                        item = dragged,
                        allApps = allApps,
                        showLabels = false,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
        resizePreview?.let { preview ->
            val previewShape = RoundedCornerShape(22.dp)
            val outline = MaterialTheme.colorScheme.primary
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(preview.leftPx.roundToInt(), preview.topPx.roundToInt())
                    }
                    .size(
                        with(density) { preview.widthPx.toDp() },
                        with(density) { preview.heightPx.toDp() }
                    )
                    .zIndex(1f)
                    .background(outline.copy(alpha = 0.14f), previewShape)
                    .border(2.dp, outline, previewShape)
            )
        }
    }
}

@Composable
private fun QuickTargetButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    background: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(64.dp)
            .clip(CircleShape)
            .background(background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                color = Color.White,
                fontSize = 8.sp,
                maxLines = 1
            )
        }
    }
}

@Immutable
class HomeWidgetActions(
    val onDelete: (HomeAppWidget) -> Unit = {},
    val onLongPress: (HomeAppWidget, Rect?) -> Unit = { _, _ -> },
    val onResize: (HomeAppWidget, Int, Int) -> Unit = { _, _, _ -> }
)

private data class WidgetResizePreview(
    val key: String,
    val leftPx: Float,
    val topPx: Float,
    val widthPx: Float,
    val heightPx: Float
)

private data class PageLayerData(
    val page: Int,
    val start: Int,
    val items: List<HomeItem>,
    val placements: List<GridPlacement>
)

@Composable
private fun GridPageLayer(
    items: List<HomeItem>,
    placements: List<GridPlacement>,
    pageStart: Int,
    allApps: List<AppInfo>,
    showLabels: Boolean,
    columns: Int,
    spacingPx: Float,
    effects: Boolean,
    registerBounds: Boolean,
    slotBounds: Map<Int, Rect>,
    cellHeightPx: Float,
    onBounds: (Int, Rect, Boolean) -> Unit,
    hoverFolderKey: () -> String?,
    combineKey: () -> String?,
    combineArmed: () -> Boolean,
    pressedKey: () -> String?,
    draggingKey: () -> String?,
    dragActive: () -> Boolean,
    onLaunch: (AppInfo) -> Unit,
    onLongPress: (AppInfo, Rect?) -> Unit,
    onOpenFolder: (FolderData) -> Unit,
    slotFor: (String) -> Rect?,
    modifier: Modifier = Modifier,
    reorderMode: Boolean = false,
    widgetResizable: (HomeAppWidget) -> Boolean = { false },
    appWidgetHost: AppWidgetHost? = null
) {
    val density = LocalDensity.current
    val boundsSink = rememberUpdatedState(onBounds)
    val launchReveal = LocalLaunchReveal.current
    val editSelection = LocalEditSelection.current
    val paired = remember(items, placements) {
        placements.mapNotNull { p -> items.getOrNull(p.index)?.let { p to it } }
    }

    Layout(
        content = {
            paired.forEach { (p, entry) ->
                key(entry.key) {
                    if (entry is HomeItem.Gap) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onGloballyPositioned { coords ->
                                    if (registerBounds) {
                                        boundsSink.value(pageStart + p.index, coords.boundsInRoot(), false)
                                    }
                                }
                        )
                    } else {
                        val highlightedFolder = entry is HomeItem.Folder && hoverFolderKey() == entry.key
                        val highlightedCombine = entry is HomeItem.App && combineKey() == entry.key
                        val highlighted = highlightedFolder || highlightedCombine
                        val selectedNow = entry is HomeItem.App && reorderMode &&
                            editSelection?.selected?.contains(entry.app.packageName) == true
                        val combineArmedNow = highlighted && combineArmed()
                        val pressed = pressedKey() == entry.key && draggingKey() == null
                        val pressScale by animateFloatAsState(
                            targetValue = if (effects && pressed) 0.93f else 1f,
                            animationSpec = tween(durationMillis = 110),
                            label = "tilePressScale"
                        )
                        val folderDescription = if (entry is HomeItem.Folder) {
                            stringResource(R.string.home_folder_description, entry.folder.name)
                        } else ""
                        val widgetDescription = stringResource(R.string.home_widget_description)
                        val tileModifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { coords ->
                                if (registerBounds) {
                                    boundsSink.value(
                                        pageStart + p.index,
                                        coords.boundsInRoot(),
                                        p.colSpan == 1 && p.rowSpan == 1 && entry !is HomeItem.AppWidget
                                    )
                                }
                            }
                            .semantics {
                                when (entry) {
                                    is HomeItem.App -> {
                                        contentDescription = entry.app.label
                                        onClick { onLaunch(entry.app); true }
                                        onLongClick { onLongPress(entry.app, slotFor(entry.key)); true }
                                    }
                                    is HomeItem.Folder -> {
                                        contentDescription = folderDescription
                                        onClick { onOpenFolder(entry.folder); true }
                                        onLongClick { onOpenFolder(entry.folder); true }
                                    }
                                    is HomeItem.AppWidget -> {
                                        contentDescription = widgetDescription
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
                                    } else if (selectedNow) {
                                        Modifier
                                            .background(
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                                RoundedCornerShape(22.dp)
                                            )
                                            .border(
                                                2.5.dp,
                                                MaterialTheme.colorScheme.primary,
                                                RoundedCornerShape(22.dp)
                                            )
                                    } else {
                                        Modifier
                                    }
                                )
                                .graphicsLayer {
                                    val baseAlpha = if (dragActive() && draggingKey() == entry.key) 0f else 1f
                                    val launch = launchReveal
                                    if (launch != null) {
                                        val order = (p.row * columns + p.column).coerceIn(0, 12)
                                        val r = launch.fraction(0.10f + 0.028f * order, 0.42f)
                                        alpha = baseAlpha * r
                                        val s = pressScale * (0.80f + 0.20f * r)
                                        scaleX = s
                                        scaleY = s
                                    } else {
                                        alpha = baseAlpha
                                        scaleX = pressScale
                                        scaleY = pressScale
                                    }
                                }
                        ) {
                            ItemContent(
                                item = entry,
                                allApps = allApps,
                                showLabels = showLabels,
                                appWidgetHost = appWidgetHost,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (
                                entry is HomeItem.AppWidget &&
                                reorderMode &&
                                widgetResizable(entry.widget)
                            ) {
                                val resizeHandleDescription = stringResource(R.string.widget_resize_handle)
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .border(
                                            width = 1.5.dp,
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                                            shape = RoundedCornerShape(22.dp)
                                        )
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(6.dp)
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                        .semantics { contentDescription = resizeHandleDescription },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.OpenInFull,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        modifier = modifier
    ) { measurables, constraints ->
        val gap = spacingPx.roundToInt()
        val cols = columns.coerceAtLeast(1)
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else constraints.minWidth
        val cellW = ((width - gap * (cols - 1)).coerceAtLeast(0)) / cols
        val defaultRowH = if (cellHeightPx > 0f) {
            cellHeightPx.roundToInt()
        } else {
            with(density) { (if (showLabels) 89.dp else 68.dp).toPx().roundToInt() }
        }
        val placeables = arrayOfNulls<androidx.compose.ui.layout.Placeable>(paired.size)
        var rowH = 0
        // Pass 1: single-cell items determine the row height.
        for (i in paired.indices) {
            val p = paired[i].first
            val entry = paired[i].second
            if (entry is HomeItem.Gap || p.rowSpan > 1 || entry is HomeItem.AppWidget) continue
            val childWidth = cellW * p.colSpan + gap * (p.colSpan - 1).coerceAtLeast(0)
            val placeable = measurables[i].measure(
                Constraints(
                    minWidth = 0,
                    maxWidth = childWidth.coerceAtLeast(0),
                    minHeight = 0,
                    maxHeight = Constraints.Infinity
                )
            )
            placeables[i] = placeable
            if (placeable.height > rowH) rowH = placeable.height
        }
        if (rowH <= 0) rowH = defaultRowH
        // Pass 2: spanning items (large folder) fill the whole 2x2 zone.
        for (i in paired.indices) {
            val p = paired[i].first
            val entry = paired[i].second
            if (entry is HomeItem.Gap || (p.rowSpan <= 1 && entry !is HomeItem.AppWidget)) continue
            val childWidth = cellW * p.colSpan + gap * (p.colSpan - 1).coerceAtLeast(0)
            val zoneH = p.rowSpan * rowH + (p.rowSpan - 1) * gap
            val placeable = measurables[i].measure(
                Constraints(
                    minWidth = childWidth.coerceAtLeast(0),
                    maxWidth = childWidth.coerceAtLeast(0),
                    minHeight = zoneH.coerceAtLeast(0),
                    maxHeight = zoneH.coerceAtLeast(0)
                )
            )
            placeables[i] = placeable
        }
        for (i in paired.indices) {
            if (paired[i].second is HomeItem.Gap) {
                placeables[i] = measurables[i].measure(Constraints.fixed(cellW, rowH))
            }
        }
        var totalRows = 0
        for (p in paired.map { it.first }) {
            val bottom = p.row + p.rowSpan
            if (bottom > totalRows) totalRows = bottom
        }
        val contentHeight = if (totalRows > 0) {
            totalRows * rowH + (totalRows - 1) * gap
        } else {
            0
        }
        layout(width, contentHeight) {
            for (i in paired.indices) {
                val p = paired[i].first
                val placeable = placeables[i] ?: continue
                val x = p.column * (cellW + gap)
                val zoneTop = p.row * (rowH + gap)
                val y = if (p.rowSpan > 1) {
                    val zoneH = p.rowSpan * rowH + (p.rowSpan - 1) * gap
                    zoneTop + ((zoneH - placeable.height) / 2).coerceAtLeast(0)
                } else {
                    zoneTop
                }
                placeable.placeRelative(x, y)
            }
        }
    }
}

@Composable
private fun ItemContent(
    item: HomeItem,
    allApps: List<AppInfo>,
    showLabels: Boolean,
    modifier: Modifier = Modifier,
    appWidgetHost: AppWidgetHost? = null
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
        is HomeItem.AppWidget -> AppWidgetContent(
            widget = item.widget,
            host = appWidgetHost,
            modifier = modifier
        )
        is HomeItem.Gap -> Box(modifier = modifier)
    }
}

@Composable
private fun AppWidgetContent(
    widget: HomeAppWidget,
    host: AppWidgetHost?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val manager = remember { AppWidgetManager.getInstance(context) }
    val info = remember(widget.id, widget.provider) {
        runCatching { manager.getAppWidgetInfo(widget.id) }.getOrNull()
    }
    if (host != null && info != null) {
        AndroidView(
            factory = { ctx ->
                runCatching { host.createView(ctx, widget.id, info) }.getOrNull()
                    ?: android.view.View(ctx)
            },
            modifier = modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(22.dp))
        )
    } else {
        Box(
            modifier = modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(22.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Widgets,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

@Composable
private fun TileContent(
    app: AppInfo,
    modifier: Modifier = Modifier,
    showLabel: Boolean = true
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
            AppIcon(
                app = app,
                contentDescription = null,
                modifier = Modifier
                    .size((56 * iconScale).dp)
                    .clip(iconShapeFor(LocalIconShape.current, (56 * iconScale).dp))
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
                        .background(ScrimStrong),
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
            val labelColor = LocalLabelColor.current ?: MaterialTheme.colorScheme.onBackground
            // White label -> dark halo (readable over busy/bright images); dark label -> soft light halo
            // instead of a black smudge on a bright wallpaper.
            val labelShadow = if (labelColor.luminance() < 0.5f) {
                Shadow(Color.Black.copy(alpha = 0.7f), Offset(0f, 1.5f), 6f)
            } else {
                Shadow(Color.White.copy(alpha = 0.85f), Offset(0f, 1f), 5f)
            }
            Text(
                text = app.label,
                maxLines = if (LocalTwoLineLabels.current) 2 else 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = (12 * labelScale).sp,
                    shadow = labelShadow
                ),
                color = labelColor,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 5.dp)
            )
        }
    }
}
