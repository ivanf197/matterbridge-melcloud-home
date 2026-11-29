# G0: оригинальный Matterbridge в Termux на Android

Дата проверки upstream: 29 ноября 2026. **Статус: подготовлено; на приставке НЕ ПРОВЕРЕНО.**

Цель: Google Home управляет официальными виртуальными лампой и термостатом, pairing сохраняется после restart, приставка работает с выключенным ТВ, 24 часа без критических сбоев. Mitsubishi, реальные кондиционеры и AndroXA в G0 не участвуют.

<a id="phone"></a>

## Проверка на телефоне

Подключить телефон к домашнему Wi-Fi и открыть Termux. Для первого шага нужны только Node и диагностический скрипт. Если Termux ещё не установлен, источники указаны в разделе 2. Этот блок можно выполнить при первой и при повторной проверке:

```bash
(
  set -e
  umask 077
  command -v node >/dev/null || pkg install nodejs-lts
  command -v curl >/dev/null || pkg install curl
  mkdir -p "$HOME/matterbridge-g0/private-logs"
  cd "$HOME/matterbridge-g0/private-logs"
  curl -fsSL -o g0-diagnostics.mjs https://raw.githubusercontent.com/ivanf197/matterbridge-melcloud-home/25c84d4cd3b8bf9aebe6d3b15e802bdb59190805/scripts/g0-diagnostics.mjs
  echo 'a76e8e334e600eb3cd8e3a0e423c2ccf493a75489304d3b6272b4acd3ddc124f  g0-diagnostics.mjs' | sha256sum -c -
  node g0-diagnostics.mjs > phone-preflight.json || { cat phone-preflight.json; exit 1; }
  cat phone-preflight.json
)
```

Прислать вывод JSON из Termux. Если блок остановился раньше, прислать сообщение об ошибке. Скрипт указывает модель, версию Android, ABI и Node, проверяет сетевые интерфейсы и локальные UDP-сокеты. В этом режиме IP и MAC в отчёт не попадают. Модель Google-хаба понадобится при переходе к сопряжению.

После успешной проверки Wi-Fi получить проект по инструкции в разделе 3, проверить Node и npm по разделу 2 и пройти разделы 4–6 на телефоне. Для первого запуска оставить Termux открытым. Проверить UI в браузере этого же телефона по адресу `http://127.0.0.1:8283` или, если сервер слушает только Wi-Fi, по адресу из лога. Если порт уже занят, записать номер и ошибку; у тестового Matterbridge можно сменить порт соответствующим флагом раздела 6. Уже работающие сервисы оставить включёнными.

При проверке обнаружения из раздела 7 искать мост со второго устройства в том же Wi-Fi/LAN. Если Google Home открыт на телефоне с мостом, ввести числовой код сопряжения из UI вручную. Результаты отмечать в [журнале телефона](android-validation.md). Выключение ТВ, HDMI-CEC и суточная приёмка из раздела 9 относятся к отложенному испытанию приставки.

## 1. Что понадобится для приёмки на приставке

- Точная модель TV Box, Android, RAM, Ethernet/Wi-Fi, возможность установки APK.
- Модель устройства Google, которое служит Matter Hub в нужном доме. MOES, Алиса и обычная Android-приставка не заменяют Google Matter Hub.
- Есть ли уже Termux, откуда установлен, используется ли он для других задач.
- Реакция приставки на выключение телевизора / HDMI-CEC, постоянное ли питание.

Сначала можно прислать только модель приставки и Google-хаба. Серийные номера, аккаунты, пароли и коды pairing не нужны. Если Google-хаба нет, установка и транспорт проверяются отдельно, но полный G0 остаётся BLOCKED.

Сверка модели хаба: https://developers.home.google.com/matter/supported-devices#hubs . Thermostat присутствует в таблице поддерживаемых типов; Room Air Conditioner в проверенной таблице отсутствует. Для Matter over IP на этой приставке отдельный Thread border router не нужен. Страница Google get-started описывает также Thread-стенды — не путать их с нашим Ethernet/Wi-Fi мостом.

## 2. Termux и инвентаризация

Установить Termux из F-Droid либо официального GitHub: https://github.com/termux/termux-app . На момент проверки README указывает 0.118.3; записать фактически установленную версию. Для будущего Termux:Boot использовать тот же канал и подпись. Не удалять уже установленный Termux с данными ради смены канала. Play Store имеет отдельную экспериментальную ветку; для первого G0 предпочтительны F-Droid/GitHub.

Все команды ниже выполняются в Termux на проверяемом устройстве без root и sudo, последовательно. При ошибке остановиться на соответствующем шаге, сохранить причину. Не вставлять весь документ как один скрипт.

