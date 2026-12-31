# MOTION_ANDROID — перевод motion-правил emil на Jetpack Compose

Источники: `emil-design-eng` (гейт «надо ли анимировать», одна рекомендация без меню), `improve-animations/RULES.md`
(§1–8), `PERFORMANCE.md` (frame budget, transform/opacity), `apple-design` (пружины, interruptibility).
Канон решений — этот файл + `Motion.kt` + `DESIGN.md`.

## Гейт перед анимацией (emil-design-eng)
1. Действие частое (тап по иконке, открытие папки, свайп)? → без анимации или ≤ 120 мс на press.
2. Анимация — часть прямого манипулирования (палец ведёт объект)? → да, пружина/1:1.
3. Это декорация «чтобы было живо»? → нет (Operate-режим лаунчера).
4. Нет ответа хотя бы на один вопрос — не анимировать.

## Жёсткие правила (из RULES.md, адаптировано)
- **§1 Purpose & frequency.** Press-фидбек: `Motion.PressMs = 110`, scale `Motion.PressScale = 0.94` (в `DockBar`).
  При `effectsEnabled == false` или `lightMode == true` или `!systemAnimationsOn` → мгновенные состояния
  (`LocalEffectsEnabled` уже false — `animateFloatAsState` должен получать `targetValue = if (effects) ... else 1f`).
- **§2 Easing & duration.** `Motion.FastMs = 180` (смена состояния), `BaseMs = 200` (оверлей/папка),
  `OverlayMs = 220`; вход — `FastOutSlowInEasing`, не `ease-in`; выход короче входа.
- **§3 Physicality & origin.** Масштаб — от центра нажатой иконки; вход — `Motion.EnterScale = 0.96` (никогда `0`);
  `launchReveal.fraction(...)` в `Effects.kt` — стагger 30 мс, длительность 360 мс (DockBar: `0.34f + 0.03f * index`).
- **§4 Interruptibility.** Жест/драг прерывает анимацию в любой момент; состояние — в `graphicsLayer`-лямбдах
  (`scaleX/scaleY/alpha/translationX`), не в рекомпозиции на каждый кадр.
- **§5 Performance (PERFORMANCE.md).** Анимировать только `transform`/`alpha`/`clip`; никаких `padding`, `size`,
  `width`, `height` в анимации (layout на кадре). При 120 Гц бюджет — 8.3 мс на кадр; `Modifier.graphicsLayer`
  вместо `Modifier.scale/offset` в новых местах; `drawWithCache` для шейдеров/градиентов; шейдер (AGSL-линза)
  создаётся один раз в `drawWithCache`, не в `onDraw`.
- **§6 Accessibility.** `lightMode` / `effectsEnabled=false` = reduce motion (см. `MainActivity`: `effectsOn` и
  `LocalEffectsEnabled`); системные анимации выключены → `systemAnimationsOn = false`; TalkBack-действия не
  зависят от анимации.
- **§7 Cohesion & tokens.** Только `Motion.*` и `AppShapes.*`; не хардкодить `tween(250)` в новом коде.
- **§8 Missed opportunities.** Без анимации остаётся: мгновенная смена темы/размера иконок, появление клавиатуры,
  переключение страниц свайпом (следует за пальцем 1:1 — это `GESTURES_ANDROID.md`).

## Что не анимируем
- Открытие приложений (системный переход), смену обоев, список приложений при прокрутке, каждую иконку при скролле.
- Появление «Недавних» в шторке — список статичен после вставки; якорь LazyGrid исправлен `LaunchedEffect`
  (`AppDrawer.kt`), не анимацией.

## Известный дрейф (зафиксировать/исправить отдельной задачей)
- `AppTile.kt`: press `0.96 / tween(120)` и `Modifier.scale(...)` в композиции — расходится с `Motion.PressScale 0.94 /
  PressMs 110` и §5; при случае перевести на `graphicsLayer` + токены.
- `DockBar.kt`: press `0.94 / tween(110)` — совпадает с токенами.

## Чек-лист ревью диффа с движением (improve-animations/review → Block/Approve)
- [ ] Гейт пройден (п. «Гейт»), есть одна рекомендация, не меню.
- [ ] Только transform/alpha; нет анимации layout-параметров.
- [ ] `graphicsLayer`-лямбда/`animateFloatAsState` не на каждый кадр рекомпозируют UI.
- [ ] Длительности из `Motion.*`; easing не `ease-in`; вход не с `scale(0)`.
- [ ] `effectsEnabled`/`lightMode`/`systemAnimationsOn` отключают анимацию.
- [ ] Прерываемость: жест/тап во время анимации не «залипает» и не перезапускает её с нуля.
