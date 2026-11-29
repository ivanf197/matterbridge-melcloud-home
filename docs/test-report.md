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
