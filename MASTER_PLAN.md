# GTD Task Planner — Master Plan

Android-приложение планировщика задач **GTD** (`com.example.taskplanner`, Kotlin + Jetpack Compose + Material 3).
Целевое устройство: **Samsung Galaxy S22** (`360 dp`, One UI, Android 12+).
Репозиторий: `dzenjoga/Task-planner` (`main`).
Постоянный ключ подписи (CI Secret `ANDROID_DEBUG_KEYSTORE_B64`): SHA-256 `a5e4c3089c62803307432e3d10a0c03a17f830598220b1b8ac61c205c6b44043`.

## Статус релизов

- [x] **v1.0.0** — базовые задачи, подзадачи, `AlarmManager`-напоминания, Pomodoro, фильтры, поиск, `SharedPreferences` JSON.
- [x] **v1.1.0** (`versionCode=2`) — переименование в `GTD`, экран настроек (`RU`/`EN`/`ES`, темы, Pomodoro, уведомления), пользовательские категории, адаптация под S22 (`FlowRow`, широкие диалоги), unit-тесты.
- [x] **v1.2.0** (`versionCode=3`) — иконка спящего фокстерьера, автокапитализация полей, ручная сортировка (`↑`/`↓`), кнопка `-5 мин` в Pomodoro, выбор звука уведомлений (отдельные каналы Android 8+).
- [x] **v1.3.0** (`versionCode=4`) — исправлена постоянная подпись (`signingConfigs.debug` + жёсткая проверка SHA-256 в CI), мультивыбор фильтров + `High priority`, голосовой ввод задач.
- [x] **v1.4.0** (`versionCode=5`) — короткий ярлык фильтра (`Высокий` / `High` / `Alta`), сброс бейджа уведомлений при `onResume()`.
- [x] **v1.5.0** (`versionCode=6`) — автоостановка/запрет Pomodoro для выполненных задач.
- [/] **v1.6.0** (`versionCode=7`, локально готово, ждёт команды на сборку/релиз):
  - [x] Интеграция **Gemini AI (`v1/interactions`, `gemini-helium` / `gemini-3.5-flash-lite` / `gemini-4-neon`)** с `response_format` JSON schema.
  - [x] Чат-бот `GTD AI` (`AiAssistantDialog.kt`): создание/изменение/выполнение/удаление задач, создание категорий, голосовой ввод, быстрые промпты, кнопка отмены (Undo).
  - [x] Раздел настроек **ИИ-бот (Gemini)** с локальным хранением API-ключа (никогда не коммитится в репозиторий), выбором модели и тестом подключения.
  - [x] Разрешение `INTERNET` в `AndroidManifest.xml`.
  - [x] Локализация `RU`/`EN`/`ES` и unit-тесты (`GeminiAssistantTest.kt`, `AppValidationTest.kt`).
  - [ ] Сборка, unit-тесты и проверка подписи в GitHub Actions + отправка `GTD-v1.6.0.apk` в Telegram (`AI_new_bot`) и `Downloads`.

## Бэклог (после подтверждения)

- [ ] Кастомный `DatePickerDialog` для выбора произвольной даты срока.
- [ ] Экспорт/импорт резервной копии задач и категорий в JSON.
- [ ] Обновление устаревших GitHub Actions (`Node.js 20` / `setup-java@v4` → `v5`).

## Следующий шаг

Подтвердить сборку `GTD-v1.6.0.apk` в GitHub Actions (с прогоном `testDebugUnitTest` и `apksigner`) и доставку в Telegram-бот.