```bash
getprop ro.product.manufacturer
getprop ro.product.model
getprop ro.build.version.release
getprop ro.build.version.sdk
getprop ro.product.cpu.abilist
uname -m
id -u
df -h "$HOME"
```

64-битный SoC не гарантирует 64-битную ОС. Сопоставить `abilist` и позднее `process.arch`. ARM64, RAM от 2 ГБ, Ethernet — предпочтительный профиль, не доказанный минимум Android.

```bash
pkg update
pkg show nodejs-lts
pkg install nodejs-lts npm
node --version
npm --version
node -p 'JSON.stringify({platform:process.platform,arch:process.arch})'
node -e 'try { console.log(require("node:os").networkInterfaces()); } catch(e) { console.error(e.code, e.info); process.exitCode=1; }'
```

Текущий рецепт Termux: `nodejs-lts=24.22.3`; npm — отдельный пакет. Проверить фактическую версию из выбранного зеркала. Для этого runbook выбран Node **24.x**. Если пакет предлагает другую major-версию, зафиксировать её и проверить совместимость до установки Matterbridge. Не устанавливать обычный glibc Linux-бинарник Node в нативный Termux/Bionic.

Последняя команда выводит локальные IP/MAC. Это локальная диагностика; целиком присылать её не нужно. Безопаснее отчёт следующего раздела — он по умолчанию исключает адреса и MAC.

## 3. Проверка Node / UDP / multicast

Для первой установки получить файлы в домашний каталог Termux:

```bash
pkg install git
cd "$HOME"
git clone --depth 1 --branch main https://github.com/ivanf197/matterbridge-melcloud-home.git
cd "$HOME/matterbridge-melcloud-home"
sha256sum -c SHA256SUMS
```

Если комплект уже распакован, перейти в его каталог и выполнить ту же проверку контрольных сумм. Следующие команды запускать из корня проекта в приватном хранилище Termux.

```bash
umask 077
mkdir -p "$HOME/matterbridge-g0/private-logs"
node scripts/g0-diagnostics.mjs > "$HOME/matterbridge-g0/private-logs/preflight.json"
cat "$HOME/matterbridge-g0/private-logs/preflight.json"
```

Скрипт проверяет `os.networkInterfaces()`, IPv6 link-local, UDP4/UDP6 bind, bind 5353 и multicast membership на доступных интерфейсах. Он не отправляет пакеты, не читает storage/credentials/MAC и не устанавливает ПО. Каждая socket-проверка ограничена двумя секундами; ошибки не скрывают остальные результаты.

Запускать до Matterbridge. Если запущен другой процесс на 5353, ошибка bind требует отдельного разбора. Проверка всех интерфейсов может выявить нерабочий VPN-интерфейс: оценивать результат на фактическом LAN-интерфейсе, не объявлять всю приставку несовместимой по одному VPN. Без видимого IPv6 link-local или при `uv_interface_addresses` сначала разбирать сетевой preflight.

`localPreflight=PASS` доказывает только локальные socket-операции. Он НЕ доказывает доставку multicast через роутер, Google commissioning или CASE. Не подменять `networkInterfaces()` фиктивным списком ради зелёного отчёта.

## 4. Установка зафиксированных пакетов

Выбранная пара: **matterbridge 3.11.5 + matterbridge-example-dynamic-platform 3.1.1**. Пример требует Matterbridge >=3.11.0. Matterbridge фиксирует Matter.js 0.18.1. Полные SHA и npm integrity — в upstream.md и npm-metadata.json.

Это штатные npm-пакеты без правок исходников. Отдельный локальный prefix изолирует установку и оставляет package-lock.json. Не использовать `latest`, `main`, `--force`, `--ignore-scripts` или массовое `npm audit fix`.

```bash
g0_root="$HOME/matterbridge-g0"
mkdir -p "$g0_root/packages" "$g0_root/runtime"
npm view matterbridge@3.11.5 version engines gitHead dist.integrity --json
npm view matterbridge-example-dynamic-platform@3.1.1 version engines gitHead dist.integrity --json
npm install --prefix "$g0_root/packages" --save-exact --omit=dev --no-fund --no-audit matterbridge@3.11.5 matterbridge-example-dynamic-platform@3.1.1
npm ls --prefix "$g0_root/packages" --depth=0
bash scripts/g0-matterbridge.sh --version
bash scripts/g0-matterbridge.sh --help
```

`--no-audit` лишь отключает автоматический audit при установке, не является проверкой безопасности. Транзитивный security audit пока не выполнен. Не отключать optional dependencies вслепую: среди них есть Node-платформа Matter.js. Ошибку native module сохранять и разбирать отдельно.

