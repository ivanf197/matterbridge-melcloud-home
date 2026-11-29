# matterbridge-melcloud-home

Независимый проект для `ivanf197`. Основное ТЗ: [PROJECT_SPEC.md](PROJECT_SPEC.md), прочитано полностью (670 строк). Исходное вложение `MELCloud_Home_Matterbridge_Codex.md` сохранено под рабочим именем без изменения содержания.

**Сейчас проверяем оригинальный Matterbridge в Termux на телефоне.** Первый шаг — [сетевая диагностика телефона](docs/G0-TERMUX.md#phone). Испытания приставки отложены. Для перехода к реализации Mitsubishi по-прежнему нужна приёмка G0 на целевом оборудовании.

Начать с [инструкции G0](docs/G0-TERMUX.md). Она включает установку фиксированных версий, виртуальный термостат, диагностику сети, commissioning и 24-часовую проверку.

- [Аудит upstream и совместимость](docs/upstream.md)
- [Предварительные наблюдения API](docs/api-observations.md)
- [Организация разработки и экономия CI](docs/development-principles.md)
- [Фактический отчёт локальной проверки](docs/test-report.md)
- [Результаты аппаратной проверки — заполнить](docs/android-validation.md)
- [Следующие этапы и передача контекста](NEXT_CHAT_HANDOFF.md)

AndroXA прочитан только как источник принципов организации разработки. Ни его содержимое, ни workflow, ни конфигурации устройств не изменены и не перенесены. GitHub Actions не запускались.

Исходники и журнал G0 ведутся в отдельном [репозитории ivanf197/matterbridge-melcloud-home](https://github.com/ivanf197/matterbridge-melcloud-home), ветка `main`.
