# Продолжение проекта

Короткий промпт: **Продолжаем matterbridge-melcloud-home, этап G0. Прочитай AGENTS.md и NEXT_CHAT_HANDOFF.md.**

## Обязательно восстановить контекст

1. Полностью PROJECT_SPEC.md (исходное ТЗ владельца), затем AGENTS.md.
2. docs/G0-TERMUX.md, docs/upstream.md, docs/upstream-lock.json, docs/npm-metadata.json.
3. docs/android-validation.md — единственный журнал аппаратного G0; сейчас BLOCKED/NOT RUN.
4. docs/development-principles.md — адаптация принципов CI/кэша/диагностической пирамиды AndroXA; само AndroXA не менять.
5. docs/test-report.md и docs/api-observations.md.

## Текущее состояние

- Рабочая ветка проекта — `main` в [ivanf197/matterbridge-melcloud-home](https://github.com/ivanf197/matterbridge-melcloud-home). При продолжении сверить HEAD этой ветки.
- Подготовлены runbook, config официального примера, минимальный Node diagnostic probe и shell wrapper.
- Оригинальная пара npm: Matterbridge 3.11.5 + example 3.1.1; Node 24, Matter.js 0.18.1.
- Linux install/CLI/import API smoke прошли. Runtime заблокирован запретом networkInterfaces в удалённой среде; CLI ошибочно вернул 0. Не маскировать ошибку monkeypatch.
- По указанию владельца сейчас проверяется телефон. Начать с раздела [«Проверка на телефоне»](docs/G0-TERMUX.md#phone), получить сетевой отчёт из Termux по Wi-Fi и затем проверить запуск оригинального моста и UI. Результаты заносить в раздел телефона в android-validation.md. Проверка приставки отложена; её модель, HDMI-CEC и суточный тест для этого шага не требуются.
- Mitsubishi implementation НЕ НАЧАТА; ни template scaffold, ни runtime кода, ни workflow нет. Actions не запускать без команды пользователя.
- MIT upstream клиента подтверждён, но defaults capabilities, topology semantics, atomic token storage, concurrent 401 и redaction требуют G1 review. Npm template latest устарел относительно GitHub.
- Прямая официальная MELCloud Home → Google для региона владельца не подтверждена; проверить текущий каталог в его Google Home до G2.

## Следующие gates — только после аппаратного G0 PASS

| Gate | Работы | Критерий выхода |
|---|---|---|
| G1 | Полный аудит разрешённых API-модулей/DTO/auth/topology и зависимостей; выбрать способ reuse | Зафиксированные источники/лицензии, конкретные контракты, план адаптации |
| G2 | Независимый MELCloud adapter, mock HTTP/WS, normalisation, recovery | Автотесты + отдельно разрешённая live read-only проверка; write только отдельно согласованный |
| G3 | Официальный template snapshot, Thermostat mapping/identity, queues, MXZ policy | Кумулятивная диагностическая пирамида; mock Matter E2E, затем разрешённый реальный блок |
| G4 | Несколько блоков, двустороннее управление, Google/Gemini/семья, offline/restart | Матрица ТЗ §11, фактические результаты без неподтверждённых PASS |
| G5 | Termux:Boot/supervisor, backup, update/rollback, 48–72 h soak | Восстановление после питания с сохранением identity |

Ни отсутствие конкретного Google hub, ни ошибка Android не разрешают автоматически перейти к собственному APK/HA/PRoot/root. Сначала локализация и согласованное решение по среде.