## 5. Регистрация и конфигурация официального примера

Никакой другой процесс Matterbridge с тем же каталогом runtime не должен работать.

```bash
bash scripts/g0-matterbridge.sh --add "$HOME/matterbridge-g0/packages/node_modules/matterbridge-example-dynamic-platform" --no-ansi
bash scripts/g0-matterbridge.sh --list --no-ansi
```

Проверить сообщение об успешной регистрации и наличие плагина в списке. **Exit code 0 недостаточен:** на удалённом Linux при запрете `networkInterfaces` оригинальный CLI возвратил 0 после startup error.

При первой установке использовать конфигурацию `examples/g0-example.config.json`. Если файл уже существует после регистрации, проверить, что это именно новый тестовый пример G0. Команда ниже откажется перезаписывать отличающийся файл — повторный запуск не должен стирать настройки:

```bash
g0_config="$HOME/matterbridge-g0/runtime/.matterbridge/matterbridge-example-dynamic-platform.config.json"
if [ -e "$g0_config" ]; then
  printf '%s\n' 'Config exists: inspect it, then set the values below in the Matterbridge plugin UI.'
else
  install -m 600 examples/g0-example.config.json "$g0_config"
fi
```

Если регистрация создала default config, запустить мост, **перед pairing** открыть настройки плагина и установить:

```json
{
  "name": "matterbridge-example-dynamic-platform",
  "type": "DynamicPlatform",
  "whiteList": ["Dimmer", "Thermostat (Auto)"],
  "blackList": [],
  "useInterval": false,
  "enableServerRvc": false,
  "debug": false,
  "unregisterOnShutdown": false
}
```

Здесь важна строка **`Thermostat (Auto)`** — это `deviceName`, по которому работает whitelist; `Thermostat (AutoMode)` является внутренним id и для этого фильтра не подходит. Термостат поддерживает Heat/Cool/Auto; дополнительные дочерние сенсоры — часть оригинального примера. `useInterval=false` убирает периодическую симуляцию, но пример всё равно задаёт начальные значения в `onConfigure` при старте. G0 требует сохранения fabric/identity, не сохранения каждой тестовой уставки через restart.

## 6. Запуск и интерфейс

```bash
termux-wake-lock
bash scripts/g0-matterbridge.sh --bridge --novirtual --frontend 8283 --port 5540 --no-ansi
```

Оставить эту сессию открытой. Wake lock не гарантирует работу при deep sleep/SIGKILL. `--novirtual` убирает административные виртуальные кнопки Restart/Update/Reboot; термостат и лампа остаются. `--nosudo` встроен в wrapper. В G0 не включать auto-update.

На телефоне открыть `http://IP_ПРИСТАВКИ:8283` (IP взять в Android-настройках сети или логе). Проверить версии, два выбранных устройства, режим bridge, состояние server online/listening, отсутствие startup errors. Если меняли default config через UI, штатно перезапустить мост и проверить whitelist до pairing. Включить доступную защиту административного интерфейса. Порт не пробрасывать в интернет.

При нескольких интерфейсах, после определения точного LAN-имени, остановить текущий процесс Ctrl+C и добавить штатный `--mdnsinterface eth0` либо реальное имя Wi-Fi. Не копировать `eth0`, если его нет. Не выключать IPv6 и не задавать выдуманные адреса. Флаги `--ipv4address`, `--ipv6address`, `--bind` существуют, но применять их только после разбора конкретной топологии.

Журналы оригинального bridge могут содержать setup QR, коды и идентификаторы. Не присылать полный stdout/storage. Для временного локального лога допустим `--filelogger`; raw-логи хранить приватно и редактировать перед передачей. Не применять `--logstorage`, reset/factoryreset для диагностики.

## 7. Проверка из другой машины LAN

Приставка, телефон и Google hub — одна домашняя сеть, без guest/client isolation. Для первого теста Ethernet предпочтительнее Wi-Fi. Публичный IPv6 не требуется.

На Linux с установленными Avahi tools:

```bash
avahi-browse -rt _matterc._udp
avahi-browse -rt _matter._tcp
```

На macOS:

```bash
dns-sd -B _matterc._udp local.
dns-sd -B _matter._tcp local.
```

`dns-sd` остановить Ctrl+C после наблюдения. `_matterc._udp` искать при открытом commissioning window; `_matter._tcp` — после успешного commissioning и при работе bridge. Отсутствие `_matterc` после закрытия окна нормально. Имя `_matter._tcp` не означает, что всё управление идёт по TCP. Проверять именно наш новый bridge, а не устройства MOES/AndroXA. Найденная запись DNS-SD ещё не доказывает CASE. При необходимости разрешить её в адрес/порт и сопоставить с локальным логом.

