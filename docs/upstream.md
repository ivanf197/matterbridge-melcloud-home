# Upstream audit — 2026-11-29

Статусы: VERIFIED = непосредственно прочитаны метаданные/код или выполнена указанная проверка; PROPOSED = план; UNKNOWN = нет доказательства; BLOCKED = отсутствует необходимая предпосылка. Статическая совместимость не означает успешный Android runtime.

## Проверенные снимки исходников

| Репозиторий | Версия в source package.json | LICENSE | Commit SHA |
|---|---|---|---|
| [Luligu/matterbridge](https://github.com/Luligu/matterbridge/tree/501eedbab4f1495776aed3b91567bc786174e949) | 3.11.5 | Apache-2.0 | `501eedbab4f1495776aed3b91567bc786174e949` |
| [Luligu/matterbridge-plugin-template](https://github.com/Luligu/matterbridge-plugin-template/tree/0df695e91da2c141ea57d268245d104598eac36e) | 2.2.2 | Apache-2.0 | `0df695e91da2c141ea57d268245d104598eac36e` |
| [Luligu/matterbridge-example-dynamic-platform](https://github.com/Luligu/matterbridge-example-dynamic-platform/tree/639238e0229893c99e849945d8bd9006e71509aa) | 3.1.2 | Apache-2.0 | `639238e0229893c99e849945d8bd9006e71509aa` |
| [matter-js/matter.js](https://github.com/matter-js/matter.js/tree/e78121e245d8909e1e1d68931cf68dcf7e164154) | см. ниже | Apache-2.0 | `e78121e245d8909e1e1d68931cf68dcf7e164154` |
| [mgcrea/homebridge-melcloud-home](https://github.com/mgcrea/homebridge-melcloud-home/tree/b59c937b658700215685b832effdece99baa3fa5) | 0.2.5 | MIT | `b59c937b658700215685b832effdece99baa3fa5` |
| [mehmetc/matterbridge-daikin-onecta](https://github.com/mehmetc/matterbridge-daikin-onecta/tree/0d98fe8c46e3a59a6e0d0907a13322d103cf7ed4) | 0.1.1 | Apache-2.0 | `0d98fe8c46e3a59a6e0d0907a13322d103cf7ed4` |
| [andrew-blake/melcloudhome](https://github.com/andrew-blake/melcloudhome/tree/ef79062a1dadffb3c44ea70db7015395b7935aac) | см. ниже | MIT | `ef79062a1dadffb3c44ea70db7015395b7935aac` |
| [homebridge/homebridge](https://github.com/homebridge/homebridge/tree/bd22b19a0c7f42827758d7420e839f682ffd7dd6) | 2.5.0 | Apache-2.0 | `bd22b19a0c7f42827758d7420e839f682ffd7dd6` |
| [GELBAS/homebridge-to-matter](https://github.com/GELBAS/homebridge-to-matter/tree/28cfcab8c4956070d7ad51e461fcad335c7433e8) | 0.1.0 | UNKNOWN | `28cfcab8c4956070d7ad51e461fcad335c7433e8` |
| [tountoun66/Bridge-melhome-cloudflare](https://github.com/tountoun66/Bridge-melhome-cloudflare/tree/0870e1e61679dbb784561bc007c8cf0c66f48ec7) | 1.0.0 | UNKNOWN | `0870e1e61679dbb784561bc007c8cf0c66f48ec7` |
| [tountoun66/Melhome-app](https://github.com/tountoun66/Melhome-app/tree/dcec69abd7c2d03aa056d508657f7b965c5b4e79) | см. ниже | UNKNOWN | `dcec69abd7c2d03aa056d508657f7b965c5b4e79` |
| [tountoun66/melhome-bridge](https://github.com/tountoun66/melhome-bridge/tree/6b8ef8ec5795af16d42d9ea0269d26322d7e750d) | 2.0.0 | UNKNOWN | `6b8ef8ec5795af16d42d9ea0269d26322d7e750d` |

Полная машинная фиксация — upstream-lock.json. npm dist-tags, gitHead, engines и integrity — npm-metadata.json. Версии из default branch не выдаются за релизы.

## Выбор для G0

- VERIFIED: Matterbridge npm/release **3.11.5**, SHA `501eedbab4f1495776aed3b91567bc786174e949`; LICENSE Apache-2.0. Node engines: >=22.13 <23, >=24 <25, >=26 <27. Выбран Node 24; другие major не нужны для этого стенда.
- VERIFIED: официальный example npm/release **3.1.1**, SHA `66a3c74b160b8417646acd7cc80b8a3cfa188a2f`; Apache-2.0, тот же Node range; src/module.ts проверяет Matterbridge >=3.11.0. Default branch уже 3.1.2 — в G0 её не устанавливаем.
- VERIFIED: @matterbridge/core 3.11.5 зависит от **@matter/main 0.18.1**; npm gitHead Matter.js `888ae8ac4ffe4d495d13bc998f07f1dd3a5dfb1c`. Его Node runtime входит через @matter/nodejs. Отдельную latest-копию Matter.js в plugin не добавлять. Default branch Matter.js имеет 0.0.0-git и не является номером npm-релиза.
- VERIFIED: рецепт Termux nodejs-lts **24.22.3**, commit termux-packages `cf9876725d706c9ca64b9b8d07c472d5c85bb605`, `packages/nodejs-lts/build.sh`; npm отдельный пакет. Наличие этой версии на зеркале конкретной приставки UNKNOWN.
- VERIFIED: пакеты установлены вместе в Linux x64/Node 24.22.3, CLI help выполнен. Старт BLOCKED запретом networkInterfaces удалённой среды; Google/Android runtime UNKNOWN. См. test-report.md.

## Matterbridge API и пример

Проверены README, package exports, packages/core/package.json, packages/core/src/cli.ts и matterbridge.ts; в example 3.1.1 — src/module.ts, config и schema. CLI реально выводит --homedir, --add (абсолютный локальный путь или глобальное имя), --bridge, --nosudo, --novirtual, --mdnsinterface, --bind и --frontend. Для изоляции используется --homedir, не неподтверждённый profile-флаг.

Официальный пример экспортирует dynamic platform, регистрирует MatterbridgeEndpoint, задаёт clusters и обработчики; lifecycle onStart/onConfigure/onShutdown. Публичные API: registerDevice, createDefaultThermostatClusterServer, subscribeAttribute, addCommandHandler, setAttribute. Вызовы извлечены из реального source, не придуманы по ТЗ. Полный runtime-контракт callbacks и command failure остаётся предметом тестов G3.

Whitelist проверяет deviceName через validateDevice: **Thermostat (Auto)** (id Thermostat (AutoMode)) и **Dimmer**. Thermostat создаётся с heat/cool/auto и дочерними сенсорами; useInterval=false отключает периодическую симуляцию, но не начальную установку значений onConfigure. unregisterOnShutdown=false сохраняет регистрацию. Исходный schema содержит устаревшие title/description от Somfy: это дефект метаданных upstream, не основание менять его код в G0.

## Шаблон

GitHub snapshot **2.2.2**, Apache-2.0, требует Matterbridge >=3.11.0. Изучены AGENTS.md, src/module.ts, package.json и tsconfig.build.json. TypeScript ESM; scripts build/typecheck/lint/test:coverage и Vitest; штатные re-exports matterbridge/logger и matterbridge/matter/clusters.

**Найдено расхождение:** npm latest шаблона возвращает `1.0.3-dev-20251129-273d7b4`, а GitHub package.json — 2.2.2. После G0 стартовать от закреплённого GitHub snapshot, повторно проверить совместимость и lockfile; не делать npm install шаблона по latest. Пока шаблон в проект НЕ перенесён.

## Mitsubishi

@mgcrea/homebridge-melcloud-home **0.2.5**, исходники и npm совпадают по SHA. LICENSE прочитан: **MIT**, copyright Olivier Louvignes. Пакет как целое требует Homebridge ^2 и Node ^22/^24/^26; dependencies ws и zod. Копирование разрешённых частей потребует сохранить copyright и MIT license. Никакой код пока не скопирован в runtime.

Исследованы src/api/auth.ts, client.ts, types.ts, websocket.ts, token-store.ts и src/util/coalesce.ts. В прочитанных API-модулях нет импорта HAP/Homebridge; используются Node primitives, локальные API-модули, ws/zod. Это кандидат на выделение клиента, не отдельный подтверждённый стабильный npm client API. Реальные методы: getContext(), controlAtaUnit(unitId, patch), getWebSocketHash(), auth.getAccessToken()/invalidate(); websocket.run()/stop(). Концептуальный MelCloudClient из ТЗ не является API upstream. Детали и требуемые изменения после G0 — api-observations.md.

## Daikin и альтернативы

Daikin source snapshot 0.1.1 и npm 0.1.1 имеют разные SHA; npm gitHead `229ff4c0eafb7bde9b80dfeb34455ff5a6451b07`. Прочитаны LICENSE Apache-2.0, package.json, src/platform.ts, mapper.ts, writes.ts. Platform проверяет Matterbridge >=3.9.0, использует публичные thermostat/subscribeAttribute APIs; context.fabric отделяет локальные обновления от controller writes. Исходники полезны как пример границ и reconciliation, но тестовая совместимость с 3.11.5 НЕ доказана. Не переносить его Node20-допуск, OAuth, тарифные ограничения, debounce 1500 ms или fallback-значения в Mitsubishi.

andrew-blake/melcloudhome: MIT, pyproject version 0.1.0, Python >=3.13, HA + aiohttp/playwright. Только дополнительный источник; не runtime. Реальная версия HA integration может задаваться отдельным manifest, а pyproject не является доказательством номера последнего HA-релиза. Детальный API-аудит отложен до G1.

Homebridge npm 2.5.0 / Apache-2.0 использует Matter.js 0.18.0. Это отдельная платформа, не зависимость нашего плагина. homebridge-to-matter 0.1.0 требует Homebridge ^2; package.json заявляет MIT, но корневой LICENSE в просмотренном дереве отсутствует: статус LICENSE UNKNOWN, код не заимствовать до выяснения. Поддержка HeaterCooler через эту альтернативу не подтверждена.

Три tountoun66-репозитория имеют зафиксированные SHA; проверены деревья и доступные package.json. Корневых LICENSE и подтверждённого разрешения на перенос не найдено. Они не добавляются в зависимости; их cloud/public-server архитектура вне принятого решения. Глубокий аудит необязательных альтернатив не выполнен и не блокирует G0.

## Платформа и официальная интеграция

Matterbridge README перечисляет Linux/macOS/Windows; Android не заявлен. В установленном @matter/nodejs 0.18.1 файлы src/net/NodeJsNetwork.ts и NodeJsUdpSocket.ts используют os.networkInterfaces(), UDP и multicast membership. Наличие Node в Termux не доказывает их работу.

Источники для Android:
- https://github.com/termux/termux-app — каналы установки, совпадение подписей приложений, Android 12+ process limits.
- https://github.com/termux/termux-boot — будущий boot hook, G5.
- https://github.com/termux/termux-packages/blob/cf9876725d706c9ca64b9b8d07c472d5c85bb605/packages/nodejs-lts/build.sh — рецепт Node.
- https://github.com/termux/termux-packages/issues/14105 — пример platform-dependent networkInterfaces error, не доказательство ошибки всех приставок.
- https://github.com/termux/proot-distro/issues/696 — пример, когда native Termux работает, а PRoot ломает networkInterfaces. Поэтому PRoot не универсальное исправление.

Google поддерживает Thermostat; bridge/Google Hub/test VID rules проверены по https://developers.home.google.com/matter/supported-devices и https://developers.home.google.com/matter/get-started#vendor-id . Конкретный hub пользователя UNKNOWN.

Прямая официальная интеграция нового MELCloud Home для региона Израиль **UNKNOWN**. Проверенная страница регионального Mitsubishi-партнёра Alklima по-прежнему сообщает об отсутствии smart-home linking для Home и отличает его от старого MELCloud: https://kennisbank.alklima.nl/hc/nl/articles/41006227618321-MELCloud-home-linken-aan-Google-Home-of-andere-Smart-Home-diensten . Итальянский официальный PDF найден с пометкой Google Home available soon в индексе, но прямое чтение вернуло HTTP 403 — не используем это как доказательство доступности. Каталог Works with Google Home в аккаунте/регионе пользователя не просмотрен: проверить вручную именно MELCloud Home до G2. Старый MELCloud не считать новым API.

## Границы проверки

Не выполнены: полная dependency/license/security проверка транзитивного графа, компиляция Daikin/шаблона, live Mitsubishi login, сверка каждого enum с устройствами, Android runtime и Google commissioning. Верхнеуровневые лицензии и исходные API проверены предварительно; это не объявление всех upstream совместимыми. Ни upstream, ни AndroXA не изменены, Actions и публикаций не было.

