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

## Доработка 2 (22.12.2026, по жалобам на устройстве)
- **120 Гц (MainActivity.kt):** `applyHighRefreshRate()` в `onCreate`/`onResume` выставляет `WindowManager.LayoutParams.preferredRefreshRate` = максимальная `display.supportedModes[].refreshRate` (API 30+ `display`, иначе `windowManager.defaultDisplay`; API 35+ `Window.setFrameRate` не используется — SDK 34). Подтверждено: `dumpsys display` → `renderFrameRate 120.00001` (было 60.000004).
- **Жесты HomeGrid.kt (переписаны):**
  - нормальный режим — один `awaitEachGesture`: тап (отпускание без сдвига > touchSlop до longPressTimeout) → `onLaunch`/`onOpenFolder`; сдвиг до таймаута → отдаём скроллу; long-press → haptic, drag; отпускание без движения → меню (`onLongPress`); отпускание после движения → `finishDrop`; очистка в `finally`;
  - подсветка дока при входе в dockRect; drag-overlay, корзина и скрытие исходной плитки только после реального движения (`dragActive`), а не сразу по long-press;
  - `slotAt()` считает ячейку от центра anchor-плитки, колонка ограничивается `0 until columns` (раньше `roundToInt` от левого края уводил дропы в соседнюю ячейку / возвращал null);
  - `finishDrop(item, pointerRoot, overDock, deleteRect)`: `deleteTargetRect` снимается до `clearDragState()` — корзина срабатывает и по кругу, и по области над сеткой;
  - reorder-режим: убран `skipFirstDrag` (иконка не отстаёт от пальца), скролл сетки отключён (`userScrollEnabled = !reorderMode`).
- **Senior (SeniorHomeScreen.kt):** подпись `SeniorActionCard` подбирается `TextMeasurer` до одной строки (`maxLines = 1`, `softWrap = false`, `Ellipsis`, минимум 14sp) — «Сообщения» в верхних кнопках больше не переносится «Сообщени/я».

Проверено на устройстве (Realme RMX3474, Android 14, 1080×2412): `renderFrameRate 120.00001`; тап открывает папку и запускает приложения; drag в сетке (перестановка), в пустую зону (в конец), в док (4-й слот, убирается с сетки), в корзину (удаление с главного); long-press без движения открывает меню; «Переместить» → drag → «Готово» (порядок сохраняется после перезапуска); senior-экран — «Сообщения» и «Телефон» в одну строку. `dumpsys gfxinfo` на drag: 71 кадр, janky 19.7%, 50th 11 мс, 90th 16 мс, 95th 17 мс, GPU 50th 5 мс. Логкат без FATAL/ANR. Сборки: `assembleRelease`, `testDebugUnitTest` — BUILD SUCCESSFUL.

## Доработка 3 (23.12.2026) — взаимодействие с иконками и папками (в духе Lawnchair)
- **Drag в папку (HomeGrid.kt + LauncherViewModel.kt):** при перетаскивании приложения на плитку папки папка подсвечивается рамкой (`hoverFolderKey`), дроп добавляет приложение в папку (`onDropToFolder` → `addToFolder`), плитка убирается с сетки; из дока приложение при этом удаляется (`addToFolder`).
- **Создание папки перетаскиванием (HomeGrid.kt + VM):** перетаскивание приложения на другое приложение с удержанием ~600 мс подсвечивает цель рамкой и даёт haptic (`combineArmed`), дроп создаёт папку из двух приложений (`createFolderFromApps`: папка встаёт на место цели, оба приложения убираются из избранного и дока).
- **Папка (FolderPopup.kt):**
  - сетка приложений папки в порядке `folder.packages`, долгое нажатие + перетаскивание — **перестановка внутри папки** (`reorderFolderApps`);
  - при перетаскивании сверху появляется красная зона **«Убрать из папки»** (без сдвига сетки) — дроп на неё или за пределы сетки удаляет приложение из папки (`removeFromFolder`);
  - кнопка **«+»** — выбор приложения из свободных (не входящих ни в одну папку) и добавление в папку (`addToFolder`); список с уникальными ключами (`distinctBy { packageName }`);
  - тап по значку запускает приложение (как раньше), долгое нажатие без движения — убрать из папки.
