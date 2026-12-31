# SMOKE — протокол проверки UI-правок

Подтверждением считается только фактический скриншот/дамп/logcat; отчёт без вызовов инструментов — не выполнение.

## Устройства
- **Realme `65b23150`** (Android 14) — основной; экран 1080×2412 @ 480 dpi.
- **TECNO `192.168.1.241:5555`** (Android 16, SDK 36, 1080×2460 @ 440) — подключать `adb connect 192.168.1.241:5555`,
  проверять, когда доступен; на нём был баг светлых обоев (v2.1.1).
- ТВ-бокс `192.168.1.138:5555` и прочие — не трогать.

## Перед установкой
`adb -s <dev> shell input keyevent KEYCODE_WAKEUP; wm dismiss-keyguard; svc power stayon true`
(на TECNO: не нажимать POWER без нужды — уходит в secure-локскрин и screencap = чёрный кадр; `stayon true` не
гарантирован, `screen_off_timeout` может быть 30 с; скриншот делать сразу после wake).

## Сборка и тесты
1. `gradlew.bat -p <repo> assembleDebug --console=plain --no-daemon`
2. `gradlew.bat -p <repo> testDebugUnitTest lintDebug --console=plain --no-daemon`
   (ожидаем: 0 failures; lint 0 errors / 0 warnings; отчёт `app/build/reports/lint-results-debug.xml`)
3. `gradlew.bat -p <repo> assembleRelease --console=plain --no-daemon` (при OOM-падении демона — повторить)
   → `app/build/outputs/apk/release/app-release.apk`, зафиксировать размер и sha256.
4. `python tools/check_strings.py`.
5. `connectedDebugAndroidTest` на Realme: `uninstall com.gathin.phonehome` → прогон (`ANDROID_SERIAL=65b23150`) →
   ожидаем 26/26 → `install -r app-release.apk` → `cmd package set-home-activity com.gathin.phonehome/.MainActivity`.
   Fresh-установка даёт онбординг и «Что нового» (проверить, что пункты построчно).

## Смоук по сценарию правки
- Установить release (`adb install -r`), запустить `am start -W -n com.gathin.phonehome/.MainActivity`, пройти
  онбординг/«Что нового», HOME.
- `uiautomator dump` + `screencap` (кроп через `System.Drawing`), открыть скриншот и убедиться в правке.
- `adb logcat -d -t 600 | Select-String 'FATAL EXCEPTION'` — пусто.
- Для TECNO — отдельный скриншот главного (подписи белые на тёмном фоне).
- Проверить, что не сломаны соседние экраны: шторка (поиск/«Недавние»), настройки (поиск/rail на ≥ 600 dp).

## После смоука
`adb shell svc power stayon false`; если меняли `wm size`/`wm density` — `wm size reset` / `wm density reset`;
на TECNO вернуть `screen_off_timeout 30000`, `screen_brightness_mode 1`, `screen_brightness` к прежнему
значению. Временные файлы/скрипты/скриншоты удалить, токен — тоже.

## Фиксация
- `FIXES.md`: что/почему/как проверено/версия/APK+sha256; `HANDOFF.md`: bullet и «Последний релиз».
- Коммит → push `main` → тег `vX.Y.Z` → GitHub release с APK → docs-коммит с id релиза → `ls-remote`.
