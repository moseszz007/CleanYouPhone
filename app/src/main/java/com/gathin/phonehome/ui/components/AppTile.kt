package com.gathin.phonehome.ui.components

import com.gathin.phonehome.ui.theme.ScrimStrong
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gathin.phonehome.R
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import com.gathin.phonehome.data.AppInfo

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppTile(
    app: AppInfo,
    modifier: Modifier = Modifier,
    showLabel: Boolean = true,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val effects = LocalEffectsEnabled.current
    // Same press vocabulary as the dock (DESIGN.md Motion: PressScale 0.94, PressMs 110); no motion in lite mode.
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && effects) com.gathin.phonehome.ui.theme.Motion.PressScale else 1f,
        animationSpec = tween(com.gathin.phonehome.ui.theme.Motion.PressMs),
        label = "tileScale"
    )
    val iconScale = LocalIconScale.current
    val labelScale = LocalLabelScale.current
    val badgeCount = LocalNotificationBadges.current[app.packageName] ?: 0
    val locked = app.packageName in LocalLockedPackages.current
    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(RoundedCornerShape(20.dp))
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick,
                role = Role.Button,
                onClickLabel = stringResource(R.string.settings_open),
                onLongClickLabel = stringResource(R.string.home_actions)
            )
            .padding(vertical = if (showLabel) 7.dp else 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.Center) {
            AppIcon(
                app = app,
                contentDescription = if (showLabel) null else app.label,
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
            Text(
                text = app.label,
                maxLines = if (LocalTwoLineLabels.current) 2 else 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = (12 * labelScale).sp,
                    shadow = Shadow(Color.Black.copy(alpha = 0.6f), Offset(0f, 1.2f), 5f)
                ),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 5.dp)
            )
        }
    }
}
