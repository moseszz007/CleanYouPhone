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
    WORK("work"),
    INTERNET("internet"),
    UTILITIES("utilities")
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
    // ApplicationInfo.CATEGORY_* values (stable since API 26).
    private const val CAT_AUDIO = 1
    private const val CAT_GAME = 2
    private const val CAT_VIDEO = 3
    private const val CAT_IMAGE = 4
    private const val CAT_SOCIAL = 5
    private const val CAT_MAPS = 7
    private const val CAT_PRODUCTIVITY = 8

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
        AutoFolderKind.WORK,
        AutoFolderKind.INTERNET,
        AutoFolderKind.UTILITIES
    )

    private val keywords: Map<AutoFolderKind, List<String>> = mapOf(
        AutoFolderKind.GAMES to listOf(
            "game", "games", "игр", "игра", "игры", "minecraft", "майнкрафт", "gta", "pubg",
            "brawl", "clash", "genshin", "standoff", "roblox", "terraria", "among us",
            "monopoly", "монополия", "steam", "xbox", "playstation", "эмулятор", "emulator",
            "retro", "nintendo", "sega", "solitare", "косынка", "пасьянс", "шахмат"
        ),
        AutoFolderKind.FINANCE to listOf(
            "банк", "bank", "сбер", "sber", "тинькофф", "tinkoff", "tbank", "втб", "vtb",
            "alfa", "альфа", "газпромбанк", "gazprombank", "открытие", "otkritie",
            "sovcombank", "совкомбанк", "raiffeisen", "райффайзен", "rosbank", "росбанк",
            "псб", "psb", "pochtabank", "почтабанк", "юmoney", "юмани", "yumani", "wallet",
            "кошел", "halva", "халва", "credit", "кредит", "ипотек", "вклад", "инвест",
            "брокер", "finam", "финам", "binance", "bybit", "crypto", "крипт", "страхов",
            "insure", "тинькофф страхование", "сравни"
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
            "boxberry", "почта"
        ),
        AutoFolderKind.MAPS to listOf(
            "карт", "maps", "навигатор", "нави", "navi", "2гис", "2gis", "gps", "такси",
            "taxi", "транспорт", "transport", "метро", "metro", "ржд", "rzd", "uber",
            "ситимобил", "citymobil", "делимобил", "delimobil", "каршеринг", "bus", "автобус",
            "самокат", "whoosh", "юrent", "urent", "поехали", "везет", "везёт"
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
            "shazam", "song", "песн"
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
            "likee", "snapchat", "wechat", "imo", "sms", "смс", "сообщен", "чат"
        ),
        AutoFolderKind.WORK to listOf(
            "docs", "документ", "word", "excel", "powerpoint", "office", "pdf", "заметк",
            "notes", "календар", "calendar", "translate", "переводчик", "почта", "mail",
            "gmail", "cloud", "облако", "диск", "drive", "dropbox", "360", "zoom", "teams",
            "slack", "skype", "meet", "сканер"
        ),
        AutoFolderKind.INTERNET to listOf(
            "browser", "браузер", "chrome", "firefox", "opera", "edge", "яндекс", "yandex",
            "duckduckgo", "safari", "tor", "vpn", "proxy", "wireguard", "openvpn", "internet",
            "интернет", "http", "dns"
        ),
        AutoFolderKind.UTILITIES to listOf(
            "файл", "file", "проводник", "калькулятор", "calculator", "часы", "clock",
            "клавиатур", "keyboard", "утилит", "utility", "tools", "безопасн", "security",
            "antivirus", "антивирус", "cleaner", "чистк", "battery", "батаре", "recorder",
            "диктофон", "voice", "compass", "компас", "flashlight", "фонар", "level",
            "уровень", "ruler", "линейк", "widget", "виджет", "launcher", "лаунчер",
            "clone", "клон", "parallel", "двойник", "activity", "запуск", "nfc", "ir",
            "пульт", "remote", "термометр", "шумомер", "люксметр", "сканер qr"
        )
    )

    private fun normalize(text: String): String =
        text.lowercase().replace('ё', 'е')

    private fun tokenize(normalized: String): Set<String> =
        normalized.split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() }.toSet()

    private fun matches(text: String, tokens: Set<String>, keyword: String): Boolean {
        val k = normalize(keyword)
        return if (k.length <= 3) k in tokens else text.contains(k)
    }

    /** Returns the folder for [app], or null when no rule matches confidently. */
    fun classify(app: AutoFolderApp): AutoFolderKind? {
        when (app.category) {
            CAT_GAME -> return AutoFolderKind.GAMES
            CAT_MAPS -> return AutoFolderKind.MAPS
            CAT_AUDIO -> return AutoFolderKind.MUSIC
            CAT_VIDEO, CAT_IMAGE -> return AutoFolderKind.PHOTO
            CAT_SOCIAL -> return AutoFolderKind.SOCIAL
            CAT_PRODUCTIVITY -> return AutoFolderKind.WORK
        }
        val text = normalize(app.label) + " " + normalize(app.packageName)
        val tokens = tokenize(text)
        for (kind in kindsInOrder) {
            val words = keywords[kind] ?: continue
            if (words.any { matches(text, tokens, it) }) return kind
        }
        return null
    }

    /**
     * Groups [apps] by [classify], preserving input order inside every group and dropping
     * groups smaller than [minSize] (a folder with a single icon makes no sense).
     */
    fun group(apps: List<AutoFolderApp>, minSize: Int = 2): Map<AutoFolderKind, List<String>> {
        val buckets = LinkedHashMap<AutoFolderKind, MutableList<String>>()
        val seen = HashSet<String>()
        for (app in apps) {
            if (!seen.add(app.packageName)) continue
            val kind = classify(app) ?: continue
            buckets.getOrPut(kind) { mutableListOf() }.add(app.packageName)
        }
        val result = LinkedHashMap<AutoFolderKind, List<String>>()
        for (kind in kindsInOrder) {
            val list = buckets[kind] ?: continue
            if (list.size >= minSize) result[kind] = list
        }
        return result
    }
}
