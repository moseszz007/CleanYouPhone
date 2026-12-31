package com.gathin.phonehome.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gathin.phonehome.ui.theme.AppShapes

/**
 * Undo bar in the launcher's own language: the same flat frosted glass as menus and dialogs,
 * message on the left and the primary-coloured action on the right.
 */
@Composable
fun LauncherSnackbar(data: SnackbarData) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val actionLabel = data.visuals.actionLabel
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .iosGlassSurface(
                cornerRadius = AppShapes.Xl,
                strong = dark,
                accent = MaterialTheme.colorScheme.primary
            )
            .padding(start = 18.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = data.visuals.message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 10.dp)
        )
        if (actionLabel != null) {
            TextButton(onClick = { data.performAction() }) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
