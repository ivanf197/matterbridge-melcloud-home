# Результаты G0 на физическом устройстве

**Общий статус: BLOCKED — нет результатов TV Box / Google Home.**

Заполняет владелец после выполнения G0-TERMUX.md. Все строки сейчас NOT RUN; подготовленный runbook не является аппаратным PASS.

| Параметр | Фактическое значение |
|---|---|
| Дата/время, длительность | UNKNOWN |
| TV Box, SoC, RAM, питание | UNKNOWN |
| Android release/API, ABI ОС, Node arch | UNKNOWN |
| Termux version/channel | UNKNOWN |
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