- **Док (VM + HomeGrid + AppActionsDialog):** дроп приложения на конкретный слот дока вставляет его в этот слот (`moveToDock(app, dockIndex)`), вытесненный из полного дока значок возвращается на главный экран; в меню приложения из дока появился пункт **«Убрать из дока»** (`removeFromDock`).
- **Строки RU/EN:** `dialog_remove_from_dock`, `folder_add_app`, `folder_picker_no_apps`, `folder_remove_zone`.

Проверено на Realme RMX3474 (Android 14, 120 Гц): перетаскивание Заметок на Камеру с удержанием → папка «Папка» из 2 приложений (рамка-подсветка цели видна); перетаскивание Компаса на папку → подсветка папки и добавление (3 приложения); в папке: перестановка Заметки↔Камера, «+» → выбор Компаса → 3 приложения, перетаскивание Компаса на «Убрать из папки» → 2 приложения, Компас вернулся на главный; дроп Компаса в слот 1 дока → [Телефон, Компас, Сообщения], из сетки удалён; долгое нажатие на иконку дока → «Убрать из дока» → док [Телефон, Сообщения]; после перезапуска порядок и содержимое папок сохраняются. Исправлен краш пикера `Key "com.android.contacts" was already used` (дубликаты пакетов в allApps). `gfxinfo` на drag: 72 кадра, 50th 15 мс, 90th 21 мс, GPU 50th 5 мс; логкат без FATAL. Сборки `assembleRelease`, `testDebugUnitTest` — BUILD SUCCESSFUL.

## Доработка 4 (23.12.2026) — живой drag&drop, режимы главного экрана, страницы, индикатор
- **HomeGrid.kt переписан на единый корневой жест** (`pointerInput` на контейнере, `PointerEventPass.Initial`; плитки без собственных gesture-нод):
  - long-press → drag; при наведении на другую плитку — мгновенный обмен местами (live swap, `animateItem`), при перетаскивании иконка «подталкивает» встреченные иконки; дроп в пустой слот переносит туда и оставляет «дырку» (gap-токены, «Убрать пустые ячейки» по-прежнему чистит); drag на папку — подсветка + добавление; drag в док — вставка в конкретный слот; корзина (кроме all-apps режима); свайп влево/вправо по сетке и удержание у края (0.5 с) — переключение/создание страницы;
  - `addToFolder` больше не переписывает порядок (порядок пишет HomeGrid), убран hover-combine (заменён live push), `createFolderFromApps` удалён.
- **Два режима (`HomeMode` DRAWER/ALL_APPS):** модель, DataStore (`home_mode`, `home_pages`, `screen_order`), бэкап (`SettingsBackup` + тест), `LauncherViewModel` (`homeItems` для all-apps: все видимые приложения + папки + порядок `screenOrder`, дедупликация; `reorderHome`, `setHomeMode`, `setHomePages`, mode-aware папки/док/compact), `LauncherRoot` (drawer и свайп-вверх отключены в all-apps, меню приложения без favorite-пунктов), настройки — секция «ГЛАВНЫЙ ЭКРАН» (выбор режима, «Рабочих столов: N» с −/+).
- **Страницы:** `page/pageCount = max(необходимые, homePages)` (1..6), свайп по сетке, «Экран +» в edit-режиме, `PageIndicator` между сеткой и доком (точки 4/6 dp, alpha 0.26/0.72, анимация, TalkBack-описание).
- Проверено на Realme RMX3474 (Android 14, 120 Гц): live-swap (`x1/x2`), дроп в пустой слот (`x3`), создание 2-й страницы у края и перенос туда иконки (`x4/x5`), свайп назад (`x6`), drawer в DRAWER-режиме (`x7`), `renderFrameRate 120.00001`.

