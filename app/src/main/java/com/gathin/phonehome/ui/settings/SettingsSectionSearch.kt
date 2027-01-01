package com.gathin.phonehome.ui.settings

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.lazy.itemsIndexed
import com.gathin.phonehome.ui.components.GlassDialog

/**
 * LazyListScope wrapper that remembers the position of keyed items (the settings section headers),
 * so the quick search can jump to a section with animateScrollToItem.
 */
@OptIn(ExperimentalFoundationApi::class)
internal class SettingsListScope(
    private val delegate: LazyListScope,
    private val positions: MutableMap<String, Int>
) : LazyListScope by delegate {
    private var counter = 0

    override fun item(key: Any?, contentType: Any?, content: @Composable LazyItemScope.() -> Unit) {
        if (key is String) positions[key] = counter
        counter += 1
        delegate.item(key, contentType, content)
    }

    override fun items(
        count: Int,
        key: ((index: Int) -> Any)?,
        contentType: (index: Int) -> Any?,
        itemContent: @Composable LazyItemScope.(index: Int) -> Unit
    ) {
        counter += count
        delegate.items(count, key, contentType, itemContent)
    }

    /** Keyed sticky section header: records its position for the quick search and forwards to the list. */
    fun section(key: String, content: @Composable LazyItemScope.() -> Unit) {
        positions[key] = counter
        counter += 1
        delegate.stickyHeader(key = key) {
            // Opaque background: while the header sticks to the top, scrolled items pass underneath it
            // instead of showing through the header text.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                content()
            }
        }
    }
}

internal data class SettingsSection(val key: String, val titleRes: Int, val keywords: String)

internal val SETTINGS_SECTIONS = listOf(
    SettingsSection("sec_theme", R.string.settings_section_theme, "тема оформление theme dark light amoled"),
    SettingsSection("sec_grid", R.string.settings_section_grid, "сетка колонки иконки подписи grid columns"),
    SettingsSection("sec_home", R.string.settings_section_home, "главный экран страницы шторка home pages"),
    SettingsSection("sec_widgets", R.string.settings_section_widgets, "виджеты часы погода widgets clock"),
    SettingsSection("sec_gestures", R.string.settings_section_gestures, "жесты свайп gestures swipe"),
    SettingsSection("sec_notifications", R.string.settings_section_notifications, "уведомления точки notifications"),
    SettingsSection("sec_senior", R.string.settings_section_senior, "пожилые пенсионеры senior"),
    SettingsSection("sec_wallpapers", R.string.settings_section_wallpapers, "обои фон wallpaper"),
    SettingsSection("sec_appearance", R.string.settings_section_appearance, "оформление стекло эффекты material you dynamic"),
    SettingsSection("sec_season", R.string.settings_section_season, "сезон зима новый год season"),
    SettingsSection("sec_weather", R.string.settings_section_weather, "погода город weather city"),
    SettingsSection("sec_apps", R.string.settings_section_apps, "приложения скрытые подписи apps labels"),
    SettingsSection("sec_dock", R.string.settings_section_dock, "док нижняя панель dock"),
    SettingsSection("sec_app_lock", R.string.settings_section_app_lock, "блокировка приложений pin пароль lock"),
    SettingsSection("sec_backup", R.string.settings_section_backup, "бэкап резервная копия backup restore"),
    SettingsSection("sec_favorites", R.string.settings_section_favorites, "избранное favorites"),
    SettingsSection("sec_updates", R.string.settings_section_updates, "обновления версия updates"),
    SettingsSection("sec_about", R.string.settings_section_about, "о программе диагностика about diagnostics")
)

/** Quick search over the settings sections; picking one scrolls the settings list to it. */
@Composable
fun SettingsSectionSearchDialog(
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val titles = SETTINGS_SECTIONS.map { stringResource(it.titleRes) }
    GlassDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.settings_search_hint),
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.dialog_close)) }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it.take(40) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.settings_search_placeholder)) }
                )
                val q = query.trim().lowercase()
                val rows = SETTINGS_SECTIONS.filterIndexed { index, section ->
                    if (q.isEmpty()) true else {
                        titles[index].lowercase().contains(q) ||
                            section.keywords.split(' ').any { it.isNotEmpty() && (q in it || it in q) }
                    }
                }
                LazyColumn(modifier = Modifier.heightIn(max = 380.dp).padding(top = 8.dp)) {
                    items(rows, key = { it.key }) { section ->
                        TextButton(
                            onClick = { onSelect(section.key) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = titles[SETTINGS_SECTIONS.indexOf(section)],
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    )
}

/** Tablet / expanded-window layout: a rail listing every settings section; tapping one scrolls the list to it. */
@Composable
internal fun SettingsSectionNav(
    modifier: Modifier = Modifier,
    sections: List<SettingsSection> = SETTINGS_SECTIONS,
    onSelect: (String) -> Unit
) {
    val titles = sections.map { stringResource(it.titleRes) }
    LazyColumn(modifier = modifier) {
        itemsIndexed(sections, key = { _, section -> section.key }) { index, section ->
            TextButton(
                onClick = { onSelect(section.key) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = titles[index],
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
