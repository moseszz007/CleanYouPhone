package com.gathin.phonehome.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.gathin.phonehome.R

@Composable
fun WhatsNewDialog(onDismiss: () -> Unit) {
    // The release notes grow over time: scroll the body and cap it so the Done button is always visible.
    val window = LocalWindowInfo.current
    val density = LocalDensity.current
    val screenHeightDp = if (window.containerSize.height > 0) {
        with(density) { window.containerSize.height.toDp().value }
    } else {
        720f
    }
    val maxBodyHeight = (screenHeightDp * 0.45f).coerceIn(140f, 420f).dp
    GlassDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.settings_whats_new_title),
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.settings_done))
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = maxBodyHeight)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = stringResource(R.string.whats_new_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    )
}
