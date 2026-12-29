package com.gathin.phonehome.data.model

/** Folder groups used by the automatic "sort apps into folders" action. */
enum class AutoFolderKind(val key: String) {
    FINANCE("finance"),
    SHOPPING("shopping"),
    SOCIAL("social"),
    GAMES("games"),
    MAPS("maps"),
    HEALTH("health"),
    FOOD("food"),
    TRAVEL("travel"),
    MUSIC("music"),
    PHOTO("photo"),
    AI("ai"),
    WORK("work"),
    INTERNET("internet"),
    UTILITIES("utilities");

    companion object {
        fun fromKey(key: String?): AutoFolderKind? =
            entries.firstOrNull { it.key == key }
    }
}

/** Minimal app description needed by [AutoFolders]; keeps the classifier free of Android types. */
data class AutoFolderApp(
    val packageName: String,
    val label: String,
    /** Mirrors ApplicationInfo.category (0 / -1 = undefined). */
    val category: Int = 0
)

/**
 * Heuristic classifier that groups apps into folders by label / package keywords and, when
 * present, by the standard Android application category. Only confident matches are classified;
 * everything else stays on the home screen untouched.
 */
object AutoFolders {
    // ApplicationInfo.CATEGORY_GAME (stable since API 26). Other category values are not
    // trusted: some OEM builds (seen on TECNO Android 16) report CATEGORY_MAPS (7) for many
    // unrelated apps, which used to dump them into the maps folder.
    private const val CAT_GAME = 2

    private val kindsInOrder = listOf(
        AutoFolderKind.GAMES,
        AutoFolderKind.FINANCE,
        AutoFolderKind.HEALTH,
        AutoFolderKind.FOOD,
        AutoFolderKind.SHOPPING,
        AutoFolderKind.MAPS,
        AutoFolderKind.TRAVEL,
        AutoFolderKind.MUSIC,
        AutoFolderKind.PHOTO,
        AutoFolderKind.SOCIAL,
        AutoFolderKind.AI,
        AutoFolderKind.WORK,
        AutoFolderKind.INTERNET,
        AutoFolderKind.UTILITIES
    )

