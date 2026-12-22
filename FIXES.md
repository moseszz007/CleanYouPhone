# CleanYouPhone — журнал исправлений (22.12.2026)

Основание: полный аудит кода (отчёты `_review/reports/r1–r6`, итог `FINAL-analysis.md`).
Исполнение: субагенты на `opencode-go/deepseek-v4.1-flash`, контроль и приёмка — ведущий инженер.
Проверка: `gradlew assembleDebug assembleRelease testDebugUnitTest` — **BUILD SUCCESSFUL**; юнит-тесты 10/10; release подписан отдельным ключом (apksigner verify пройден).

## P0 — критичные
1. **Drag&drop (HomeGrid.kt):** вставка со сдвигом вместо перезаписи занятого слота; дроп вне сетки отменяется; gap заполняется и исчезает (новые gap не создаются); зона удаления не срабатывает поверх плиток; `order` не перезаписывается во время drag; очистка bounds при утилизации.
2. **Бэкап (SettingsBackup.kt, SettingsRepository.kt):** полный состав (folders/senior/wallpaperPath); `BackupPayload` с nullable-полями; `applyRestore` пишет только присутствующие в JSON поля — senior больше не затирается; поэлементный устойчивый парсинг папок/senior; валидация диапазонов; `ReplaceFileCorruptionHandler` для DataStore; валидация сеттеров (columns/rows/city).
3. **Senior (SeniorHomeScreen.kt):** оверлей «Все приложения» заменяет контент (тапы не протекают на скрытые кнопки); звонок только через диалог подтверждения; тост при отказе в CALL_PHONE.
4. **Back-навигация (LauncherRoot.kt):** шесть конфликтующих BackHandler заменены одним резолвером с приоритетом reorder→wallpapers→seniorSettings→settings→drawer; `startReorder()` закрывает drawer.
5. **Краш запуска (LauncherViewModel.kt):** `launch()` с runCatching + fallback `getLaunchIntentForPackage` + refresh + тост ошибки; `launchShortcut` проверяет результат.
6. **Подпись release (app/build.gradle.kts):** отдельный ключ из `keystore.properties` (в .gitignore) с fallback на debug; ProGuard-правила расширены (keep util/model, номера строк крашей).

## P1 — высокие
- **Жесты HomeGrid:** drag только после long-press (движение до таймаута отдаётся прокрутке); порог «меню vs drag» — touchSlop вместо 0.5px; guard от второго пальца; пороги свайпов в dp (20/24dp); колбэки через rememberUpdatedState.
- **Тема (Theme.kt/Color.kt/Glass.kt/Type.kt):** полная схема M3 (~30 слотов), настоящая AMOLED (чёрные контейнеры), outline 30% альфы, onPrimary по яркости акцента, strong-подложка попапов всегда тёмная (белый текст читается в светлой теме), типографика с lineHeight.
- **Док-пикер (LauncherSettingsScreen.kt):** замена/обмен по индексу без сдвига слотов и без потери дубликатов.
- **Гонки настроек (VM):** все read-modify-write под `settingsMutex` с чтением `settingsRepository.settings.first()`; `loadWallpapers` — Job с отменой, seed per-session, дедупликация, `wallpaperHasMore` из meta.last_page; фоны перезагружаются только при смене wallpaperPath (distinctUntilChanged).
- **Погода (WeatherRepository.kt):** при ошибке возвращается кэш того же города; кэш геокодинга (включая имя); общий таймаут 45с; полная карта WMO (50–67/80–84 дождь, 68–79/85–90 снег, ≥95 гроза); лимит ответа. Город — только ручной ввод (по требованию заказчика), дефолт сохранён.
- **Обои (WallpaperApi/WallpaperStore):** seed параметром, `WallpaperPage(items, seed, lastPage)`; атомарные @Volatile кэш-пары; запись tmp+rename с валидацией изображения; лимиты 4/8/30 МБ; санитизация id; clearCache чистит thumbCache; clearOld инвалидирует кэши удалённых файлов; CancellationException пробрасывается.
- **AppRepository:** LRU-кэш иконок 32 МБ с ключом pkg/activity; при сбое загрузки предыдущий список сохраняется; catch(Exception) с пробросом отмены; RECEIVER_NOT_EXPORTED; пропуск EXTRA_REPLACING; кэш дефолтного дока в VM.
- **AppDrawer:** секции по Collator (кириллица/латиница корректно), сброс прокрутки при поиске, web-поиск первым элементом с trim, компактный алфавитный индекс без перекрытия сетки, activeLetter через try/finally, один Job скролла, IME Search + imePadding.
- **Senior:** прокручиваемый LazyColumn (крупный fontScale больше не вытесняет сетку); кнопки по SeniorSize (18/20/22sp); громкость — try/catch (DND), актуальное состояние через RINGER_MODE_CHANGED, без молчаливого NORMAL при понижении; фонарик — проверка FEATURE_CAMERA_FLASH, TorchCallback, тосты отказов, не гаснет при уходе с экрана; настройки senior в контрастной палитре с крупными шрифтами; валидация номера + сброс имени при правке; выбор основного номера (IS_PRIMARY) off-main; перемещение по видимому списку.
- **Экран обоев:** состояние ошибки миниатюры (BrokenImage) вместо вечного спиннера; блокировка тапов при applying; подтверждение применения; «Ещё» только при hasMore.
- **Шторка (StatusBarUtils):** явный Boolean-результат, fallback-имя метода, лог; тост при неудаче.

