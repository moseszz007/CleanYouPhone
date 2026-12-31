# ROUTER — маршрутизация дизайн-задач (CleanYouPhone)

Один канон на тему. Если задача попадает под триггер — брать указанный источник и не смешивать с дублями.

| Триггер (что просят) | Канон | Что читать/делать | Проверка |
|---|---|---|---|
| Анимация/переход/press/появление одного элемента | `emil-design-eng` + `docs/design/MOTION_ANDROID.md` | сначала гейт «надо ли анимировать», потом `Motion.kt`, `graphicsLayer`-лямбды | скриншот/лог, `testDebugUnitTest`, `lintDebug` |
| Аудит/ревью существующего движения, «дёргается/прыгает», «слишком много анимаций» | `improve-animations` (`review`/`find`/`remove`/`interrupt`/`performance`) + `MOTION_ANDROID.md` | правила `RULES.md §1–8`, `PERFORMANCE.md` (кадр 8.3 мс при 120 Гц) | план в `FIXES.md`, замер до/после |
| Несколько элементов двигаются вместе (stagger, лист, морф) | `choreograph` | порядок/перекрытие/«что стоит на месте» | smoke-сценарий |
| Жест, drag, свайп, sheet, reorder, удержание | `gestures` + `docs/design/GESTURES_ANDROID.md` (+ `apple-design` для физики) | две фазы, long-press 320 мс, slop 18 dp, haptic, interruptibility | smoke на Realme/TECNO |
| Контент прыгает/меняется на месте, CLS, «кнопка уезжает» | `fix-layout-shift` (только принципы `CATALOG.md`) + `EDGE_CASES.md` | резерв места, стабильные числа (tnum), плейсхолдеры | EDGE_CASES-кейс |
| Критика/аудит/полировка экрана или компонента | `impeccable` (`critique`/`audit`/`polish`/`adapt`) | `craft-floor.md` перед правкой; `android.md`, `audit.native.md`, `adapt.native.md` | отчёт в `FIXES.md`, смоук |
| Новый экран/флоу (обои, настройки, онбординг) | `impeccable` (`shape` → работа по `DESIGN.md`) | без decision page и serve-question (fallback: читать `PRODUCT.md`/`DESIGN.md` напрямую) | сборка + смоук |
| Копирайт: строки, кнопки, ошибки, «Что нового» | `taste-copywriting` + `docs/design/COPY.md` | RU/EN, кнопки 2–4 слова, явные `\n` | `tools/check_strings.py` |
| Худшие данные, длинные имена, пустые списки, 100+ приложений | `break-ui` + `docs/design/EDGE_CASES.md` | чек-лист кейсов лаунчера | ручной прогон/тест |
| Память, холодный старт, 120 Гц, Baseline Profiles | `docs/design/PERFORMANCE_ANDROID.md` + `improve-animations/PERFORMANCE.md` | бюджеты и замеры `am start -W` | замер в `HANDOFF.md` |
| «Как называется эффект» | `animation-vocabulary` | только термин | — |
| Новый визуальный мир/редизайн | `impeccable` (`init`/`new-work`) — только по явному запросу | обновить `DESIGN.md` | решение пользователя |

## Порядок приоритетов
1. Безопасность/данные → 2. `PRODUCT.md`/`FIXES.md`/`HANDOFF.md`/`AGENTS.md` → 3. платформа (`android.md`,
`audit.native.md`, `adapt.native.md`) → 4. motion (`MOTION_ANDROID.md` + `RULES.md`/`PERFORMANCE.md`) →
5. визуальный крафт (`craft-floor.md`, `DESIGN.md`) → 6. копирайт (`taste-copywriting`, `COPY.md`) →
7. web-only скиллы — не применять.

## Режим поверхности
Лаунчер = **Operate** (impeccable Modes): амбиция = точность и сдержанность; M3 управляет структурой и навигацией.
`bolder`/`overdrive`/`delight`/`expressive`/подскиллы taste — только по прямому запросу пользователя.

## Чёрный список в этом репозитории
- `design-taste-frontend/scripts/gate.mjs`, `look.mjs`, `*.mjs` (нужен node + Chrome, проверяет 1440/390/320 px).
- `.taste-skill/build.json` не создавать.
- `.impeccable/config.json`: `hook.enabled = false` (детектор смотрит `.tsx/.css/.html…`, OpenCode в `hooks.md`
  как harness не перечислен).
- `mobile-native`, `fix-layout-shift` (видео/CLS), `gestures` (Base UI/Vaul/Pointer Events), `animate-expo`,
  `ask-sonner` — только принципы, инструменты не запускать.
- `plans/` из `improve-animations/audit` не создавать: результат аудита — в `FIXES.md` («Осталось»).

## Пост-проверка (вместо веб-хуков)
`assembleDebug`, `assembleRelease`, `testDebugUnitTest`, `lintDebug`, `connectedDebugAndroidTest`,
`python tools/check_strings.py`, смоук по `docs/design/SMOKE.md` на Realme (и TECNO, когда доступен).

## Синхронизация вкуса
- `DESIGN.md` — один писатель: токены/секции через `impeccable` (`extract`/`document`); правила «так не делаем» —
  через `learn-taste` (propose-then-stop) только в `## Do's and Don'ts`; выразимое проверкой → тест
  (`DesignRulesTest.kt`), не проза.
- Память (MCP memory graph) — факты среды и решения, не вкус.
- `FIXES.md`/`HANDOFF.md` — журнал изменений и релизов; не переписывать DESIGN.md.
