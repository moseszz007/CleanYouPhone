---
name: CleanYouPhone
description: Material 3 launcher for phones, tablets and foldables — quiet, legible, fast on cold start.
colors:
  background-dark: "#0E0F12"
  surface-dark: "#1C1C1E"
  surface-high-dark: "#2C2C2E"
  background-light: "#F2F2F7"
  surface-light: "#FFFFFF"
  accent: "#0A84FF"
  accent-light: "#0060DF"
  label-on-light: "#15171C"
  on-dark: "#F5F5F7"
  on-dark-muted: "#A1A1A6"
  on-light: "#1C1C1E"
  on-light-muted: "#6C6C70"
  glass-tint-dark-top: "#8C363A48"
  glass-tint-dark-bottom: "#7C333540"
  glass-tint-light-top: "#B8FFFFFF"
  glass-tint-light-bottom: "#B0FFFFFF"
  folder-glass-scrim-top: "#5910141C"
  folder-glass-scrim-bottom: "#8010141C"
  matte-glass-dark-top: "#E6262626"
  matte-glass-dark-bottom: "#D91A1A1A"
  matte-glass-light-top: "#EBFFFFFF"
  matte-glass-light-bottom: "#DCFAFAFA"
  label-on-dark: "#FFFFFF"
  label-on-light: "#15171C"
  outline-dark: "#4DFFFFFF"
  outline-light: "#4D000000"
  error-dark: "#FF8A80"
  error-light: "#B3261E"
  launcher-background: "#101722"
typography:
  display-time:
    fontFamily: "system (Roboto)"
    fontSize: "56sp"
    fontWeight: 400
    lineHeight: "58sp"
    letterSpacing: "-0.5sp"
    notes: "compact 40sp/42sp; fontFeatureSettings tnum; ClockWidget.kt"
  headline-large:
    fontFamily: "Roboto"
    fontSize: "44sp"
    fontWeight: 400
    lineHeight: "52sp"
    letterSpacing: "-0.5sp"
  headline-small:
    fontSize: "24sp"
    lineHeight: "32sp"
  title-medium:
    fontSize: "16sp"
    fontWeight: 500
    lineHeight: "22sp"
  body-large:
    fontSize: "16sp"
    lineHeight: "24sp"
  body-medium:
    fontSize: "14sp"
    lineHeight: "20sp"
  label-large:
    fontSize: "14sp"
    fontWeight: 500
    lineHeight: "20sp"
  label-medium:
    fontSize: "12sp"
    fontWeight: 500
    lineHeight: "16sp"
  home-label:
    notes: "Material bodyMedium, LocalLabelScale 0.8..1.2; 1 строка ellipsis или 2 строки по настройке"
rounded:
  s: "16dp"
  m: "20dp"
  l: "24dp"
  xl: "28dp"
spacing:
  screen-padding: "20dp"
  card-padding-compact: "16dp"
  card-padding: "20dp"
  touch-target: "48dp"
  grid-gap-min: "8dp"
layout:
  compact-max: "599dp"
  medium-min: "600dp"
  expanded-min: "840dp"
  content-max-phone: "720dp"
  content-max-wide-settings: "960dp"
  dashboard-max-wide: "820dp"
  settings-rail: "216dp"
  side-panel-landscape-phone: "260dp"
  side-panel-landscape-tablet: "320dp"
  drawer-columns: "4..8"
  wallpaper-columns: "2..6"
motion:
  press-ms: 110
  fast-ms: 180
  base-ms: 200
  overlay-ms: 220
  press-in-ms: 90
  press-out-ms: 380
  jelly-max: 0.14
  press-scale: 0.94
  enter-scale: 0.96
  launch-reveal-ms: 360
  long-press-ms: 320
