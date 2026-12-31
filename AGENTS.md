# CleanYouPhone — правила для агентов

## Что это
Android-лаунчер (Kotlin + Jetpack Compose, M3): сетка иконок, док, папки, поиск, виджеты, жесты, обои, темы,
складные экраны и планшеты, рабочие/приватные профили, лёгкий режим. minSdk 26, targetSdk 37.

## Протокол работы
- Русский язык; работать автоматически, без подтверждений.
- Windows 11, PowerShell 5.1. Запрещены `grep`, `sed`, `awk`, `cat`, `find`, `rm`, `chmod`, `export` — использовать
  `Get-ChildItem`, `Get-Content`, `Select-String`, `Remove-Item` и инструменты `read`/`grep`/`glob`.
- Секреты/токены не выводить; для push — временный `%TEMP%\cyp_tok.txt` + askpass, удалять после.
- Порция = код + `assembleDebug`/`assembleRelease`/`testDebugUnitTest`/`lintDebug` + `connectedDebugAndroidTest` +
  смоук на Realme (`65b23150`) и, когда доступен, TECNO (`192.168.1.241:5555`) + `FIXES.md`/`HANDOFF.md` +
  коммит → push `main` → тег → GitHub release с APK.
- Gradle: из-за «Gradle build daemon disappeared unexpectedly» (OOM) запускать с `--no-daemon` и раздельными задачами.
- Не утяжелять лаунчер; стекло матовое; лёгкий режим и отключаемые эффекты обязательны; 120 Гц; без `FATAL`.

## Дизайн-система агентов (эта система)
Порядок приоритетов при конфликте инструкций:
1. Безопасность и сохранность данных пользователя (настройки, PIN, бэкапы).
2. Правда проекта: `PRODUCT.md`, `FIXES.md`, `HANDOFF.md`, этот файл.
3. Платформа: `impeccable/reference/android.md`, `audit.native.md`, `adapt.native.md` (M3, 48 dp, predictive back, insets).
4. Motion: `docs/design/MOTION_ANDROID.md` (перевод `improve-animations/RULES.md` и `PERFORMANCE.md` на Compose).
5. Визуальный крафт: `impeccable/reference/craft-floor.md`, `DESIGN.md`.
6. Копирайт: `docs/design/COPY.md` (правила `taste-copywriting` для RU/EN).
7. Web-only скиллы (taste-skill gate/подскиллы, `fix-layout-shift`-видео, `mobile-native`, React-библиотеки из
   `gestures`, `animate-expo`, `ask-sonner`) — в этом проекте не запускать.

- Маршрутизатор задач: `docs/design/ROUTER.md` — читать перед любой UI-правкой.
- Токены и вкус: `DESIGN.md` в корне (формат Google design.md, YAML-токены нормативны). Менять токены — только
  через раздел «Do's and Don'ts»/секции DESIGN.md, не «на глаз».
- Веб-хуки в этом репо отключены: `.impeccable/config.json` (`hook.enabled=false`), `.taste-skill/build.json`
  не создавать; пост-проверка — gradle, тесты, `tools/check_strings.py`, смоук по `docs/design/SMOKE.md`.
- Правило, проверяемое кодом, фиксируется тестом (`app/src/test/java/com/gathin/phonehome/DesignRulesTest.kt`),
  а не только прозой.

## Документы
- `PRODUCT.md` — продуктовая правда (что за продукт, для кого, режим Operate).
- `DESIGN.md` — токены и компоненты.
- `docs/design/ROUTER.md` — маршрутизация «триггер → скилл → проверка».
- `docs/design/MOTION_ANDROID.md`, `GESTURES_ANDROID.md`, `EDGE_CASES.md`, `COPY.md`,
  `PERFORMANCE_ANDROID.md`, `SMOKE.md`.
- `FIXES.md`, `HANDOFF.md` — журнал доработок и состояние релиза.