## P2 — средние
- goHome() закрывает все попапы (homeEpoch + folderPickerApp в VM), сбрасывает anchor/shortcuts.
- FolderPopup показывает актуальную папку (по id из homeItems), закрывается при исчезновении; подтверждение удаления; валидация переименования; адаптивная ширина.
- FolderPickerPopup: прокрутка с лимитом высоты, пустое состояние.
- Подтверждения «Очистить избранное»/«Убрать обои»; защита импорта runCatching; валидация города (непустой, ≤64).
- Удалена мёртвая настройка «строки избранного» (не работала) и мёртвый flow favoriteApps.
- «Добавить в док» больше не показывается для приложений уже в доке; moveToDock не удаляет из избранного впустую.
- clearWallpaper сохраняет категорию применённых обоев; closeWallpapers сбрасывает ошибку.
- Часы: системный 12/24ч, запомненные форматтеры; иконка погоды озвучивается.
- DockBar учитывает glass/accent; подсветка primary; очистка bounds.
- Батарея: парсинг intent без повторного registerReceiver, флаги known/full, NOT_EXPORTED.
- Ярлыки: фильтр подписей до take(4); launch возвращает Boolean.
- Сезонный фон: орнаменты в remember (без Random на каждый draw); seasonFor — чистая функция.
- Локальные состояния попапов сбрасываются по Home; rememberSaveable для senior-состояний.

## Доступность
- Плитки HomeGrid: семантические onClick/onLongClick + contentDescription (TalkBack теперь может запускать приложения).
- AppTile/FolderTile: без двойного озвучивания, агрегированная семантика папки, заглушка пустой папки, бейдж «+N».
- Попапы/меню: touch targets ≥48dp, Role.Button, onClickLabel; кнопка «×» 48dp с описанием.
- Настройки: semantics{selected}, toggleable-строки, описания выбранных пунктов.

## Локализация
- Все пользовательские строки вынесены в `res/values/strings.xml` (RU) и `res/values-en/strings.xml` (EN): 170 строк + plurals (счётчик приложений папки). Заголовки категорий обоев/сезонов/состояний погоды — через titleRes/conditionRes. Сообщения VM — через getString.

## Тесты
- `SettingsBackupTest` (5): round-trip всех полей, старый формат, битая версия, битый элемент папки, невалидный gridColumns.
- `SeasonTest` (3): границы сезонов/новогоднего периода, fromKey.
- `WeatherMappingTest` (2): полная карта WMO condition/iconRes.

## Инфраструктура
- `local.properties` (SDK), `keystore.properties` + `release.keystore` (gitignore), ProGuard keep-правила, `testImplementation org.json:json:20240303`.

## Осталось / рекомендации (вне этого прохода)
- Проверить на устройстве: шторка уведомлений по версиям Android, RTL-раскладка, fontScale 1.3–2.0, поведение WhileSubscribed после выключения экрана.
- targetSdk/compileSdk 35+ (требование Play с 08.2025) — отдельным проходом с проверкой edge-to-edge.
- Продуктовые функции из аудита (страницы экрана, drag-в-папку, undo, бейджи, виджеты, SOS/PIN/несколько контактов, геолокация не требуется — город вручную).
- Deprecation-предупреждения (NestedScrollSource.Drag, Icons.Filled.Chat/VolumeUp → AutoMirrored) — косметика.
- condition() оставлен для тестов; в UI используется conditionRes().