components:
  app-tile:
    source: "app/src/main/java/com/gathin/phonehome/ui/components/AppTile.kt"
    radius: "{rounded.m}"
    label: "home-label, ellipsis; однострочная по умолчанию"
    press: "{motion.press-scale} / {motion.press-ms}, graphicsLayer, без движения при effects=false"
  folder-tile:
    source: "app/src/main/java/com/gathin/phonehome/ui/components/FolderTile.kt"
    labelColor: "LocalLabelColor (эффективная яркость обоев + скрайма) или onBackground"
    large: "папка 2x2: квадратная плитка aspectRatio(1f) (radius {rounded.l}), подпись вынесена ПОД плитку тем же стилем labelMedium 12 sp + shadow, что у одиночных иконок и малых папок"
    small: "превью 2×2 (до 4 иконок, остальное «+N»), иконки 18 sp×iconScale"
  dock:
    source: "app/src/main/java/com/gathin/phonehome/ui/components/DockBar.kt"
    corner: "{rounded.xl}"
    slots: "DockRules.MAX_APPS = 5"
    glass: "iosGlassSurface(lens = true); при выключенном «Эффект стекла» (или effects=false) — нейтральное матовое стекло"
  clock-card:
    source: "app/src/main/java/com/gathin/phonehome/ui/components/ClockWidget.kt"
    corner: "{rounded.xl}"
    glass: "iosGlassSurface(lens = true) + widgetSheen (sheen только при включённом стекле и effects)"
  weather-tile:
    source: "app/src/main/java/com/gathin/phonehome/ui/components/BuiltInWidgets.kt (IosWeatherTile, IosWeatherForecastTile)"
    corner: "{rounded.xl}"
    single-day: "iOS-стиль: вертикальный градиент по коду погоды (темнее сверху), город 14 sp SemiBold, температура 46 sp Light, иконка 20 dp, условие 13 sp, строка мин/макс 11 sp"
    forecast: "iOS-стиль: город + иконка, температура 34 sp, день/ночь 12 sp справа, 4 дня (день 32 dp, иконка 15 dp, мин 12 sp 62%, макс 12 sp SemiBold)"
    labels: "под плитками обе подписаны «Погода» (weatherLabel); в настройках и «Порядке виджетов» — «Погода (сейчас)» и «Погода (прогноз на 4 дня)»"
  clock-digital-tile:
    source: "app/src/main/java/com/gathin/phonehome/ui/components/BuiltInWidgets.kt (ClockWidget)"
    corner: "18% стороны"
    face: "заливка #0F2033 alpha 0.9; 60 штрихов по периметру скруглённого прямоугольника (PathMeasure, inset 5%, длина 6%, толщина 1.2%, round) к центру; секунды по часовой стрелке от верха: прошедшие alpha 1.0, остальные 0.25, читается только в фазе рисования; время Barlow Condensed SemiBold (res/font/barlow_condensed_semi_bold.ttf, OFL) tnum 32% стороны; дата EEEE, d MMMM 7% стороны, 70% белого"
  glass-dialog:
    source: "app/src/main/java/com/gathin/phonehome/ui/components/GlassDialog.kt"
  switch-row:
    source: "app/src/main/java/com/gathin/phonehome/ui/settings/LauncherSettingsScreen.kt (SwitchRow)"
    control: "GlassSwitch; toggleable на всей строке (indication=null, роль Switch), pressed строки растягивает бегунок"
  wallpaper-crop-preview:
    source: "app/src/main/java/com/gathin/phonehome/ui/wallpapers/WallpaperScreen.kt"
    radius: "{rounded.l}"
    geometry: "WallpaperCrop (data/wallpaper/WallpaperCrop.kt): cover при zoom 1, zoom 1..4, pan с клампом; превью и итоговый файл считают один cropRect"
    actions: "«Применить» / «Отмена» / «Сброс»"
  settings-nav-rail:
    source: "app/src/main/java/com/gathin/phonehome/ui/settings/SettingsSectionSearch.kt (SettingsSectionNav)"
    width: "216dp при rememberWideWindow() (>= 600dp)"
  action-menu:
    source: "app/src/main/java/com/gathin/phonehome/ui/components/ActionMenu.kt (ActionMenuGrid, MenuAction)"
    layout: "поповеры HomeMenuPopup и AppActionsDialog — сетка 4 колонки: ячейка = иконка 20 dp в тонированном квадрате 42 dp ({rounded} 13 dp, white 12% / danger: DangerRed 24%), подпись labelSmall 11 sp до 2 строк; danger-текст ErrorSoft; ширина поповера 296–308 dp"
  page-indicator-liquid:
    source: "app/src/main/java/com/gathin/phonehome/ui/home/HomeScreen.kt (PageIndicator)"
    motion: "активная капсула 16×6 dp скользит между точками 6 dp через spring(damping 0.62, stiffness 420); во время движения растягивается до +12 dp (liquid rod); при effects=false — мгновенно"
  siri-glow:
    source: "app/src/main/java/com/gathin/phonehome/ui/components/Glow.kt (Modifier.siriGlow)"
    use: "вращающийся sweep-градиент SiriBlue/SiriViolet/SiriPink/SiriAmber вокруг поиска в шторке (Stroke 2 dp + мягкое кольцо 7 dp alpha 0.30), период 2800 ms, только в фазе рисования; выключен при effects=false или стекле off"
  glass-segmented:
    source: "app/src/main/java/com/gathin/phonehome/ui/components/GlassSegmented.kt"
    use: "жидкий стеклянный переключатель темы: дорожка iosGlassSurface(16 dp), линза-пилюля скользит spring(0.72/520) и читается в draw-фазе; подписи labelLarge, активная SemiBold; та же дорожка выбирает силу размытия шторки (Слабое/Среднее/Сильное); после переключения линза даёт «желейный» кивок: ширина ×(1 + 0.14·jelly), 0→1 за 70 мс → spring(0.26/420)"
  glass-switch:
    source: "app/src/main/java/com/gathin/phonehome/ui/components/GlassSwitch.kt"
    use: "жидкий стеклянный переключатель 52×32 dp: дорожка-пилюля (accent при вкл, нейтральная при выкл, верхний sheen при стекле), бегунок 20→24 dp скользит spring(0.62/560) и растягивается на +6 dp при нажатии (tween Motion.PressMs); при effects=false — без анимации; в строке настроек роль Switch у строки, в диалогах и senior — у самого переключателя; при переключении бегунок получает «желейный» кивок (ширина ×(1 + 0.14·jelly), 0→1 за 90 мс → spring(0.28/420)), нажатие подсвечивает дорожку белым градиентом 24→8 % с fade 90 мс внутрь / 380 мс наружу"
  snowfall:
    source: "app/src/main/java/com/gathin/phonehome/ui/components/Snowfall.kt (SnowfallLayer)"
    use: "зимний эффект главного: 44 снежинки (детерминированный Random(17)) над фоном под иконками; время читается в Canvas (withFrameNanos); только при seasonalBackdrop + winter/new year + effects"
  folder-popup:
    source: "app/src/main/java/com/gathin/phonehome/ui/components/FolderPopup.kt"
    layout: "стеклянная панель по центру (iosGlassSurface 28 dp; ширина min(ширина−24, 400) dp, на широком окне 460 dp и 4 колонки): шапка — название 22 sp с карандашом и счётчик «N приложений» (plural folder_apps_count), сетка иконок 3 колонки (ячейка 88/96 dp, неполные ряды по центру), разделитель white 10 % и нижняя панель действий (добавить / плитка / удалить); выбор приложений (поиск + сетка) в той же панели; при effects=false — фон SheetInk без анимации входа"
    backdrop: "размытые обои (GlassBackdropState.image, как в шторке) + вертикальный скрим FolderGlassScrimTop→Bottom (35→50 %) + верхний sheen (white 10 % → 0 на 28 % → 3 %); если размытые обои недоступны (Android не отдал обои) — на Android 12+ окно диалога размывает композитор (dialogBlur 38 dp), поверх тот же скрим; стекло/эффекты off, Android < 12 без обоев или система отключила cross-window blur (WindowManager.isCrossWindowBlurEnabled() == false, напр. TECNO) без обоев лаунчера — прежний SheetInk"
  dashboard-bento:
    source: "app/src/main/java/com/gathin/phonehome/ui/dashboard/DashboardScreen.kt"
    layout: "левая страница «Виджеты»: погода-hero (28 dp, 46 sp SemiBold, иконка 76 dp), ниже bento-ряд IntrinsicSize.Min из компактного календаря (ячейка 22 dp, 11 sp, сегодня 20 dp, месяц LLL yyyy) и заметок (поле weight 1f); карточки — iosGlassSurface с живым фоном, подсказка — стеклянная пилюля"
  settings-hub:
    source: "app/src/main/java/com/gathin/phonehome/ui/settings/SettingsCategories.kt (SettingsHub, SettingsCategoryCard)"
    layout: "хаб настроек вместо длинного списка: сетка карточек категорий 2 колонки (3 на широком окне), карточка surface {rounded.l} min 148 dp, иконка 44 dp в тонированном квадрате {rounded.m} (primary 16%), titleMedium + labelMedium до 2 строк; тап открывает экран категории с её разделами (sticky-заголовки), поиск ведёт в категорию и раздел"
  icon-shapes:
    source: "app/src/main/java/com/gathin/phonehome/ui/components/IconShape.kt"
    use: "формы иконок и папок: Скруглённые (32 %), Сквиркл (суперэллипс n=4.6), Круглые, Квадратные (7 %), Капля (острие сверху, тело — круг 40 % ширины)"
  settings-grid-rows:
    source: "app/src/main/java/com/gathin/phonehome/ui/home/HomeScreen.kt"
    use: "строк на странице: Авто / 4–7 (settings.gridRows, min с автоподбором GridPaging.fitRows); колонки 4/5 как раньше"
  settings-folder-columns:
    source: "app/src/main/java/com/gathin/phonehome/ui/components/FolderPopup.kt"
    use: "колонок в папке: Авто (3 на телефоне, 4 на широком окне) / 3 / 4 (settings.folderColumns)"
  settings-label-color:
    source: "app/src/main/java/com/gathin/phonehome/MainActivity.kt (labelOverride)"
    use: "цвет подписей: Авто (контраст по эффективной яркости обоев) / Белый #FFFFFF / Чёрный #15171C (LabelColorModes, settings.labelColorMode)"
  home-two-finger-gestures:
    source: "app/src/main/java/com/gathin/phonehome/ui/home/HomeScreen.kt (twoFingerModifier)"
    use: "при settings.twoFingerGestures: свайп двумя пальцами вниз — панель уведомлений, вверх — шторка; детектор в PointerEventPass.Initial, при втором пальце события потребляются (одиночные жесты отменяются), порог 40 dp"
  drawer-search-history:
    source: "app/src/main/java/com/gathin/phonehome/ui/components/AppDrawer.kt"
    use: "последние 5 поисковых запросов (SharedPreferences search_history) чипсами над «Недавние», кнопка «Очистить»; запись при запуске приложения или веб-поиске из результатов; тап чипа подставляет запрос"
  weather-aqi:
    source: "app/src/main/java/com/gathin/phonehome/data/weather/WeatherRepository.kt"
    use: "Open-Meteo air-quality current=european_aqi → WeatherData.aqi (кэш 30 мин, WeatherCache); чип «AQI N» в шапке плитки «Погода (сейчас)» и в подробностях; скрыт, если сервис недоступен"
  weather-tile-contrast:
    source: "app/src/main/java/com/gathin/phonehome/ui/theme/Palettes.kt (WeatherGradients.tile/sky)"
    use: "дневные градиенты плиток и неба затемнены: каждый стоп держит белый текст (и 86 % белый) на WCAG AA ≥ 4.5:1; проверяется юнит-тестом ContrastTokensTest (вместе с парами токенов света/тьмы и light-primary #0060DF)"
  page-effect:
    source: "app/src/main/java/com/gathin/phonehome/ui/home/HomeScreen.kt (pageFx + graphicsLayer)"
    use: "эффект перелистывания страниц: Стандарт (мгновенно) / Затухание (alpha 0.35→1) / Приближение (scale 0.94→1), 180 мс FastOutSlowIn, читается в draw-фазе graphicsLayer; при effects=false мгновенно"
  shape-picker:
    source: "app/src/main/java/com/gathin/phonehome/ui/settings/LauncherSettingsScreen.kt (ShapeSettingsRow)"
    use: "строка формы иконки с мини-превью 26 dp выбранной формы (Clip по iconShapeFor) перед галочкой"
  folder-sort:
    source: "app/src/main/java/com/gathin/phonehome/ui/components/FolderPopup.kt"
    use: "кнопка сортировки A–Я в нижней панели папки (Collator PRIMARY, обновляет порядок через onReorder); пустая папка показывает кнопку «Добавить приложение»; сетка берёт остаток высоты весом (weight 1f, fill=false) — футер виден и при 200 % шрифта"
  haptics:
    source: "GlassSwitch.kt, GlassSegmented.kt"
    use: "лёгкий отклик TextHandleMove при переключении (только при effects=true)"
  new-apps-home:
    source: "LauncherViewModel.kt (apps diff + recordUndoWithLabel)"
    use: "settings.addNewAppsToHome: установленные приложения добавляются в конец главного с отменой из снекбара (undo_new_app_added)"
  auto-compact:
    source: "LauncherViewModel.removeFromHome"
    use: "settings.autoCompactAfterRemoval: при удалении с главного убираются GAP-токены (как ручное «Выровнять»)"
  random-wallpaper:
    source: "LauncherViewModel.maybeRotateRandomWallpaper"
    use: "settings.randomWallpaper: на resume лаунчера, не чаще раза в 6 часов (prefs wallpaper_auto), берёт случайную обои из категории Random текущего источника, применяет и зеркалит в систему"
