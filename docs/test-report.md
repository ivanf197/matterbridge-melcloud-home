# Проверки подготовки G0 — 2026-11-29

Среда: удалённый Linux x64, Node v24.22.3. Это **не Android и не домашняя LAN**.

| Проверка | Результат | Практический предел |
|---|---|---|
| Исходное ТЗ прочитано полностью | VERIFIED | 670 строк; сохранено как PROJECT_SPEC.md |
| npm metadata: версии/engines/gitHead/integrity | VERIFIED | npm-metadata.json |
| npm install Matterbridge 3.11.5 + example 3.1.1 | PASS | 117 пакетов, 14 s; Linux, не Termux |
| matterbridge --help | PASS | Флаги runbook проверены по реальному CLI |
| Импорт Matterbridge и compiled example | PASS | ExampleMatterbridgeDynamicPlatform и default exports доступны |
| Публичные методы endpoint/platform | PASS: функции существуют | Проверены createDefaultThermostatClusterServer, subscribeAttribute, addCommandHandler, setAttribute, registerDevice, onConfigure, onShutdown, verifyMatterbridgeVersion; это не полный semantic API test |
| CLI --add с изолированным --homedir | BLOCKED | startup error на os.networkInterfaces до регистрации |
| g0-diagnostics.mjs синтаксис | PASS | node --check |
| g0-matterbridge.sh синтаксис | PASS | bash -n |
| Реальный запуск диагностического скрипта | PASS как диагностика отказа | Сохранил JSON, выполнил независимые socket checks, exit 1 при failure |
| UDP4/UDP6 bind, включая 5353 | PASS в Linux | Это не сетевой обмен и не mDNS reception |
| os.networkInterfaces | FAIL в Linux | ERR_SYSTEM_ERROR, uv_interface_addresses, errno 1 |
| Multicast per-interface | BLOCKED | Нет interface inventory |
| Matterbridge runtime / virtual thermostat online | BLOCKED | Не обходили ограничение и не патчили платформу |
| Termux / Google commissioning / CASE / 24h soak | NOT RUN | Требуется целевое устройство |

Существенная находка: оригинальный `--add` при startup error завершился exit 0. Нельзя строить установочный gate только на shell `set -e`/exit status. Нужны отсутствие startup error, успешная регистрация и видимое состояние bridge/devices. В runbook это выделено явно.

Redacted факты отказа:

```text
Matterbridge.loadInstance() failed
ERR_SYSTEM_ERROR
syscall: uv_interface_addresses
errno: 1
CLI exit: 0
```

Полный безопасный результат локального probe: local-preflight.json. Ни commissioning codes, ни fabric storage в комплект не включены. Ограничение удалённого Linux не экстраполируется на Android TV Box.

GitHub Actions: **0 запусков**. Компиляция плагина: NOT APPLICABLE — кода Mitsubishi нет. Upstream tests: NOT RUN. Полный vulnerability audit: NOT RUN. Никакие тесты на реальных кондиционерах не выполнялись.


## Обычное Android-приложение — 30 ноября 2026

[Прогон Android G0 APK](https://github.com/ivanf197/matterbridge-melcloud-home/actions/runs/46480604019) завершился успешно. Коммит `8aca71a41bfccee662923067050494bf37f77da6`, дерево `67e4f78bd004a8c22c8c0b7951ef1771c72576db`.

| Проверка | Результат |
|---|---|
| Инкрементальная сборка на GitHub | Четыре проверенных cache hit: npm-пакеты, Node/libc++, launcher, Java/D8. Упаковка, подпись и проверка выполнены. |
| Официальная подпись проекта | APK проверен apksigner. DER сертификата совпал с сертификатом из ANDROID_SIGNING_IDENTITY. |
| Повторная проверка скачанного APK | Верный хэш артефакта GitHub, подпись APK v3, package org.melcloudhome.bridge, versionCode 6, Android API 37, ABI arm64-v8a. |
| SHA-256 APK | `2716725bbf496ff7e7e6067d03579b382a2addd945785b747b3342e7587354d2` |
| SHA-256 сертификата | `7f4132565f4ed4b1f87f97ea4eb16a1804ca6b75f609f1f4e7fba0f0119424c6` |
| Работа моста, обновление поверх установленной версии и управление с выключенным экраном | NOT RUN на телефоне. |


## Удержание CPU и восстановление Node — ARM64, versionCode 8

[GitHub Actions](https://github.com/ivanf197/matterbridge-melcloud-home/actions/runs/46482562702) собрал DEX; npm, Node/libc++ и launcher восстановлены из точных кэшей. Ревизия `3be159b457cb9908913b741b922b7120cd826455`, дерево `ca6f8e0d6e493965a68ab72ccf60dd14639cc79d`. Проверены SHA-256 скачанного артефакта, подписи APK v6/v8, совпадение package ID и увеличение versionCode. JS-обвязка на тестовом CLI действительно выдала heartbeat через 30 секунд и штатно завершила дочерний процесс по команде stop.

Физическая установка обновления, Android Doze, восстановление после падения на устройстве, смена Wi-Fi и управление термостатом при погашенном экране ожидают проверки на телефоне.

## Пустая страница в Chrome на телефоне

На SM-S918B владелец наблюдал пустой экран при первом открытии и после обновления страницы. Стек исключения с телефона пока неизвестен. В Chromium на мобильном viewport штатный frontend Matterbridge 3.11.5 с тестовым WebSocket воспроизвёл пустой React root при получении system_update с processCpuUsage=null. В tracker.js пустой список CPU может дать нечисловую загрузку процесса, которая сериализуется как null. В SystemInfoTable оба показателя форматировались без проверки. В APK накладывается узкая поправка только на отображение этих значений в web UI. Исправление сохраняет код backend, Matter и зависимости npm; отсутствующие показания отображаются как «—». При другой ошибке браузера и пустом React root отображается локальный диагностический текст.

На v11 телефон показал повторяющийся write EPIPE из AnsiLogger при статусе Server offline. На Linux с Node 24.22.3 проверена Android JS-обвязка с настоящим AnsiLogger и тестовым CLI: открытый pipe и команда stop завершились с кодом 0. При закрытом читателе stdout и stderr завершились с кодом 74, обработчик SIGTERM вызван один раз, uncaughtException не вызван. Отдельно проверены обрыв до регистрации SIGTERM и зависание при остановке (ограничение 6 секунд). Этот тест проверяет обрыв вывода; причина offline на телефоне остаётся открытой.

При проверке Java ProcessBuilder + Node 24.22.3 на Linux использованы JS-обвязки v11 и исправленной версии, тестовый CLI, heartbeat и AnsiLogger. При вызове destroy() череда uncaughtException с кодом EPIPE воспроизведена трижды до остановки тестом. Передача stop при открытом читателе дала код 0. При намеренном закрытии читателя получена отдельная запись stdout EPIPE и код 74. Разбор событий проверен с вложенной ошибкой bind, стеком и 10 000 повторов. На SM-S918B порядок событий устанавливается отдельным отчётом.

Linux / Node 24.22.3, закреплённый NodeJsUdpSocket 0.18.1: отдельный UDP-сокет занял 5540, реальные попытки UDP6 и UDP4 вернули «because port is already in use», соседний 5541 успешно привязался в обоих случаях. Для отсутствующего локального IPv4 получен EADDRNOTAVAIL. Тест Java разобрал три настоящих сообщения, скрыл частный адрес и отличил ошибку на 5353 от конфликта порта моста. Полный CLI в этой Linux-среде остановился раньше на uv_interface_addresses. Проверка сосуществования на Android открыта.
