# matterbridge-melcloud-home

Независимый проект для `ivanf197`. Основное ТЗ: [PROJECT_SPEC.md](PROJECT_SPEC.md), прочитано полностью (670 строк). Исходное вложение `MELCloud_Home_Matterbridge_Codex.md` сохранено под рабочим именем без изменения содержания.

**G0 на телефоне:** устанавливаем самостоятельный Android APK и включаем сервис кнопкой «Запустить мост». В APK включены оригинальный Matterbridge, Node.js для Android и официальный пример с виртуальным термостатом. Испытание приставки отложено, работа на телефоне ожидает аппаратного подтверждения.

[Установка и проверка на телефоне](docs/G0-ANDROID.md)

- [Аудит upstream и совместимость](docs/upstream.md)
- [Предварительные наблюдения API](docs/api-observations.md)
- [Организация разработки и экономия CI](docs/development-principles.md)
- [Фактический отчёт локальной проверки](docs/test-report.md)
- [Результаты аппаратной проверки — заполнить](docs/android-validation.md)
- [Следующие этапы и передача контекста](NEXT_CHAT_HANDOFF.md)

AndroXA прочитан только как источник принципов организации разработки. Ни его содержимое, ни workflow, ни конфигурации устройств не изменены и не перенесены. Для APK используется отдельный [workflow Android G0](.github/workflows/android-g0.yml).

Исходники и журнал G0 ведутся в отдельном [репозитории ivanf197/matterbridge-melcloud-home](https://github.com/ivanf197/matterbridge-melcloud-home), ветка `main`.