---

## Overview
CleanYouPhone — инструмент (режим Operate), не витрина. Три принципа: читаемость при любых обоях, предсказуемые
жесты, отсутствие прыжков вёрстки. Структура и навигация — Material 3; бренд выражается через токены темы
(цветовые роли, шкала типов, формы, motion). Эффекты — матовое стекло (вариант S) и AGSL-линза (вариант M) только
на доке и часах, при `effectsEnabled && !lightMode`, SDK ≥ 33, с откатом на `drawImage`.

## Colors
Роли Material 3 (`Theme.kt`): light/dark/AMOLED + динамический цвет (Android 12+, Material You) + сезонный акцент.
Палитра — `ui/theme/Color.kt`; сырые hex вне `theme/` — только в legacy-файлах из allowlist
`DesignRulesTest` (см. `DESIGN_RULES_LEGACY_HEX`), новые файлы — через токены.
Цвет подписей главного — по **эффективной** яркости фона: `effectiveHomeLuminance(обои, dark)` учитывает
тематическую шторку `homeWallpaperScrim` (в тёмной теме подписи всегда светлые, в светлой — тёмные).
Стекло: `Glass.kt` (тёмные/светлые тинты выше), ошибки — роли `error`/`onError`.

## Typography
Только роли Material (`Type.kt`, `CleanTypography`): `headlineLarge 44/52`, `headlineSmall 24/32`,
`titleMedium 16/22`, `bodyLarge 16/24`, `bodyMedium 14/20`, `labelLarge 14/20`, `labelMedium 12/16`.
Системный шрифт (Roboto), только `sp`; время — `headlineLarge` c `tnum` (56sp/40sp compact, `ClockWidget.kt`).
Подписи главного — `bodyMedium` с `LocalLabelScale` 0.8..1.2; одна строка с ellipsis, двухстрочный режим — по
настройке `twoLineLabels`.

