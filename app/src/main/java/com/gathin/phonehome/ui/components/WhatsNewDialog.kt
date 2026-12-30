package com.gathin.phonehome.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.gathin.phonehome.R

@Composable
fun WhatsNewDialog(onDismiss: () -> Unit) {
    GlassDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.settings_whats_new_title),
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.settings_done))
            }
        },
        text = {
            Text(
                text = stringResource(R.string.whats_new_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    )
}
