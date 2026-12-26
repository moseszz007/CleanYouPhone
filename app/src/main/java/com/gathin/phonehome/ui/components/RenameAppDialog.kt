package com.gathin.phonehome.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.gathin.phonehome.R

/** Lets the user set a custom name for an app; an empty name restores the original label. */
@Composable
fun RenameAppDialog(
    appLabel: String,
    hasCustom: Boolean,
    onConfirm: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember { mutableStateOf(appLabel) }
    GlassDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.rename_dialog_title),
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { if (it.length <= 40) text = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(appLabel) }
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.rename_dialog_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        dismissButton = {
            Row {
                if (hasCustom) {
                    TextButton(onClick = { onConfirm(null) }) {
                        Text(stringResource(R.string.rename_dialog_reset))
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.settings_cancel))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text.trim().takeIf { it.isNotEmpty() }) }) {
                Text(stringResource(R.string.rename_dialog_save))
            }
        }
    )
}