## Layout
Порог классов окна — `WindowLayout` (M3 adaptive): compact < 600 dp, medium ≥ 600 dp, expanded ≥ 840 dp;
эффективный класс = минимум из класса устройства и класса окна (split-screen, складной).
Телефон портрет: 4–5 колонок (`gridColumns`), ландшафт: 7–11 + боковая панель 260 dp; планшет портрет: 5–8
(9 при 5 колонках), ландшафт: +панель 320 dp; док: `DockRules.MAX_APPS = 5`; шторка 4–8 колонок; галерея обоев 2–6.
Списки/настройки: `rememberContentPadding(max = 720..960 dp)`; настройки при ≥ 600 dp — rail 216 dp + список
(контент ≤ 960 dp). Тач-цель ≥ 48 dp, зазор ≥ 8 dp.

## Elevation & Depth
Стекло включается одним тумблером `glassEffect` («Эффект стекла», `LocalGlassEffect`) для всего лаунчера:
`iosGlassSurface` = тинт + размытый кроп обоев (`GlassBackdropState`), верхний sheen и «жидкий» rim (`drawLiquidRim`).
Живое стекло: кроп фона учитывает параллакс обоев главного экрана (`HomeParallax`: zoom 1.10 + сдвиг до 4.5 % ширины) —
у AGSL-линзы сдвиг передаётся uniform `parallaxX` перед отрисовкой, у растрового кропа пересчитывается в фазе рисования,
поэтому преломление и блик «плывут» вместе с обоями при листании (читается только в draw-фазе, без рекомпозиций).
Glass 2.0: фон под стеклом поднимается по насыщенности (ColorFilter ×1.32); у кромки — AGSL-преломление (bevel по SDF
скруглённого прямоугольника + слабая дисперсия R/B, внутри шейдера), поверх — AGSL-блик по SDF-градиенту (угол 45°,
falloff 3.2, только API 33+; иначе прежний градиентный rim) и плёночная зернистость 96×96 (alpha 2.5–3.5 %). Линза (AGSL) — только `iosGlassSurface(lens = true)` для `DockBar` и `ClockWeatherCard` при
`effects && glassEffect && SDK ≥ 33 && crop != null`, иначе прежний `drawImage`. Тумблер выключен или `effects = false`
(лёгкий/пожилой режим) → нейтральное матовое стекло: полупрозрачный тинт `MatteGlass*` (тёмный #262626/#1A1A1A,
светлый #FFFFFF/#FAFAFA) + тонкая рамка, без размытия, бликов, sheen, rim и линзы. Тени — только для
`strong`-поверхностей при включённом стекле (2 dp). Полный «лёгкий режим» = без эффектов и анимаций.

## Shapes
`AppShapes`: `S 16`, `M 20`, `L 24`, `Xl 28`; иконки — `IconShapeOption` (скруглённая/круглая/…), клип иконки —
`iconShapeFor`. Правило: не клипать кликабельный бокс с текстом меньшим радиусом, чем карточка (баг «Пенза»→«Пенз|»).
Внутренние клипы — только если элемент сам рисует фон.

## Components
Ссылки в YAML-компонентах выше. Изменение компонента = обновление его секции в этом файле и, если правило
проверяемо, тест в `DesignRulesTest.kt`. См. также `docs/design/MOTION_ANDROID.md` (движение),
`GESTURES_ANDROID.md` (жесты), `EDGE_CASES.md` (худшие данные), `COPY.md` (тексты).

## Do's and Don'ts
- Do: цвет подписей главного считать от `effectiveHomeLuminance` (обои + шторка), не от сырых обоев.
- Don't: не клипать кликабельный бокс с текстом меньшим радиусом, чем карточка/фон.
- Do: превью кропа обоев и итоговый файл считаются одной функцией `WallpaperCrop.cropRect` (WYSIWYG); кнопки —
  «Применить» / «Отмена» / «Сброс», подсказка — одной строкой.
- Don't: не добавлять сырые hex вне `ui/theme/Color.kt`; новые файлы с `Color(0x` валят `DesignRulesTest`.
- Do: анимации — только transform/alpha в `graphicsLayer`-лямбдах (без рекомпозиции на кадр); при
  `lightMode`/`effectsEnabled=false`/`!systemAnimationsOn` — мгновенно.
- Do: пресс-состояние — `Motion.PressScale` (0.94) / `Motion.PressMs` (110) через `graphicsLayer`, при `effects=false` — без масштаба; появление — не с `scale(0)` (`Motion.EnterScale`).
- Do: строки «Что нового» — с явными `\n` (обычные переносы aapt склеивает в пробелы); проверка —
  `tools/check_strings.py`.
- Do: 48 dp минимум для тач-целей и 8 dp зазора; `sp` для текста; контент не под системными панелями (insets).
- Don't: не менять `DESIGN.md` из `learn-taste` и `impeccable` в одном шаге; токены — только через секции
  DESIGN.md, правила — в `## Do's and Don'ts`.

## Motion
Токены — `ui/theme/Motion.kt` (`PressMs 110`, `FastMs 180`, `BaseMs 200`, `OverlayMs 220`, `PressScale 0.94`,
`EnterScale 0.96`). Только transform/alpha в `graphicsLayer`; при `effectsEnabled=false` / `lightMode` /
`!systemAnimationsOn` — мгновенно. Правила и ревью — `docs/design/MOTION_ANDROID.md`.

## Interaction
Жесты — две фазы (палец = UI, отпустил = физика); long-press 320 мс, slop 18 dp, haptic `LongPress`;
48 dp минимум; predictive back не перехватывается. Подробно — `docs/design/GESTURES_ANDROID.md`.

## Copy
RU/EN, глоссарий и тон — `docs/design/COPY.md`; кнопки 2–4 слова; «Что нового» — явные `\n`; проверка —
`python tools/check_strings.py`.

## Constraints
Android 26+ (M3, Kotlin, Compose), targetSdk 37; 120 Гц (кадр 8.3 мс); холодный старт — приоритет
(`docs/design/PERFORMANCE_ANDROID.md`); память: `AppIconCache` 8/3/1.5 МБ (лёгкий режим и режим пожилых 4/2 МБ); weak-устройства (low-RAM, ≤2 ГБ ОЗУ, Android 8–9) получают лёгкий режим автоматически один раз на устройство; без новых raw-hex вне `ui/theme`;
веб-хуки и taste-gate в репо отключены (`.impeccable/config.json`); `colors.xml` — зеркало палитры для проверок.
