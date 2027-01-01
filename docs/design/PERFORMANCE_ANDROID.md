# PERFORMANCE_ANDROID — бюджеты памяти, холодного старта и кадров

Источники: `improve-animations/PERFORMANCE.md` (frame budget, transform/opacity, «where it runs»), `impeccable/optimize.md`
(общие принципы), практика проекта. Для Android 120 Гц: кадр = 8.3 мс.

## Память
- `AppIconCache` (`AppIcon.kt`): `MAX_BYTES = 8 МБ` (лёгкий режим и режим пожилых — 4 МБ), `LruCache<String, ImageBitmap>` (размер = w*h*4),
  битмап 128×128 ARGB_8888; ключ — `packageName/activityName` (+ `#themed-<tint>` для тематических).
- `trimTo(3 МБ)` при `onTrimMemory` в фоне, `trimTo(1.5 МБ)` при критическом (в лёгком/пожилом режиме 2 МБ и 1 МБ); `evictPackage` при обновлении пакета;
  `clear()` при смене набора приложений.
- `GlassBackdropState.image` — один предразмытый фон; `drawerBackground` строится лениво (только при открытии шторки
  в режиме «все приложения на экранах»); при `lightMode` — `null`.
- Виджеты: не держать битмапы виджетов в наших кэшах; `AppWidgetHost` владеет ими.
- Не грузить иконки/обои в главном потоке: `Dispatchers.IO` + `withContext` (см. `AppIcon`, VM).

## Холодный старт
- Замер: `adb shell am start -W -n com.gathin.phonehome/.MainActivity` (TotalTime), фиксировать до/после в `HANDOFF.md`.
- Тяжёлое — вне `onCreate`: настройки/погода/обои/обновления — в `viewModelScope`; `PackageManager`-запросы — в IO;
  Baseline Profiles (`baselineprofile/src/.../BaselineProfileGenerator.kt`, `MacrobenchmarkTest.kt`) — при изменении
  критичных путей прогонять генератор.
- `settingsMutex` — не блокировать главный поток; предзагрузка только нужного (см. комментарии в VM про
  `drawerBackground`).
- Первый кадр: без ожидания погоды/обновлений; плейсхолдеры вместо пустоты (см. `EDGE_CASES.md`).

## Кадры и 120 Гц
- `applyHighRefreshRate()` вызывается в `onCreate`; в анимациях — только transform/alpha (`graphicsLayer`-лямбды),
  см. `MOTION_ANDROID.md §5`.
- `drawWithCache` для градиентов/кропов; AGSL-шейдер создаётся один раз на размер (линза — `Glass.kt`),
  при `effects==false` не создаётся.
- Не читать `State` в композиции там, где достаточно лямбды слоя (`HomePageParallax`, `LaunchRevealState`).
- Тяжёлые размытия — только предразмытый кроп (S-вариант), без per-frame blur.
- Авто-лёгкий режим (`DeviceTier`): при первом запуске на устройстве (или после смены устройства) low-RAM, ≤ 2 ГБ ОЗУ
  или Android 8–9 включают `lightMode = true` (эффекты/анимации/AGSL выключены, кэш иконок 4 МБ); выбор запоминается
  по отпечатку устройства в `ui_hints`, пользователь может переопределить в настройках. Режим пожилых всегда без эффектов.
- HWUI-кэш `Scratch/RenderTarget` держит ~23–24 МБ промежуточных слоёв (18–40 записей) и помечен purgeable
  (Realme 22.8 МБ / 15.8 МБ purgeable, TECNO 24.3 МБ / 34.5 МБ purgeable) — это ограниченный кэш, а не утечка.

## Чек-лист перф-ревью (improve-animations/performance → отчёт)
- [ ] Есть замер `am start -W` до/после и хотя бы один проход по экрану (systrace/jank — по возможности).
- [ ] Новые анимации не трогают layout-свойства и не рекомпозируют на кадр.
- [ ] Новые кэши — с байтовым лимитом и clear/evict.
- [ ] Шейдеры/градиенты — в `drawWithCache`, не в `onDraw`.
- [ ] `lightMode`/`effectsEnabled=false` реально убирают работу (не просто скрывают результат).
