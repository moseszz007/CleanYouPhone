package com.gathin.phonehome.ui.components

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.gathin.phonehome.R
import com.gathin.phonehome.data.model.HomeAppWidget
import com.gathin.phonehome.data.model.WidgetResize

/** Long-press actions for a home page widget: change its grid size or remove it. */
@Composable
fun HomeWidgetActionsDialog(
    widget: HomeAppWidget,
    onResize: (Int, Int) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val info = remember(widget.id, widget.provider) {
        runCatching {
            AppWidgetManager.getInstance(context).getAppWidgetInfo(widget.id)
        }.getOrNull()
    }
    val configure = info?.configure
    val (cellW, density) = remember(context) { widgetDialogMetrics(context) }
    val cellH = 98f
    val providerLimits = WidgetResize.limits(
        cellWidthDp = cellW,
        cellHeightDp = cellH,
        columns = 4,
        rows = 4,
        minWidthDp = (info?.minWidth ?: 0) / density,
        minHeightDp = (info?.minHeight ?: 0) / density,
        minResizeWidthDp = (info?.minResizeWidth ?: 0) / density,
        minResizeHeightDp = (info?.minResizeHeight ?: 0) / density,
        maxResizeWidthDp = if (Build.VERSION.SDK_INT >= 31) (info?.maxResizeWidth ?: 0) / density else 0f,
        maxResizeHeightDp = if (Build.VERSION.SDK_INT >= 31) (info?.maxResizeHeight ?: 0) / density else 0f
    )
    val resizeMode = info?.resizeMode
        ?: (AppWidgetProviderInfo.RESIZE_HORIZONTAL or AppWidgetProviderInfo.RESIZE_VERTICAL)
    val allowHorizontal = resizeMode and AppWidgetProviderInfo.RESIZE_HORIZONTAL != 0
    val allowVertical = resizeMode and AppWidgetProviderInfo.RESIZE_VERTICAL != 0
    val minCols = if (allowHorizontal) providerLimits.minCols else widget.colSpan
    val maxCols = if (allowHorizontal) providerLimits.maxCols else widget.colSpan
    val minRows = if (allowVertical) providerLimits.minRows else widget.rowSpan
    val maxRows = if (allowVertical) providerLimits.maxRows else widget.rowSpan
    val allOptions = listOf(
        Triple(R.string.widget_size_wide, 4, 1),
        Triple(R.string.widget_size_wide_tall, 4, 2),
        Triple(R.string.widget_size_square, 2, 2),
        Triple(R.string.widget_size_half, 2, 1),
        Triple(R.string.widget_size_tiny, 1, 1)
    )
    val options = allOptions.filter { (_, cols, rows) ->
        (cols in minCols..maxCols && rows in minRows..maxRows) ||
            (widget.colSpan == cols && widget.rowSpan == rows)
    }
    GlassDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.widget_menu_title),
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                options.forEach { (labelRes, cols, rows) ->
                    val selected = widget.colSpan == cols && widget.rowSpan == rows
                    TextButton(
                        onClick = { onResize(cols, rows) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                if (configure != null) {
                    TextButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                                        component = configure
                                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widget.id)
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                )
                            }
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.widget_menu_configure),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                TextButton(
                    onClick = onDelete,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.widget_menu_delete),
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.settings_cancel)) }
        }
    )
}

/** Approximate cell width (dp, 4-column grid) and screen density for provider size limits. */
private fun widgetDialogMetrics(context: Context): Pair<Float, Float> {
    val metrics = context.resources.displayMetrics
    val screenWidthDp = context.resources.configuration.screenWidthDp.toFloat()
    val cellW = ((screenWidthDp - 40f - 8f * 3f) / 4f).coerceAtLeast(40f)
    return cellW to metrics.density.coerceAtLeast(0.1f)
}
