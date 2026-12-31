# GESTURES_ANDROID — жесты и drag-and-drop лаунчера

Источники: `gestures` (две фазы, direct manipulation, interruptibility), `apple-design` (пружины, momentum,
rubber-band), `impeccable/android.md` (predictive back, 48 dp). React-библиотеки из `gestures` (Base UI Drawer,
Vaul, Pointer Events) в Android-проекте **не применять** — только принципы.

## Две фазы (главное правило)
1. **Палец на экране** — UI = палец, 1:1, без инерции и «догоняющей» анимации.
2. **Палец отпущен** — физика: пружина/скорость, снап к слоту, либо возврат.

Смешивать фазы нельзя: объект не должен «доезжать» за пальцем через анимацию во время движения.

## Текущая реализация (канон чисел)
- Long-press: `minOf(viewConfiguration.longPressTimeoutMillis, 320L)` (`DockBar.kt`, `HomeGrid.kt`, `FolderPopup.kt`).
- Slop удержания: `maxOf(viewConfiguration.touchSlop, 18.dp.toPx())` — тремор пальца не срывает драг.
- Haptic: `HapticFeedbackType.LongPress` на захват (`DockBar.kt:161`, `HomeGrid.kt:308/319/599/798`), `TextHandleMove`
  для ручек.
- Перетаскивание в доке: `pressedDockKey` → `dragOrder`/`draggingKey`/`pointerRootX` → `graphicsLayer` (lift 1.14
  при `effects`, иначе 1.06); цель — ближайший слот по `slotBounds`; `pendingOrder` до подтверждения; коммит —
  `onReorder(app, finalIndex)`; отмена — возврат без коммита.
- Сетка: `HomeGrid.kt` — те же 320 мс/18 dp, multi-select в edit mode (`LocalEditSelection`), `LocalHomeQuickActions`
  как drop-target сверху (инфо/удалить).
- Папки: `FolderPopup.kt` — свайп вниз закрывает; long-press — перенос.
- Edit mode: `LocalHomePinchEdit` (pinch-in), `LocalLockedDesktopHint` при заблокированном столе.

## Чего требуем от нового жеста
- [ ] Две фазы разделены; отмена возвращает к исходному состоянию (или Undo).
- [ ] Захват: ≤ 320 мс удержания, slop ≥ 18 dp, haptic.
- [ ] Прерываемость: анимация открытия/закрытия может быть поймана пальцем (папка/меню).
- [ ] Rubber-band на границах (страницы, края списка), без «залипания».
- [ ] Цель ≥ 48 dp; на планшете/складном те же пороги, что на телефоне (без «мышиных» зазоров).
- [ ] TalkBack: у drag-действий есть альтернатива (меню «Действия», кнопка «Переместить»), а не только жест.
- [ ] Конфликты с системой: edge-swipe (назад/домой) не перехватывается жестами лаунчера; `BackHandler`
      (`LauncherRoot`, `SeniorHomeScreen`, `LauncherSettingsScreen`, `WallpaperScreen`) срабатывает по приоритету
      экрана; predictive back не ломается (не отключать system back gesture).
- [ ] Автоскролл у краёв при переносе между страницами/в шторке — скорость от скорости пальца, без рывков.
- [ ] После drop — тактильный отклик и (где уместно) Undo (`LocalUndoAction`).

## Smoke-сценарии (Realme `65b23150`, TECNO `192.168.1.241:5555`)
1. Перетащить иконку из сетки в док → слот вставлен, порядок сохранён после перезапуска.
2. Перестановка в доке → `pendingOrder` коммитится, отмена не меняет порядок.
3. Свайп вниз в папке → закрытие; повторный свайп во время анимации закрытия не ломает состояние.
4. Predictive back из настроек/обоев/папки → возврат на главный без `FATAL`.
