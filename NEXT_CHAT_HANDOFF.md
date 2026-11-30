# Продолжение проекта

Короткий промпт: **Продолжаем matterbridge-melcloud-home, этап G0. Прочитай AGENTS.md и NEXT_CHAT_HANDOFF.md.**

## Обязательно восстановить контекст

1. Полностью PROJECT_SPEC.md (исходное ТЗ владельца), затем AGENTS.md.
2. docs/G0-ANDROID.md, docs/upstream.md, docs/upstream-lock.json, docs/npm-metadata.json.
3. docs/android-validation.md — единственный журнал аппаратного G0; сейчас BLOCKED/NOT RUN.
4. docs/development-principles.md — адаптация принципов CI/кэша/диагностической пирамиды AndroXA; само AndroXA не менять.
5. docs/test-report.md и docs/api-observations.md.

## Текущее состояние

- Рабочая ветка проекта — `main` в [ivanf197/matterbridge-melcloud-home](https://github.com/ivanf197/matterbridge-melcloud-home). При продолжении сверить HEAD этой ветки.
- Самостоятельный ARM64 APK содержит сервис connectedDevice, встроенный Node и официальный пример. Инструкция и локальная команда сборки в docs/G0-ANDROID.md.
- Оригинальная пара npm: Matterbridge 3.11.5 + example 3.1.1; Node 24, Matter.js 0.18.1.
- Linux install/CLI/import API smoke прошли. Runtime заблокирован запретом networkInterfaces в удалённой среде; CLI ошибочно вернул 0. Не маскировать ошибку monkeypatch.
- Текущий стенд — телефон. Владелец устанавливает APK, даёт доступ к LAN и проверяет виртуальный термостат. При проблеме нужна встроенная диагностика. Приставку проверим отдельно.
- Проверенный артефакт телефона: ARM64, versionCode 6, commit 8aca71a4. Все четыре группы восстановлены из кэша, подпись и загрузка прошли. Первый результат с телефона приведён в docs/android-validation.md. Подробности в docs/test-report.md.
- Реализация Mitsubishi отложена до аппаратного G0. Сборки перенесены в GitHub Actions. Запуск по запросу; main не запускает автоматическую сборку. ANDROID_SIGNING_IDENTITY проверен в GitHub Actions; публичный отпечаток закреплён в android/signing/certificate.sha256.
- MIT upstream клиента подтверждён, но defaults capabilities, topology semantics, atomic token storage, concurrent 401 и redaction требуют G1 review. Npm template latest устарел относительно GitHub.
- Прямая официальная MELCloud Home → Google для региона владельца не подтверждена; проверить текущий каталог в его Google Home до G2.

## Следующие gates — только после аппаратного G0 PASS

| Gate | Работы | Критерий выхода |
|---|---|---|
| G1 | Полный аудит разрешённых API-модулей/DTO/auth/topology и зависимостей; выбрать способ reuse | Зафиксированные источники/лицензии, конкретные контракты, план адаптации |
| G2 | Независимый MELCloud adapter, mock HTTP/WS, normalisation, recovery | Автотесты + отдельно разрешённая live read-only проверка; write только отдельно согласованный |
| G3 | Официальный template snapshot, Thermostat mapping/identity, queues, MXZ policy | Кумулятивная диагностическая пирамида; mock Matter E2E, затем разрешённый реальный блок |
| G4 | Несколько блоков, двустороннее управление, Google/Gemini/семья, offline/restart | Матрица ТЗ §11, фактические результаты без неподтверждённых PASS |
| G5 | Восстановление Android-сервиса, backup, update/rollback, 48–72 h soak | Сохранение identity после питания |

При проблемах с телефоном сначала локализовать сбой по встроенному отчёту. Результат телефона и приёмку приставки вести отдельно.

Актуальный подписанный APK — versionCode 8, commit 3be159b4, [прогон GitHub](https://github.com/ivanf197/matterbridge-melcloud-home/actions/runs/46482562702). Версия 8 содержит удержание CPU, настройку исключения Doze, восстановление Node и переподключение к LAN. На телефоне проверить обновление поверх v6 с той же подписью, команды после 15/60 минут без зарядки и возврат Wi-Fi.

На SM-S918B уже подтверждены запуск Node, локальные UDP/multicast и регистрация примера. Ближайшая проверка — статус моста и два устройства в локальном UI, далее обнаружение в LAN.

Телефонный web UI v8 оставался пустым. В мобильном Chromium воспроизведено падение штатного интерфейса на пустой статистике CPU. Обновление меняет только web UI при упаковке. Следующий шаг на SM-S918B — проверить первое открытие и обновление главной страницы и присутствие устройств. Сетевой preflight повторно не запрашивать.

Владелец подтвердил работу web UI v11 на SM-S918B. Dimmer и Thermostat (Auto) видны Online, но Matter server node показывает offline. В Logs v11 зафиксирован повторяющийся write EPIPE из console.log. Android-обвязка теперь запрашивает штатную остановку по watchdog и обрабатывает ошибку канала вывода вне логгера. Следующий аппаратный шаг — обновить приложение, нажать «Проверить мост и скопировать отчёт» и вставить текст в чат. Отчёт сохраняет этапы Matter, сведения об ошибке и порядке остановки даже после повторного запуска. Причина offline пока не установлена.

На v14 SM-S918B сообщил Cannot bind при запуске Matter. Обновление уточняет код отказа и порт, при подтверждённом конфликте UDP-порта моста повторяет запуск и запоминает рабочий порт. Проверка на телефоне — прежняя кнопка.
