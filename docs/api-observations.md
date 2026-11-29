# Предварительные наблюдения API — только исследование

**G0 BLOCKED. Реализация Mitsubishi не начата.** Источник: mgcrea/homebridge-melcloud-home 0.2.5, SHA b59c937b658700215685b832effdece99baa3fa5, MIT. Ссылки ниже относительны этому [snapshot](https://github.com/mgcrea/homebridge-melcloud-home/tree/b59c937b658700215685b832effdece99baa3fa5).

## VERIFIED по исходникам

| Область | Реальный upstream | Вывод для дальнейшего G1 |
|---|---|---|
| Авторизация | src/api/auth.ts: MelCloudHomeAuth, getAccessToken(), invalidate(); single-flight приобретение токена, refresh, PKCE/redirect login через IdentityServer/Cognito | Это не API старого MELCloud. Не реализовывать выдуманный password grant. Проверить refresh/relogin и redaction на ошибках. |
| Discovery | src/api/client.ts: getContext(); src/api/types.ts: contextSchema, buildings и guestBuildings, airToAirUnits | Один discovery на аккаунт; стабильный unit.id. Не использовать позицию в списке. |
| Управление | controlAtaUnit(unitId, patch), PUT с buildControlPayload | Payload содержит полный набор восьми ключей, незаданные поля null. Power/mode объединять. Ответ 204 не доказывает физическое применение. |
| Push | getWebSocketHash(); MelCloudHomeWebSocket.run()/stop(); parseDeltaFrame | Delta сообщает unitId и изменённые поля; не считать её автоматически полным новым ClimateState. Нужен актуальный readback/reconciliation. |
| Capabilities | isMultiSplitSystem, min/max по режимам, hasHalfDegreeIncrements и флаги Heat/Cool/Auto | В schema есть defaults; они не доказывают поддержку конкретным блоком. |
| Topology | unit.systemId необязателен; есть building и isMultiSplitSystem | Семантика systemId как наружного блока не подтверждена. Не группировать MXZ по имени здания или одному boolean. |
| Хранилище | FileTokenStore.save создаёт каталог mode 0700 и пишет JSON mode 0600 | writeFile напрямую не даёт атомарной замены. Проверить rotation, crash consistency и права существующего файла. |
| Границы | Прочитанные API-модули импортируют Node, локальные API-модули, ws/zod | Кандидат на извлечение без HAP. Полный package Homebridge не нужен как runtime dependency. |

## Что нельзя перенести без адаптации

1. `hasHeatOperationMode`, `hasCoolOperationMode`, `hasAutoOperationMode` имеют default(true); temperature limits имеют числовые defaults; isConnected default(true). Наше ТЗ запрещает превращать неизвестное в достоверное. Сохранить происхождение значения и валидировать capabilities, не экспортировать неподтверждённые функции как реальные.
2. Пустые arrays в discovery/schema могут скрыть отсутствие обязательного поля. Различать успешный пустой аккаунт, malformed payload и ошибку сессии. Не удалять endpoints на неуспешном discovery.
3. Клиент после 401 инвалидирует токен и повторяет запрос один раз; 403 классифицируется как auth failure. Для конкурентных 401 нужно проверить stale-token race, а не считать single-flight acquisition достаточным доказательством.
4. Ошибка HTTP может включать тело ответа/путь с ID; audit redaction охватывает все error objects, не только строки happy path. Токены и host account data в fixtures не переносить.
5. Прямой writeFile token-store надо оценить на атомарность, сохранение прав и поведение при прерывании. Не обещать Android Keystore.
6. Объединение команд и single writer нужны на unit и подтверждённую MXZ-группу. Не копировать coalescer без тестов Off ordering, stale pending intents, reconnect и shutdown.
7. Тип `ClimateState` из ТЗ — внутренний контракт. Реальный upstream клиент предоставляет getContext/controlAtaUnit, не listDevices/getState/applyPatch/subscribe. Адаптация должна явно связать эти границы.

## После G0

G1: дочитать все транзитивно используемые API-модули и их tests, провести полный dependency/license/security audit; решить package vs разрешённое извлечение; сохранить MIT attribution. Проверить реальные enum/DTO на обезличенных fixtures. Затем отдельная разрешённая read-only live проверка на устройстве владельца; никакого запроса пароля в чат. Схемы и mock-тесты не считаются доказательством совместимости с MAC-597IF-E.

Пока не копировались ни исходники клиента, ни OAuth-константы, ни credentials в проект. Исследовательские копии в рабочей среде не являются частью deliverable/runtime.
