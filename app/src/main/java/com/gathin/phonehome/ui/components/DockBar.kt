package com.gathin.phonehome.ui.components

import com.gathin.phonehome.ui.theme.ScrimStrong
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import com.gathin.phonehome.ui.theme.AppShapes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.gathin.phonehome.data.AppInfo
import com.gathin.phonehome.data.model.DockRules
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs

@Composable
fun DockBar(
    apps: List<AppInfo>,
    onLaunch: (AppInfo) -> Unit,
    onLongPress: (AppInfo, Rect?) -> Unit,
    modifier: Modifier = Modifier,
    glass: Boolean = false,
    accent: Color? = null,
    highlight: Boolean = false,
    reorderable: Boolean = true,
    editMode: Boolean = false,
    onReorder: (AppInfo, Int) -> Unit = { _, _ -> },
    onSlotsChanged: ((List<Rect>) -> Unit)? = null
) {
    val list = apps.take(DockRules.MAX_APPS)
    if (list.isEmpty()) return
    val full = list.size >= DockRules.MAX_APPS
    val effects = LocalEffectsEnabled.current
    val launchReveal = LocalLaunchReveal.current
    val slotBounds = remember { mutableStateMapOf<String, Rect>() }
    var containerOrigin by remember { mutableStateOf(Offset.Zero) }
    var pendingOrder by remember { mutableStateOf<List<String>?>(null) }
    var dragOrder by remember { mutableStateOf<List<AppInfo>?>(null) }
    var draggingKey by remember { mutableStateOf<String?>(null) }
    var pressedDockKey by remember { mutableStateOf<String?>(null) }
    var pointerRootX by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(apps) { pendingOrder = null }
    val displayed = dragOrder
        ?: pendingOrder?.let { order ->
            order.mapNotNull { pkg -> list.firstOrNull { it.packageName == pkg } }
        }?.takeIf { it.size == list.size }
        ?: list
    val displayedNow = rememberUpdatedState(displayed)
    val launchNow = rememberUpdatedState(onLaunch)
    val longPressNow = rememberUpdatedState(onLongPress)
    val reorderNow = rememberUpdatedState(onReorder)
    val slotsSink = rememberUpdatedState(onSlotsChanged)
    val haptic = LocalHapticFeedback.current

    val shadeGlass = LocalShadeGlass.current
    val base = if (shadeGlass) {
        modifier.shadeGlassSurface(cornerRadius = AppShapes.Xl, accent = accent)
    } else if (glass) {
        modifier.iosGlassSurface(cornerRadius = AppShapes.Xl, accent = accent, lens = true)
    } else {
        modifier
            .clip(RoundedCornerShape(30.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    }
    val highlighted = if (highlight) {
        base.background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f))
    } else {
        base
    }
    Box(
        modifier = highlighted
            .onGloballyPositioned { containerOrigin = it.boundsInRoot().topLeft }
            .pointerInput(reorderable, editMode) {
                if (!reorderable) return@pointerInput
                val slop = viewConfiguration.touchSlop
                // Same finger-friendly pickup as the home grid: shorter hold and a forgiving
                // movement tolerance so holding a dock icon does not abort on tiny jitter.
                val longPressMs = minOf(viewConfiguration.longPressTimeoutMillis, 320L)
                val holdSlop = maxOf(slop, 18.dp.toPx())
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val pointerId = down.id
                    val downRoot = containerOrigin + down.position
                    val current = displayedNow.value
                    val hit = current.firstOrNull { app ->
                        slotBounds[app.packageName]?.contains(downRoot) == true
                    } ?: return@awaitEachGesture
                    val hitBounds = slotBounds[hit.packageName] ?: return@awaitEachGesture
                    pressedDockKey = hit.packageName
                    val startIndex = current.indexOfFirst { it.packageName == hit.packageName }
                    val early = withTimeoutOrNull(longPressMs) {
                        var total = Offset.Zero
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == pointerId }
                                ?: return@withTimeoutOrNull "up"
                            if (!change.pressed) return@withTimeoutOrNull "up"
                            total += Offset(
                                change.position.x - change.previousPosition.x,
                                change.position.y - change.previousPosition.y
                            )
                            if (total.getDistance() > holdSlop) return@withTimeoutOrNull "move"
                        }
                        @Suppress("UNREACHABLE_CODE") "timeout"
                    }
                    when (early) {
                        "up" -> {
                            pressedDockKey = null
                            // In edit mode a plain tap must not launch the app: the dock is
                            // being rearranged there (drag to reorder, long press for actions).
                            if (!editMode) launchNow.value(hit)
                            return@awaitEachGesture
                        }
                        "move" -> {
                            pressedDockKey = null
                            return@awaitEachGesture
                        }
                    }
                    pressedDockKey = null
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    val order = current.toMutableList()
                    dragOrder = order.toList()
                    draggingKey = hit.packageName
                    var pointerX = hitBounds.center.x
                    pointerRootX = pointerX
                    var movedAfter = false
                    try {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            val dx = change.position.x - change.previousPosition.x
                            if (dx != 0f) {
                                if (abs(dx) > 0.01f) movedAfter = true
                                pointerX += dx
                                pointerRootX = pointerX
                                change.consume()
                                val target = order.indices.minByOrNull { idx ->
                                    val center = slotBounds[order[idx].packageName]?.center?.x ?: pointerX
                                    abs(center - pointerX)
                                } ?: 0
                                val currentIndex = order.indexOfFirst { it.packageName == hit.packageName }
                                if (currentIndex >= 0 && target != currentIndex) {
                                    val moved = order.removeAt(currentIndex)
                                    order.add(target.coerceIn(0, order.size), moved)
                                    dragOrder = order.toList()
                                }
                            }
                        }
                    } finally {
                        val finalIndex = order.indexOfFirst { it.packageName == hit.packageName }
                        draggingKey = null
                        dragOrder = null
                        if (movedAfter && finalIndex >= 0 && finalIndex != startIndex) {
                            pendingOrder = order.map { it.packageName }
                            reorderNow.value(hit, finalIndex)
                        } else if (!movedAfter) {
                            longPressNow.value(hit, hitBounds)
                        }
                    }
                }
            }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            displayed.forEachIndexed { index, app ->
                val dragging = draggingKey == app.packageName
                val pressScale by animateFloatAsState(
                    targetValue = if (effects && pressedDockKey == app.packageName && !dragging) 0.94f else 1f,
                    animationSpec = tween(durationMillis = 110),
                    label = "dockPressScale"
                )
                key(app.packageName) {
                    Box(
                        modifier = (if (full) Modifier.weight(1f) else Modifier)
                            .zIndex(if (dragging) 2f else 0f)
                            .onGloballyPositioned { coords ->
                                slotBounds[app.packageName] = coords.boundsInRoot()
                                val sink = slotsSink.value
                                if (sink != null && draggingKey == null && dragOrder == null) {
                                    val rects = displayed.mapNotNull { item -> slotBounds[item.packageName] }
                                    if (rects.size == displayed.size) sink(rects)
                                }
                            }
                            .graphicsLayer {
                                val launch = launchReveal
                                if (dragging) {
                                    val b = slotBounds[app.packageName]
                                    if (b != null) {
                                        translationX = pointerRootX - b.center.x
                                    }
                                    val lift = if (effects) 1.14f else 1.06f
                                    scaleX = lift
                                    scaleY = lift
                                    alpha = 1f
                                } else if (launch != null) {
                                    val r = launch.fraction(0.34f + 0.03f * index.coerceAtMost(4), 0.36f)
                                    alpha = r
                                    val ds = 0.78f + 0.22f * r
                                    scaleX = ds
                                    scaleY = ds
                                } else {
                                    scaleX = pressScale
                                    scaleY = pressScale
                                }
                            }
                            .semantics {
                                contentDescription = app.label
                                onClick { launchNow.value(app); true }
                                onLongClick { longPressNow.value(app, slotBounds[app.packageName]); true }
                            }
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        DockItemContent(app)
                    }
                }
            }
        }
    }
}

@Composable
private fun DockItemContent(app: AppInfo) {
    val iconScale = LocalIconScale.current
    val badgeCount = LocalNotificationBadges.current[app.packageName] ?: 0
    val locked = app.packageName in LocalLockedPackages.current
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
}
