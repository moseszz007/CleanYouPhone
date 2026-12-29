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
    fun recognisesStudioAppsAndUtilities() {
        assertEquals(AutoFolderKind.GAMES, AutoFolders.classify(app("com.playdigious.deadcells", "Dead Cells")))
        assertEquals(AutoFolderKind.GAMES, AutoFolders.classify(app("com.rockstar.maxpayne", "Max Payne")))
        assertEquals(AutoFolderKind.SHOPPING, AutoFolders.classify(app("ru.fixprice.app", "FixPrice")))
        assertEquals(AutoFolderKind.FINANCE, AutoFolders.classify(app("ru.mts.mtspay", "Mir Pay")))
        assertEquals(AutoFolderKind.MAPS, AutoFolders.classify(app("net.osmand.plus", "OsmAnd")))
        assertEquals(AutoFolderKind.UTILITIES, AutoFolders.classify(app("com.lonelycatgames.Xplore", "X-plore")))
        assertEquals(AutoFolderKind.UTILITIES, AutoFolders.classify(app("ru.zdevs.zarchiver", "ZArchiver")))
        assertEquals(AutoFolderKind.UTILITIES, AutoFolders.classify(app("com.termux", "Termux")))
        assertEquals(AutoFolderKind.INTERNET, AutoFolders.classify(app("app.hiddify.com", "Hiddify")))
    }

    @Test
    fun gameCategoryIsFallbackOnlyForUnrecognisedGames() {
        assertEquals(AutoFolderKind.GAMES, AutoFolders.classify(app("com.example.puzzle", "Puzzle Quest", category = 2)))
        // A keyword match wins over the category (TECNO reports category 7 for many apps).
        assertEquals(AutoFolderKind.GAMES, AutoFolders.classify(app("com.gamesir.hunter", "GameSir", category = 7)))
        assertEquals(AutoFolderKind.UTILITIES, AutoFolders.classify(app("com.emanuelef.remote_capture", "PCAPdroid", category = 7)))
        assertEquals(AutoFolderKind.GAMES, AutoFolders.classify(app("com.example.arcade", "Arcade", category = 2)))
    }

    @Test
    fun oemCategorySevenDoesNotPutUnrelatedAppsIntoMaps() {
        // TECNO Android 16 may report ApplicationInfo.category == 7 (MAPS) for arbitrary apps.
        val apps = listOf(
            app("com.example.q1", "Alpha One", category = 7),
            app("com.example.q2", "Beta Two", category = 7),
            app("com.example.q3", "Gamma Three", category = 7)
        )
        for (a in apps) assertNull(AutoFolders.classify(a))
        assertEquals(emptyMap<AutoFolderKind, List<String>>(), AutoFolders.group(apps))
    }

    @Test
    fun knownCatalogAndOverridesBeatKeywords() {
        // "Море карт" would match the maps keyword, but the curated package map wins.
        val morе = app("ru.example.unknown.cards", "Море карт")
        assertEquals(
            AutoFolderKind.FINANCE,
            AutoFolders.classify(morе, overrides = mapOf("ru.example.unknown.cards" to "finance"))
        )
        // OVERRIDE_NONE keeps an app out of any folder even if keywords/known would match.
        val sber = app("ru.sberbankmobile", "СберБанк")
        assertEquals(AutoFolderKind.FINANCE, AutoFolders.classify(sber))
        assertNull(AutoFolders.classify(sber, overrides = mapOf("ru.sberbankmobile" to AutoFolders.OVERRIDE_NONE)))
        // Catalog (e.g. bundled F-Droid index) entries are used by exact package name.
        val known = mapOf("org.example.somegame" to AutoFolderKind.GAMES)
        assertEquals(
            AutoFolderKind.GAMES,
            AutoFolders.classify(app("org.example.somegame", "Some Game"), known = known)
        )
        // User override wins over the catalog too.
        assertEquals(
            AutoFolderKind.SOCIAL,
            AutoFolders.classify(
                app("org.example.somegame", "Some Game"),
                known = known,
                overrides = mapOf("org.example.somegame" to "social")
            )
        )
    }

    @Test
    fun parsesCatalogAssetLines() {
        val map = AutoFolders.parseCatalog(
            sequenceOf(
                "# comment",
                "",
                "com.termux utilities",
                "net.example.app games",
                "badline",
                "com.example.bad unknownkind"
            )
        )
        assertEquals(mapOf("com.termux" to AutoFolderKind.UTILITIES, "net.example.app" to AutoFolderKind.GAMES), map)
    }

    @Test
    fun aiAppsHaveTheirOwnFolder() {
        assertEquals(AutoFolderKind.AI, AutoFolders.classify(app("com.openai.chatgpt", "ChatGPT")))
        assertEquals(AutoFolderKind.AI, AutoFolders.classify(app("com.anthropic.claude", "Claude")))
        assertEquals(AutoFolderKind.AI, AutoFolders.classify(app("com.example.neuro", "Нейросеть")))
        val groups = AutoFolders.group(
            listOf(app("com.openai.chatgpt", "ChatGPT"), app("com.deepseek.chat", "DeepSeek"))
        )
        assertEquals(listOf("com.openai.chatgpt", "com.deepseek.chat"), groups[AutoFolderKind.AI])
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
