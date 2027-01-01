package com.gathin.phonehome.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gathin.phonehome.R
import com.gathin.phonehome.ui.theme.AppShapes

/** A top-level group on the settings hub; each category screen lists only its own sections. */
internal data class SettingsCategory(
    val key: String,
    val titleRes: Int,
    val subtitleRes: Int,
    val icon: ImageVector,
    val sectionKeys: List<String>
)

internal val SETTINGS_CATEGORIES = listOf(
    SettingsCategory(
        key = "appearance",
        titleRes = R.string.settings_cat_appearance,
        subtitleRes = R.string.settings_cat_appearance_sub,
        icon = Icons.Outlined.Palette,
        sectionKeys = listOf("sec_theme", "sec_appearance", "sec_season", "sec_wallpapers")
    ),
    SettingsCategory(
        key = "home",
        titleRes = R.string.settings_cat_home,
        subtitleRes = R.string.settings_cat_home_sub,
        icon = Icons.Outlined.Home,
        sectionKeys = listOf("sec_grid", "sec_home", "sec_favorites")
    ),
    SettingsCategory(
        key = "gestures",
        titleRes = R.string.settings_cat_gestures,
        subtitleRes = R.string.settings_cat_gestures_sub,
        icon = Icons.Outlined.Gesture,
        sectionKeys = listOf("sec_gestures", "sec_notifications")
    ),
    SettingsCategory(
        key = "widgets",
        titleRes = R.string.settings_cat_widgets,
        subtitleRes = R.string.settings_cat_widgets_sub,
        icon = Icons.Outlined.Widgets,
        sectionKeys = listOf("sec_widgets", "sec_weather")
    ),
    SettingsCategory(
        key = "apps",
        titleRes = R.string.settings_cat_apps,
        subtitleRes = R.string.settings_cat_apps_sub,
        icon = Icons.Outlined.Apps,
        sectionKeys = listOf("sec_apps", "sec_dock")
    ),
    SettingsCategory(
        key = "security",
        titleRes = R.string.settings_cat_security,
        subtitleRes = R.string.settings_cat_security_sub,
        icon = Icons.Outlined.Lock,
        sectionKeys = listOf("sec_senior", "sec_app_lock")
    ),
    SettingsCategory(
        key = "system",
        titleRes = R.string.settings_cat_system,
        subtitleRes = R.string.settings_cat_system_sub,
        icon = Icons.Outlined.Settings,
        sectionKeys = listOf("sec_backup", "sec_updates", "sec_about")
    )
)

internal fun categoryForSection(sectionKey: String): SettingsCategory? =
    SETTINGS_CATEGORIES.firstOrNull { sectionKey in it.sectionKeys }

/** Settings hub: a grid of category cards instead of one long list. */
@Composable
internal fun SettingsHub(
    columns: Int,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(modifier = modifier) {
        items(
            items = SETTINGS_CATEGORIES.chunked(columns),
            key = { row -> row.joinToString(",") { it.key } }
        ) { row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                row.forEach { category ->
                    SettingsCategoryCard(
                        category = category,
                        onClick = { onOpen(category.key) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun SettingsCategoryCard(
    category: SettingsCategory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(AppShapes.L)
    Column(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClickLabel = stringResource(R.string.settings_open), onClick = onClick)
            .heightIn(min = 148.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(AppShapes.M))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = category.icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
        }
        Column {
            Text(
                text = stringResource(category.titleRes),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(category.subtitleRes),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