    private val keywords: Map<AutoFolderKind, List<String>> = mapOf(
        AutoFolderKind.GAMES to listOf(
            "game", "games", "игр", "игра", "игры", "minecraft", "майнкрафт", "gta", "pubg",
            "brawl", "clash", "genshin", "standoff", "roblox", "terraria", "among us",
            "monopoly", "монополия", "steam", "xbox", "playstation", "эмулятор", "emulator",
            "retro", "nintendo", "sega", "solitare", "косынка", "пасьянс", "шахмат",
            "dead cells", "max payne", "tmnt", "pascal", "sx2", "armsx", "ppsspp",
            "duckstation", "retroarch", "dolphin", "epsxe", "yuzu", "cemu", "winlator",
            "exagear", "mobox", "aether", "citra", "desmume", "flycast", "dosbox", "vkquake",
            "doom", "quake", "half-life", "сапёр", "saper", "2048", "sudoku", "судоку"
        ),
        AutoFolderKind.FINANCE to listOf(
            "банк", "bank", "сбер", "sber", "тинькофф", "tinkoff", "tbank", "втб", "vtb",
            "alfa", "альфа", "газпромбанк", "gazprombank", "открытие", "otkritie",
            "sovcombank", "совкомбанк", "raiffeisen", "райффайзен", "rosbank", "росбанк",
            "псб", "psb", "pochtabank", "почтабанк", "юmoney", "юмани", "yumani", "wallet",
            "кошел", "halva", "халва", "credit", "кредит", "ипотек", "вклад", "инвест",
            "брокер", "finam", "финам", "binance", "bybit", "crypto", "крипт", "страхов",
            "insure", "тинькофф страхование", "сравни", "mir pay", "mirpay", "ozon банк"
        ),
        AutoFolderKind.HEALTH to listOf(
            "аптек", "apteka", "aptek", "здоров", "health", "фитнес", "fitness", "шагомер",
            "pedometer", "medical", "медицин", "doctor", "врач", "поликлиник", "zdorovie",
            "доктор", "рядно", "emias", "емис", "стоматолог", "клиник", "таблет", "pill",
            "samsung health", "mi fitness", "huawei health", "мед"
        ),
        AutoFolderKind.FOOD to listOf(
            "еда", "eda", "food", "доставка", "delivery", "kfc", "mcdonald", "вкусно",
            "burger", "burgerking", "pizza", "пицц", "sushi", "суши", "dodo", "додо",
            "кофе", "coffee", "restaurant", "ресторан", "cafe", "кафе", "самокат", "samokat"
        ),
        AutoFolderKind.SHOPPING to listOf(
            "ozon", "озон", "wildberries", "вайлдберриз", "market", "маркет", "avito",
            "авито", "aliexpress", "алиэкспресс", "shop", "магазин", "лента", "пятероч",
            "пятёроч", "перекрест", "перекрёст", "dns", "mvideo", "мвидео", "detmir",
            "детмир", "magnit", "магнит", "ашан", "auchan", "sbermarket", "сбермаркет",
            "купер", "lavka", "лавка", "заказ", "dostavka", "доставка", "сдэк", "cdek",
            "boxberry", "почта", "fixprice", "fix price", "ozon", "перекрёсток", "верный",
            "google play", "play store"
        ),
        AutoFolderKind.MAPS to listOf(
            "карт", "maps", "навигатор", "нави", "navi", "2гис", "2gis", "gps", "такси",
            "taxi", "транспорт", "transport", "метро", "metro", "ржд", "rzd", "uber",
            "ситимобил", "citymobil", "делимобил", "delimobil", "каршеринг", "bus", "автобус",
            "самокат", "whoosh", "юrent", "urent", "поехали", "везет", "везёт", "osmand",
            "organic maps", "organicmaps", "maps.me", "mapy", "навигация"
        ),
        AutoFolderKind.TRAVEL to listOf(
            "travel", "путеш", "booking", "ostrovok", "островок", "airbnb", "tripadvisor",
            "тур", "отел", "hotel", "авиабилет", "tickets", "билеты", "tutu", "туту",
            "aviasales", "авиасейл", "aeroflot", "аэрофлот", "победа", "utair", "s7",
            "яндекс путешествия", "путешествия"
        ),
        AutoFolderKind.MUSIC to listOf(
            "music", "музык", "spotify", "soundcloud", "плеер", "player", "podcast",
            "подкаст", "радио", "radio", "аудио", "audio", "boom", "бум",
            "shazam", "song", "песн", "fmplay", "aimp"
        ),
        AutoFolderKind.PHOTO to listOf(
            "gallery", "галерея", "photo", "фото", "video", "видео", "камера", "camera",
            "capcut", "snapseed", "lightroom", "picsart", "inshot", "viva", "viva",
            "editor", "редактор", "collage", "коллаж", "scan", "скан", "qr", "видеоредактор",
            "фоторедактор"
        ),
        AutoFolderKind.SOCIAL to listOf(
            "telegram", "телеграм", "whatsapp", "ватсап", "viber", "вайбер", "signal",
            "вконтакте", "vkontakte", "instagram", "инстаграм", "tiktok", "тикток",
            "одноклассник", "threads", "discord", "facebook", "messenger", "мессенджер",
            "соцсет", "знакомств", "tinder", "badoo", "pikabu", "пикабу", "reddit",
            "likee", "snapchat", "wechat", "imo", "sms", "смс", "сообщен", "чат", "max"
        ),
        AutoFolderKind.AI to listOf(
            "chatgpt", "openai", "anthropic", "claude", "deepseek", "grok", "perplexity",
            "copilot", "gemini", "нейросет", "ии-ассистент", "ai assistant", "qwen", "mistral",
            "character.ai", "character ai", "midjourney", "stable diffusion", "suno", "udio"
        ),
        AutoFolderKind.WORK to listOf(
            "docs", "документ", "word", "excel", "powerpoint", "office", "pdf", "заметк",
            "notes", "to do", "todo", "календар", "calendar", "translate", "переводчик", "почта", "mail",
            "gmail", "cloud", "облако", "диск", "drive", "dropbox", "360", "zoom", "teams",
            "slack", "skype", "meet", "сканер"
        ),
        AutoFolderKind.INTERNET to listOf(
            "browser", "браузер", "chrome", "firefox", "opera", "edge", "яндекс", "yandex",
            "duckduckgo", "safari", "tor", "vpn", "proxy", "wireguard", "openvpn", "internet",
            "интернет", "http", "dns", "hiddify", "nekobox", "byebyedpi", "warp", "xray",
            "v2ray", "shadowsocks", "clash", "zerotier", "tailscale", "cloudflare"
        ),
        AutoFolderKind.UTILITIES to listOf(
            "файл", "file", "проводник", "калькулятор", "calculator", "часы", "clock",
            "клавиатур", "keyboard", "утилит", "utility", "tools", "безопасн", "security",
            "antivirus", "антивирус", "cleaner", "чистк", "battery", "батаре", "recorder",
            "диктофон", "voice", "compass", "компас", "flashlight", "фонар", "level",
            "уровень", "ruler", "линейк", "widget", "виджет", "launcher", "лаунчер",
            "clone", "клон", "parallel", "двойник", "activity", "запуск", "nfc", "ir",
            "пульт", "remote", "термометр", "шумомер", "люксметр", "сканер qr", "x-plore",
            "xplore", "zarchiver", "archiver", "архиватор", "shizuku", "termux", "adguard",
            "adguard", "torrent", "localsend", "send files", "kde connect", "apk", "installer",
            "appcontrol", "adb", "reappzuku", "obtainx", "catima", "keepass", "aladdin",
            "2fa", "droidocr", "ocr", "system panel", "devcheck", "device info",
            "сведения об устройстве", "cpu-z", "aida64", "wifi", "wi-fi", "анализатор",
            "fdm", "download manager", "smart home", "smarthome", "tracemeister", "умный дом"
        )
    )

