package com.gathin.phonehome.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gathin.phonehome.ui.theme.DangerRed
import com.gathin.phonehome.ui.theme.ErrorSoft

/** One tile of a compact action menu (icon in a tinted square + short caption). */
data class MenuAction(
    val icon: ImageVector,
    val label: String,
    val onClick: () -> Unit,
    val danger: Boolean = false
)

/**
 * Compact popup menu: a 4-column grid of icon actions instead of a long vertical list of text rows.
 * Every cell is a 42 dp tinted square with a 11 sp caption (up to 2 lines); danger actions are tinted red.
 */
@Composable
fun ActionMenuGrid(
    actions: List<MenuAction>,
    modifier: Modifier = Modifier,
    columns: Int = 4
) {
    Column(modifier = modifier.fillMaxWidth()) {
        actions.chunked(columns).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth()) {
                row.forEach { action ->
                    ActionMenuCell(action = action, modifier = Modifier.weight(1f))
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun ActionMenuCell(
    action: MenuAction,
    modifier: Modifier = Modifier
) {
    val tint = if (action.danger) ErrorSoft else Color.White.copy(alpha = 0.94f)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClickLabel = action.label) { action.onClick() }
            .padding(vertical = 8.dp, horizontal = 0.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(
                    if (action.danger) DangerRed.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.12f)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = action.icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = action.label,
            color = tint,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
