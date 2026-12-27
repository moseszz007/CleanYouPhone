package com.gathin.phonehome.ui.components

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.gathin.phonehome.R

/** Lists installed third-party AppWidget providers so the user can add one to a home page. */
@Composable
fun HomeWidgetPickerDialog(
    onPick: (AppWidgetProviderInfo) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val entries = remember {
        runCatching {
            AppWidgetManager.getInstance(context).installedProviders
                .filter { it.provider.packageName != context.packageName }
                .map { provider ->
                    val label = runCatching { provider.loadLabel(context.packageManager).toString() }
                        .getOrDefault(provider.provider.packageName)
                    provider to label
                }
        }.getOrDefault(emptyList())
    }
    var query by remember { mutableStateOf("") }
    val filtered = remember(entries, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) {
            entries
        } else {
            entries.filter { (provider, label) ->
                label.lowercase().contains(q) || provider.provider.packageName.lowercase().contains(q)
            }
        }
    }
    GlassDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.widget_picker_title),
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(stringResource(R.string.widget_picker_search)) }
                )
                Spacer(Modifier.height(8.dp))
                if (filtered.isEmpty()) {
                    Text(stringResource(R.string.widget_picker_empty))
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 340.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        itemsIndexed(
                            items = filtered,
                            key = { index, _ -> "home-widget-provider-$index" }
                        ) { _, (provider, label) ->
                            val preview = remember(provider) {
                                widgetPreviewBitmap(context, provider)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onPick(provider) }
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (preview != null) {
                                    Image(
                                        bitmap = preview,
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                    Spacer(Modifier.width(10.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = provider.provider.packageName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.settings_cancel)) }
        }
    )
}

/** Loads a 96 px preview bitmap for a widget provider (uses its preview image or app icon). */
private fun widgetPreviewBitmap(context: Context, provider: AppWidgetProviderInfo): androidx.compose.ui.graphics.ImageBitmap? =
    runCatching {
        val drawable = if (provider.previewImage != 0) {
            context.getDrawable(provider.previewImage)
        } else {
            context.packageManager.getApplicationIcon(provider.provider.packageName)
        }
        drawable?.toBitmap(96, 96)?.asImageBitmap()
    }.getOrNull()