## Доработка 5 (23.12.2026) — экран виджетов слева, обои из нескольких источников, авто-затемнение
- **DashboardScreen** (`ui/dashboard/`): открывается свайпом вправо с первого экрана (закрытие — свайп влево/Back):
  - календарь месяца (навигация ‹ ›, Пн–Вс, сегодня в акцентном круге);
  - погода на неделю: `WeatherData.forecast` (Open-Meteo `daily=weather_code,temperature_2m_max,temperature_2m_min`, 7 дней), `weatherCondition(code)`/`weatherIconRes(code, day)`, градиент по погоде/дню, иконки, min/max;
  - калькулятор: `CalculatorEngine` (парсер `+ − × ÷`, скобки, унарный минус, проценты, BigDecimal-формат), живой предпросмотр, тесты `CalculatorEngineTest` (4);
  - виджеты приложений: `AppWidgetHost` (hostId/ids в SharedPreferences), выбор из `installedProviders`, `bindAppWidgetIdIfAllowed` + системный `ACTION_APPWIDGET_BIND`, рендер `AndroidView`, удаление, сохранение после перезапуска.
- **Обои:** `WallpaperSource` (Wallhaven/Unsplash/Reddit), чипы источника в `WallpaperScreen`; `WallpaperApi.search(source, category, page, seed)`: Wallhaven (как было), Unsplash (`napi/search/photos`, orientation=portrait, total_pages), Reddit (`r/{sub}/top.json` + fallback-прокси, проверка JSON; при недоступности — локализованное сообщение «Reddit недоступен из этой сети»). Сброс списка при смене источника/категории.
- **Авто-затемнение:** `WallpaperStore.luminance()` (32×32), `wallpaperLuminance` в VM; scrim в `LauncherRoot` = `0.46+lum*0.42` (тёмная) / `0.62+lum*0.30` (светлая); тени у подписей плиток/папок для читаемости на ярких обоях.
- Проверено на устройстве: дашборд (`d1`), калькулятор (`d3`), диалог выбора виджета (`d5`), системное разрешение (`d6`), виджет «Часы» + сохранение после перезапуска (`d7/d8`), свайп назад (`d9`); Wallhaven/Unsplash грузятся (`w0/w1`), Reddit — 403 в этой сети с понятной ошибкой (`w4`), применение обоев и адаптивный scrim (`w7/w8/w9`), сборки `assembleDebug assembleRelease testDebugUnitTest` — BUILD SUCCESSFUL.

## Доработка 6 (23.12.2026) — аудит багов, полировка UI, эффекты и лёгкий режим
- **Баги:** ключи списка виджетов в диалоге выбора сделаны индексными (исключён потенциальный дубль ключа `provider+label` в `LazyColumn`); сброс `cellHeightPx` при смене `columns/rows/showLabels` (высота gap-слотов не устаревает); `PageIndicator` больше не озвучивает «Страница 1 из 1»; при сбросе/смене источника обоев список очищается (нет чужих миниатюр под ошибкой); для Reddit укорочены таймауты fallback-прокси; `addToFolder`/реордер согласованы по порядку.
- **Эффекты / лёгкий режим:** `LauncherSettings.effectsEnabled` (по умолчанию вкл.) и `lightMode` (по умолчанию выкл.), DataStore (`effects_enabled`, `light_mode`), бэкап (+тест), `LocalEffectsEnabled` в `MainActivity` (`effectsEnabled && !lightMode`). В выключенном состоянии: плоский glass (`Glass.kt` без бликов/градиентов), без `animateItem`, без радиального затемнения обоев, длительность анимации шторки 0, без размытия фона шторки (`loadBlurredBackground` пропускается), статичный индикатор страниц, без scale-эффектов. Свитчи в настройках: «Эффекты и анимации», «Лёгкий режим» (+подсказка).
- **Полировка:** улучшен `iosGlassSurface` (мягкий верхний блик + тонкий кант в режиме эффектов), press-scale у плиток лаунчера и кнопок калькулятора (`animateFloatAsState`), тени только при включённых эффектах у drag-overlay, тени у подписей плиток/папок.
- Проверено на Realme RMX3474: лёгкий режим (`e2–e5`: плоские карточки главного/дашборда, шторка без blur), возврат к дефолту после `pm clear` (`e6`), long-press/меню, свайп в дашборд и назад, `renderFrameRate 120.00001`, логкат без `FATAL`; `assembleDebug assembleRelease testDebugUnitTest` — BUILD SUCCESSFUL.

