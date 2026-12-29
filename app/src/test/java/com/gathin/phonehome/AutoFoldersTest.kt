package com.gathin.phonehome

import com.gathin.phonehome.data.model.AutoFolderApp
import com.gathin.phonehome.data.model.AutoFolderKind
import com.gathin.phonehome.data.model.AutoFolders
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AutoFoldersTest {

    private fun app(pkg: String, label: String, category: Int = 0) = AutoFolderApp(pkg, label, category)

    @Test
    fun classifiesCommonRussianAndEnglishApps() {
        assertEquals(AutoFolderKind.FINANCE, AutoFolders.classify(app("ru.sberbankmobile", "СберБанк")))
        assertEquals(AutoFolderKind.FINANCE, AutoFolders.classify(app("com.idamob.tinkoff.android", "Т-Банк")))
        assertEquals(AutoFolderKind.SHOPPING, AutoFolders.classify(app("ru.ozon.app.android", "Ozon")))
        assertEquals(AutoFolderKind.SOCIAL, AutoFolders.classify(app("org.telegram.messenger", "Telegram")))
        assertEquals(AutoFolderKind.HEALTH, AutoFolders.classify(app("ru.apteka.plus", "Аптека плюс")))
        assertEquals(AutoFolderKind.MAPS, AutoFolders.classify(app("ru.more.cards", "Море карт")))
        assertEquals(AutoFolderKind.INTERNET, AutoFolders.classify(app("com.android.chrome", "Chrome")))
        assertEquals(AutoFolderKind.UTILITIES, AutoFolders.classify(app("com.example.calc", "Калькулятор")))
        assertEquals(AutoFolderKind.GAMES, AutoFolders.classify(app("com.mojang.minecraftpe", "Minecraft")))
        assertEquals(AutoFolderKind.PHOTO, AutoFolders.classify(app("com.example.gallery", "Галерея")))
        assertEquals(AutoFolderKind.FOOD, AutoFolders.classify(app("ru.food.delivery", "Доставка еды")))
    }

    @Test
    fun categoryHintWinsForGamesAndMedia() {
        assertEquals(AutoFolderKind.GAMES, AutoFolders.classify(app("com.pubg.krmobile", "PUBG", category = 2)))
        assertEquals(AutoFolderKind.MUSIC, AutoFolders.classify(app("com.example.player", "Player", category = 1)))
        assertEquals(AutoFolderKind.PHOTO, AutoFolders.classify(app("com.example.edit", "Edit", category = 4)))
    }

    @Test
    fun unknownAppsStayUnclassified() {
        assertNull(AutoFolders.classify(app("com.example.zeta", "Записки обо всём")))
        assertNull(AutoFolders.classify(app("com.example.foo", "КИБЕРПОРТАЛ // X")))
        assertNull(AutoFolders.classify(app("com.example.omega", "Звуки сна")))
    }

    @Test
    fun shortKeywordsMatchWholeTokensOnly() {
        // "max" must not match a label that merely contains those letters.
        assertNull(AutoFolders.classify(app("com.example.maxim", "Maxim")))
        // "мед" only matches as a standalone token.
        assertEquals(AutoFolderKind.HEALTH, AutoFolders.classify(app("ru.example.med", "Мед")))
        assertNull(AutoFolders.classify(app("ru.example.media", "Медиа")))
    }

    @Test
    fun groupsOnlyCategoriesWithAtLeastTwoApps() {
        val apps = listOf(
            app("ru.sberbankmobile", "СберБанк"),
            app("com.idamob.tinkoff.android", "Т-Банк"),
            app("org.telegram.messenger", "Telegram"),
            app("ru.example.unknown", "Просто приложение")
        )
        val groups = AutoFolders.group(apps)
        assertEquals(setOf(AutoFolderKind.FINANCE), groups.keys)
        assertEquals(listOf("ru.sberbankmobile", "com.idamob.tinkoff.android"), groups[AutoFolderKind.FINANCE])
    }

    @Test
    fun groupKeepsInputOrderAndSkipsDuplicates() {
        val apps = listOf(
            app("ru.ozon.app.android", "Ozon"),
            app("ru.wildberries", "Wildberries"),
            app("ru.ozon.app.android", "Ozon"),
            app("ru.avito.android", "Авито")
        )
        val groups = AutoFolders.group(apps)
        assertEquals(
            listOf("ru.ozon.app.android", "ru.wildberries", "ru.avito.android"),
            groups[AutoFolderKind.SHOPPING]
        )
    }
}