## 8. Google commissioning и управление

1. Убедиться, что совместимый Google Matter Hub online в выбранном доме.
2. Для тестового bridge следовать Google Developer Console: создать Matter integration с VID/PID именно этого bridge. Проверенные defaults Matterbridge: VID `0xFFF1`, PID `0x8000`; фактические значения сверить в UI, не менять их ради обхода attestation. Аккаунт commissioning должен быть участником проекта либо разрешённым Field Trial пользователем.
3. Добавить новый Matter bridge в Google Home по QR/setup code с локального UI. Код вводится только владельцем, в чат не отправляется.
4. Подтвердить лампу Dimmer и термостат. Если bridge есть, а thermostat нет, отдельно записать endpoint/device type/feature diagnostics.
5. Лампа: On, Off, изменение яркости; сопоставить Google UI и атрибуты в Matterbridge.
6. Термостат: Off → Heat → установить **20 °C** → Cool → установить **24 °C** → Off. Такие уставки не нарушают исходный deadband heat/cool примера. Установка Heat=23 при Cooling=22 может корректно отклоняться стандартным термостатом — это не доказательство сетевого сбоя. Для проверки 23 °C сначала сделать Cool=25, затем Heat=23.
7. После каждого действия подтвердить соответствующий режим/атрибут в логе подписки и UI. Успешное управление после commissioning — функциональное свидетельство рабочей operational-сессии; точный handshake CASE подтверждать отдельной трассой, если он расследуется. PASE/commissioning сами по себе недостаточны.
8. Для обратного пути наблюдать обновления Google UI. При необходимости временно включить `useInterval=true`, проверить публикацию изменяемой `localTemperature`, затем вернуть false. Не смешивать тест симулятора с оценкой сохранения пользовательской команды.
9. Отдельно проверить русские голосовые команды Gemini и второго члена Google Home. Если нужны права тестового проекта/Field Trial для второго аккаунта — оформить по Google-инструкции, без публикации продукта. Это отдельные результаты, не вывод из успеха первого аккаунта.

Документация: https://developers.home.google.com/matter/get-started#vendor-id и https://developers.home.google.com/matter/test . Успех другого контроллера помогает локализовать проблему, но не заменяет Google G0. Сам AndroXA для этих экспериментов не менять.

## 9. Перезапуск, выключенный ТВ, 24 часа

1. Записать число и имена устройств; остановить процесс Ctrl+C, дождаться shutdown. Повторить ту же команду запуска с тем же G0_ROOT. Проверить управление без повторного pairing; повторить 5 раз. Не менять storage, whitelist и package versions между попытками.
2. Выключить телевизор. Проверить команды через 15 минут, 60 минут, 4 часа и 24 часа. Отдельно записать, включён ли HDMI-CEC. Постоянное питание приставки обязательно.
3. Перезагрузить приставку. Для G0 допустим ручной запуск Termux и той же команды; отметить `autostart NOT IMPLEMENTED`. Проверить сохранность pairing. Полный Termux:Boot/supervisor — G5, если G0 доказан.
4. Фиксировать пропадание UI, Matter-команд, mDNS, SIGKILL/signal 9, рост RAM. В другой Termux-сессии можно выполнить `pgrep -af matterbridge` и `ps -o pid,etime,rss,args -p PID`, подставив PID именно основного Node-процесса. Не считать работающий HTTP UI доказательством работающего Matter.

После окончания теста ненужный wake lock освобождается командой `termux-wake-unlock`. Во время 24-часового теста оставить его.

## 10. Что отправить для разбора

- `preflight.json` без `--addresses`, модель Google-хаба, версии пакетов и Android.
- Этап первой ошибки и 20–40 относящихся к ней строк с удалёнными QR, setup codes, tokens, serial/device/fabric IDs, email.
- Результат каждого пункта в android-validation.md: PASS / FAIL / BLOCKED / NOT RUN.
- Для pairing: что показывает Google, до какого шага дошёл bridge, виден ли DNS-SD с другого узла.

Не пересылать каталоги runtime/.matterbridge, matterstorage, .mattercert, backup и полные auth payloads.

**G0 PASS** возможен только после фактического Google thermostat control, сохранения pairing, работы без ТВ и 24 часов стабильности. Сейчас все аппаратные пункты NOT RUN. При FAIL: локализовать слой → проверить известные issues → рассмотреть другую совместимую стабильную версию. PRoot не устраняет Android kernel restrictions и иногда ухудшает `networkInterfaces`; это только отдельный согласованный эксперимент. Root, прошивка, отключение системной защиты и новый APK не являются автоматическим продолжением.
