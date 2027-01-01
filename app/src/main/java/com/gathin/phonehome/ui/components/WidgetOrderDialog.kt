package com.gathin.phonehome.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.gathin.phonehome.R
import com.gathin.phonehome.data.model.HomeWidgets

/** Page 0: change the order of the built-in widgets (swap rows with the arrows). */
@Composable
fun WidgetOrderDialog(
    widgets: List<String>,
    onMove: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val known = widgets.filter { it in HomeWidgets.ALL }
    GlassDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.widget_order_title),
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.settings_done)) }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                known.forEachIndexed { index, token ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(widgetLabelRes(token)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        )
                        IconButton(onClick = { onMove(index, index - 1) }, enabled = index > 0) {
                            Icon(
                                Icons.Outlined.KeyboardArrowUp,
                                contentDescription = stringResource(R.string.widget_order_up),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = { onMove(index, index + 1) }, enabled = index < known.lastIndex) {
                            Icon(
                                Icons.Outlined.KeyboardArrowDown,
                                contentDescription = stringResource(R.string.widget_order_down),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    )
}

private fun widgetLabelRes(token: String): Int = when (token) {
    HomeWidgets.CLOCK_WEATHER -> R.string.widget_clock_weather
    HomeWidgets.CLOCK_TILE -> R.string.widget_clock_tile
    HomeWidgets.CLOCK_DIGITAL -> R.string.widget_clock_digital
    HomeWidgets.WEATHER_TILE -> R.string.widget_weather_tile
    HomeWidgets.WEATHER_FORECAST -> R.string.widget_weather_forecast
    else -> R.string.widget_clock_weather
}