## Доработка 7 (25.12.2026) — поиск, док, виджеты iOS-стиля, папки 3×3, бейджи
- **Поиск в шторке:** запрос `READ_CONTACTS` при вводе ≥2 символов (строка «Искать в контактах — разрешить доступ» → системный запрос), результаты контактов с кнопкой «Позвонить» (`ACTION_DIAL`); поиск по настройкам: строки «Настройки лаунчера» и «Обои и фон» открывают соответствующие экраны (шторка закрывается).
- **Док 4/5:** настройка `dockSlots` («Док: 4 иконки» / «Док: 5 иконок»), учёт в `DockBar` (при неполном доке иконки равномерно центрируются `SpaceEvenly`, при полном — `weight`), в `moveToDock` (вытеснение при переполнении) и в расчёте слота при drag-дропе; редактор дока в настройках адаптируется под число слотов.
- **Встроенные виджеты на главном (настройка «ВИДЖЕТЫ НА ГЛАВНОМ»):** три опции, можно комбинировать:
  - «Часы и погода (карточка)» — прежняя общая карточка;
  - «Часы (плитка как в iOS)» — квадратная glass-плитка с аналоговым циферблатом (Canvas: 12 делений, часовая/минутная/секундная стрелки; в лёгком режиме/без эффектов секундная скрыта, обновление раз в минуту);
  - «Погода (плитка как в iOS)» — квадратная плитка с градиентом по погоде/дню, городом, температурой, условием и max/min.
  Плитки встают в ряд по две (`weight(1f)`, при одной — половина ширины со спейсером). Хранение `home_widgets` в DataStore, бэкап (+тест), `BuiltInWidgets.kt`.
- **Long-press по пустому месту сетки** открывает меню лаунчера (работает, даже если все встроенные виджеты отключены).
- **Папки:** превью 3×3 при 5+ приложениях (до 9 мини-иконок, иначе 2×2), бейдж «+N» при >9.
- **Бейджи уведомлений:** числовой бейдж (до 99, «99+») вместо точки для иконок, дока, папок (сумма по папке).
- Проверено на Realme RMX3474: `q3_home_ios_tiles.png`/`q5_home_final.png` — карточка + аналоговая плитка часов + плитка погоды, док из 5 слотов с 3 иконками по центру; `q4_drawer_search_settings.png` — поиск: запрос контактов, «Настройки лаунчера», «Обои и фон», web-поиск; `assembleDebug assembleRelease testDebugUnitTest` — BUILD SUCCESSFUL; 120 Гц; логкат без FATAL. Икон-паки не делаем по решению заказчика.

## Осталось / рекомендации (вне этого прохода)
- Проверить на устройстве: шторка уведомлений по версиям Android, RTL-раскладка, fontScale 1.3–2.0, поведение WhileSubscribed после выключения экрана.
- targetSdk/compileSdk 35+ (требование Play с 08.2025) — отдельным проходом с проверкой edge-to-edge.
- Продуктовые функции из аудита (страницы экрана, drag-в-папку, undo, бейджи, виджеты, SOS/PIN/несколько контактов, геолокация не требуется — город вручную).
- Deprecation-предупреждения (NestedScrollSource.Drag, Icons.Filled.Chat/VolumeUp → AutoMirrored) — косметика.
- condition() оставлен для тестов; в UI используется conditionRes().