    private fun normalize(text: String): String =
        text.lowercase().replace('ё', 'е')

    private fun tokenize(normalized: String): Set<String> =
        normalized.split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() }.toSet()

    /** Value stored in user overrides meaning "never auto-sort this app". */
    const val OVERRIDE_NONE = "none"

    /**
     * Curated exact package ids for popular (mostly Russian and global) apps. Package lookup
     * beats keyword matching, so tricky names ("Море карт", "Магнит", "Игры") never end up
     * in the wrong folder. Keys are lowercase package names.
     */
    private val builtinKnown: Map<String, AutoFolderKind> = mapOf(
        // Finance
        "ru.sberbankmobile" to AutoFolderKind.FINANCE,
        "com.idamob.tinkoff.android" to AutoFolderKind.FINANCE,
        "ru.tinkoff.mb" to AutoFolderKind.FINANCE,
        "ru.tinkoff.investing" to AutoFolderKind.FINANCE,
        "ru.vtb24.mobilebanking.android" to AutoFolderKind.FINANCE,
        "ru.alfabank.mobile.android" to AutoFolderKind.FINANCE,
        "ru.sovcombank.halva" to AutoFolderKind.FINANCE,
        "ru.nspk.mirpay" to AutoFolderKind.FINANCE,
        "ru.ozon.fintech" to AutoFolderKind.FINANCE,
        "ru.yandex.bank" to AutoFolderKind.FINANCE,
        // Shopping
        "ru.ozon.app.android" to AutoFolderKind.SHOPPING,
        "ru.wildberries" to AutoFolderKind.SHOPPING,
        "com.avito.android" to AutoFolderKind.SHOPPING,
        "com.aliexpress.buyer" to AutoFolderKind.SHOPPING,
        "ru.beru.android" to AutoFolderKind.SHOPPING,
        "ru.yandex.market" to AutoFolderKind.SHOPPING,
        // Social
        "org.telegram.messenger" to AutoFolderKind.SOCIAL,
        "org.telegram.messenger.web" to AutoFolderKind.SOCIAL,
        "org.thunderdog.challegram" to AutoFolderKind.SOCIAL,
        "tw.nekomimi.nekogram" to AutoFolderKind.SOCIAL,
        "com.whatsapp" to AutoFolderKind.SOCIAL,
        "com.whatsapp.w4b" to AutoFolderKind.SOCIAL,
        "com.viber.voip" to AutoFolderKind.SOCIAL,
        "org.thoughtcrime.securesms" to AutoFolderKind.SOCIAL,
        "com.vkontakte.android" to AutoFolderKind.SOCIAL,
        "ru.ok.android" to AutoFolderKind.SOCIAL,
        "com.instagram.android" to AutoFolderKind.SOCIAL,
        "com.zhiliaoapp.musically" to AutoFolderKind.SOCIAL,
        "com.ss.android.ugc.trill" to AutoFolderKind.SOCIAL,
        "com.facebook.katana" to AutoFolderKind.SOCIAL,
        "com.facebook.orca" to AutoFolderKind.SOCIAL,
        "com.discord" to AutoFolderKind.SOCIAL,
        "com.twitter.android" to AutoFolderKind.SOCIAL,
        "com.snapchat.android" to AutoFolderKind.SOCIAL,
        "com.pinterest" to AutoFolderKind.SOCIAL,
        "com.reddit.frontpage" to AutoFolderKind.SOCIAL,
        // Games
        "com.mojang.minecraftpe" to AutoFolderKind.GAMES,
        "com.rockstargames.gtasa" to AutoFolderKind.GAMES,
        "com.rockstargames.gtavc" to AutoFolderKind.GAMES,
        "com.rockstargames.gta3" to AutoFolderKind.GAMES,
        "com.playdigious.deadcells" to AutoFolderKind.GAMES,
        "com.tencent.ig" to AutoFolderKind.GAMES,
        "com.supercell.brawlstars" to AutoFolderKind.GAMES,
        "com.supercell.clashofclans" to AutoFolderKind.GAMES,
        "com.supercell.clashroyale" to AutoFolderKind.GAMES,
        "com.mihoyo.genshinimpact" to AutoFolderKind.GAMES,
        "com.axlebolt.standoff2" to AutoFolderKind.GAMES,
        "com.roblox.client" to AutoFolderKind.GAMES,
        "org.ppsspp.ppsspp" to AutoFolderKind.GAMES,
        "org.ppsspp.ppssppgold" to AutoFolderKind.GAMES,
        "com.github.stenzek.duckstation" to AutoFolderKind.GAMES,
        "com.retroarch" to AutoFolderKind.GAMES,
        "com.retroarch.aarch64" to AutoFolderKind.GAMES,
        "org.dolphinemu.dolphinemu" to AutoFolderKind.GAMES,
        "com.epsxe.epsxe" to AutoFolderKind.GAMES,
        // Maps / transport
        "ru.yandex.yambl" to AutoFolderKind.MAPS,
        "ru.yandex.maps" to AutoFolderKind.MAPS,
        "ru.yandex.taxi" to AutoFolderKind.MAPS,
        "com.google.android.apps.maps" to AutoFolderKind.MAPS,
        "com.navitel" to AutoFolderKind.MAPS,
        "ru.dublgis.dgismobile" to AutoFolderKind.MAPS,
        "net.osmand.plus" to AutoFolderKind.MAPS,
        "net.osmand" to AutoFolderKind.MAPS,
        // Health
        "ru.apteka.plus" to AutoFolderKind.HEALTH,
        // Food
        "ru.yandex.eda" to AutoFolderKind.FOOD,
        "ru.foodfox.client" to AutoFolderKind.FOOD,
        "ru.dodopizza.app" to AutoFolderKind.FOOD,
        // Music
        "ru.yandex.music" to AutoFolderKind.MUSIC,
        "com.aimp.player" to AutoFolderKind.MUSIC,
        "com.shazam.android" to AutoFolderKind.MUSIC,
        "com.spotify.music" to AutoFolderKind.MUSIC,
        "com.soundcloud.android" to AutoFolderKind.MUSIC,
        // Photo
        "com.google.android.apps.photos" to AutoFolderKind.PHOTO,
        "com.lemon.lvoverseas" to AutoFolderKind.PHOTO,
        "com.lemon.lv" to AutoFolderKind.PHOTO,
        "com.niksoftware.snapseed" to AutoFolderKind.PHOTO,
        "com.adobe.lrmobile" to AutoFolderKind.PHOTO,
        "com.picsart.studio" to AutoFolderKind.PHOTO,
        // AI
        "com.openai.chatgpt" to AutoFolderKind.AI,
        "com.anthropic.claude" to AutoFolderKind.AI,
        "com.deepseek.chat" to AutoFolderKind.AI,
        "ai.x.grok" to AutoFolderKind.AI,
        // Work
        "com.google.android.gm" to AutoFolderKind.WORK,
        "com.microsoft.office.word" to AutoFolderKind.WORK,
        "com.microsoft.office.excel" to AutoFolderKind.WORK,
        "com.microsoft.office.powerpoint" to AutoFolderKind.WORK,
        "com.microsoft.office.outlook" to AutoFolderKind.WORK,
        "com.google.android.apps.docs" to AutoFolderKind.WORK,
        "ru.yandex.disk" to AutoFolderKind.WORK,
        "com.google.android.calendar" to AutoFolderKind.WORK,
        "com.google.android.keep" to AutoFolderKind.WORK,
        "com.evernote" to AutoFolderKind.WORK,
        "net.cozic.joplin" to AutoFolderKind.WORK,
        "com.microsoft.teams" to AutoFolderKind.WORK,
        "us.zoom.videomeetings" to AutoFolderKind.WORK,
        "com.dropbox.android" to AutoFolderKind.WORK,
        "ru.yandex.mail" to AutoFolderKind.WORK,
        // Internet / browsers / VPN
        "com.android.chrome" to AutoFolderKind.INTERNET,
        "org.mozilla.firefox" to AutoFolderKind.INTERNET,
        "com.opera.browser" to AutoFolderKind.INTERNET,
        "com.opera.mini.native" to AutoFolderKind.INTERNET,
        "com.microsoft.emmx" to AutoFolderKind.INTERNET,
        "com.yandex.browser" to AutoFolderKind.INTERNET,
        "com.duckduckgo.mobile.android" to AutoFolderKind.INTERNET,
        "com.brave.browser" to AutoFolderKind.INTERNET,
        "org.torproject.torbrowser" to AutoFolderKind.INTERNET,
        "app.hiddify.com" to AutoFolderKind.INTERNET,
        "io.nekohasekai.sagernet" to AutoFolderKind.INTERNET,
        "com.wireguard.android" to AutoFolderKind.INTERNET,
        "de.blinkt.openvpn" to AutoFolderKind.INTERNET,
        // Utilities
        "com.lonelycatgames.xplore" to AutoFolderKind.UTILITIES,
        "ru.zdevs.zarchiver" to AutoFolderKind.UTILITIES,
        "ru.zdevs.zarchiver.pro" to AutoFolderKind.UTILITIES,
        "com.termux" to AutoFolderKind.UTILITIES,
        "moe.shizuku.privileged.api" to AutoFolderKind.UTILITIES,
        "com.adguard.android" to AutoFolderKind.UTILITIES,
        "org.localsend.localsend_app" to AutoFolderKind.UTILITIES,
        "org.kde.kdeconnect_tp" to AutoFolderKind.UTILITIES,
        "com.yablio.sendfilestotv" to AutoFolderKind.UTILITIES,
        "me.hackerchick.catima" to AutoFolderKind.UTILITIES,
        "com.beemdevelopment.aegis" to AutoFolderKind.UTILITIES,
        "com.kunzisoft.keepass.free" to AutoFolderKind.UTILITIES,
        "com.kunzisoft.keepass.dx" to AutoFolderKind.UTILITIES,
        "com.foxdebug.acodefree" to AutoFolderKind.UTILITIES,
        "com.foxdebug.acode" to AutoFolderKind.UTILITIES,
        "com.emanuelef.remote_capture" to AutoFolderKind.UTILITIES
    )

    // Generic game words must match the app title only: package names of non-game apps often
    // contain "game" (e.g. com.lonelycatgames.Xplore -> X-plore, com.gamesir...).
    private val labelOnlyKeywords = setOf("game", "games", "игр", "игра", "игры")

    private fun matches(
        labelText: String,
        labelTokens: Set<String>,
        text: String,
        tokens: Set<String>,
        keyword: String
    ): Boolean {
        val k = normalize(keyword)
        val labelOnly = k in labelOnlyKeywords
        val hay = if (labelOnly) labelText else text
        val toks = if (labelOnly) labelTokens else tokens
        return if (k.length <= 3) k in toks else hay.contains(k)
    }

    /**
     * Returns the folder for [app], or null when no rule matches confidently.
     * Precedence: [overrides] (user's manual choices, [OVERRIDE_NONE] = never sort) →
     * built-in curated package map → [known] (loaded catalog, e.g. the bundled F-Droid index) →
     * keyword rules → system game category as the last resort.
     */
    fun classify(
        app: AutoFolderApp,
        known: Map<String, AutoFolderKind> = emptyMap(),
        overrides: Map<String, String> = emptyMap()
    ): AutoFolderKind? {
        val pkg = app.packageName.lowercase()
        overrides[app.packageName]?.let { value ->
            if (value == OVERRIDE_NONE) return null
            AutoFolderKind.fromKey(value)?.let { return it }
        }
        builtinKnown[pkg]?.let { return it }
        known[pkg]?.let { return it }
        val labelText = normalize(app.label)
        val text = labelText + " " + normalize(app.packageName)
        val tokens = tokenize(text)
        val labelTokens = tokenize(labelText)
        for (kind in kindsInOrder) {
            val words = keywords[kind] ?: continue
            if (words.any { matches(labelText, labelTokens, text, tokens, it) }) return kind
        }
        // Keyword rules win; the system game category is only a fallback for games whose
        // title/package has no recognisable word.
        if (app.category == CAT_GAME) return AutoFolderKind.GAMES
        return null
    }

    /**
     * Groups [apps] by [classify], preserving input order inside every group and dropping
     * groups smaller than [minSize] (a folder with a single icon makes no sense).
     */
    fun group(
        apps: List<AutoFolderApp>,
        minSize: Int = 2,
        known: Map<String, AutoFolderKind> = emptyMap(),
        overrides: Map<String, String> = emptyMap()
    ): Map<AutoFolderKind, List<String>> {
        val buckets = LinkedHashMap<AutoFolderKind, MutableList<String>>()
        val seen = HashSet<String>()
        for (app in apps) {
            if (!seen.add(app.packageName)) continue
            val kind = classify(app, known, overrides) ?: continue
            buckets.getOrPut(kind) { mutableListOf() }.add(app.packageName)
        }
        val result = LinkedHashMap<AutoFolderKind, List<String>>()
        for (kind in kindsInOrder) {
            val list = buckets[kind] ?: continue
            if (list.size >= minSize) result[kind] = list
        }
        return result
    }

    /** Parses the bundled catalog asset (`<packageName> <kindKey>` per line, # comments). */
    fun parseCatalog(lines: Sequence<String>): Map<String, AutoFolderKind> {
        val result = HashMap<String, AutoFolderKind>()
        for (raw in lines) {
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            val parts = line.split(' ', '\t', limit = 2)
            if (parts.size != 2) continue
            val pkg = parts[0].trim().lowercase()
            if (pkg.isEmpty() || '.' !in pkg) continue
            val kind = AutoFolderKind.fromKey(parts[1].trim()) ?: continue
            result[pkg] = kind
        }
        return result
    }
}
