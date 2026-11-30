# Результаты G0 на физическом устройстве

**Сейчас проверяется телефон. Приёмка G0 на целевой приставке отложена.**

## Телефон

30 ноября 2026, Samsung SM-S918B, Android 17 (API 37), Node v24.22.1 для android/arm64. Исключение энергосбережения включено. Источник — диагностика с телефона владельца.

| Проверка | Результат | Наблюдение |
|---|---|---|
| Node видит интерфейсы, IPv6 link-local, UDP4/UDP6 и multicast на Wi-Fi | PASS | В 18:31:51 UTC локальный preflight прошёл все 11 проверок (exit 0). На wlan0 видны IPv4 и IPv6 link-local, доступны bind UDP4/6 на 5353 и join mDNS по обоим протоколам. |
| Регистрация официального примера | PASS | Сервис перешёл к запуску после подтверждения регистрации upstream. |
| Локальный web UI | PASS | На SM-S918B владелец подтвердил работу интерфейса после обновления до v11. |
| Официальный пример и два устройства в UI | PASS | На v11 плагин Running, Dimmer и Thermostat (Auto) отмечены Online. |
| Matter server node | BLOCKED | На v14 в 19:05:57 UTC сервер создан, пример загружен, через 5 мс после запроса старта получено Cannot bind от UDP. В отчёте отсутствуют адрес, порт и errno. На v11 отдельно наблюдался цикл EPIPE при записи в лог. |
| Работа после сворачивания и блокировки экрана (15/60 минут) | NOT RUN | |
| Мост обнаружен другим устройством в той же сети | NOT RUN | |
| Google Home добавил мост и управляет виртуальными устройствами | NOT RUN | |

## Целевая приставка

Таблицы ниже относятся к приставке. Результаты телефона записываются выше.

| Параметр | Фактическое значение |
|---|---|
| Дата/время, длительность | UNKNOWN |
| TV Box, SoC, RAM, питание | UNKNOWN |
| Android release/API, ABI ОС, Node arch | UNKNOWN |
| APK / версия встроенного Node | UNKNOWN |
| Node/npm, Matterbridge/example | UNKNOWN |
| Ethernet/Wi-Fi, IPv6 link-local | UNKNOWN |
| Google Matter Hub, firmware | UNKNOWN |
| Google Home/Gemini версии, язык | UNKNOWN |
| Test integration VID/PID, доступ аккаунта | UNKNOWN; без email/секретов |

| ID | Проверка | Результат | Обезличенное доказательство |
|---|---|---|---|
| G0-01 | Node interfaces, UDP4/6, multicast preflight | NOT RUN | |
| G0-02 | Пакеты установлены, plugin зарегистрирован, UI/bridge online | NOT RUN | |
| G0-03 | mDNS с другого узла LAN | NOT RUN | |
| G0-04 | Google commissioning завершён | NOT RUN | |
| G0-05 | Dimmer On/Off/brightness | NOT RUN | |
| G0-06 | Thermostat Off/Heat/Cool/setpoints | NOT RUN | |
| G0-07 | Обратные attribute reports в Google Home | NOT RUN | |
| G0-08 | 5 process restarts, без re-pair/дубликатов | NOT RUN | |
| G0-09 | ТВ выключен: 15 мин / 60 мин / 4 часа | NOT RUN | |
| G0-10 | 24 часа, команда на 24-м часу | NOT RUN | |
| G0-11 | Перезагрузка приставки, ручной restart допустим | NOT RUN | |
| G0-12 | Голос на русском | NOT RUN | Отдельный результат |
| G0-13 | Второй член семьи | NOT RUN | Отдельный результат |

G0 PASS: критерии ТЗ §4.5 доказаны на целевом устройстве; исключения, голос и семейный доступ отражены отдельно. Только тогда можно перейти от исследования к реализации Mitsubishi. Если имеется только успешный независимый контроллер, статус Google G0 остаётся BLOCKED.

При ошибке: первый проблемный слой, timestamp, ошибка, действия, redacted excerpt. Не прикладывать raw storage, QR/setup codes, токены, account/device/fabric IDs.
