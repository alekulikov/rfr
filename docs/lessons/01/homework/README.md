# Домашнее задание к занятию 01. Сложный старт

Объём — около 6 часов. Результат сдаётся пулл-реквестом в ваш форк `rfr`.

## Часть 1. Свой форк и локальный запуск

1. Сделайте форк [qa-guru/rfr](https://github.com/qa-guru/rfr) в свой GitHub-аккаунт и склонируйте его.
2. Получите код занятия одним из двух способов.

   **Из бандла.** Подтяните код занятия из бандла `rfr-l01.bundle` (лежит в материалах занятия) и создайте от него рабочую ветку:

   ```bash
   git fetch ./rfr-l01.bundle v3/l01-first-e2e-live:v3/l01-first-e2e-live
   git switch -c hw/01-profile-tests v3/l01-first-e2e-live
   ```

   **Вручную, без бандла.** Повторите за преподавателем все, что было написано на занятии, в ветке `hw/01-profile-tests` от `main` вашего форка. Перед началом задач ваш проект должен совпадать с состоянием на конец занятия:

   - корневой `CLAUDE.md` с правилом проекта «без комментариев и Javadoc в коде» и skill `.claude/skills/rfr-page-object/SKILL.md`;
   - `config/TestConfig` — статические методы, значение берется из `-Drfr.<ключ>`, затем из `RFR_<КЛЮЧ>`, затем из локального значения по умолчанию; Gradle передает все `-Drfr.*` в тестовую JVM; `utils/RandomDataUtils` генерирует имя `lynx.…` и пароль;
   - Page Objects по skill: `ui/page/LandingPage`, `LoginPage` (без `URL` и `open()`: вход только с кнопки «Login»), `RegisterPage`, `MainPage`, `ProfilePage` и компонент `ui/component/Header`;
   - `@User TestUser` в параметре теста: `jupiter/extension/UserExtension` в `beforeEach` создает `data/UserFixture` и кладет его в Store, Store сам вызывает `close()` после теста; `UserFixture` создает пользователя в `rangiffler-auth` (пароль `{bcrypt}`, права `read` и `write`) и в `rangiffler-api` и удаляет его из обеих баз, даже если одна из них упала; `data/db/Databases` (пулы HikariCP) и `data/db/Jdbc`, SQL — в `src/test/resources/sql/auth` и `sql/api`;
   - тесты `test/auth/RegistrationTest` и `test/auth/LoginTest`.

   Если что-то не сходится, сверьтесь с бандлом или записью занятия, иначе задачи могут не лечь на ваш код.

3. Проверьте окружение: JDK 25, Node.js 22+, Docker.
4. Поднимите стенд. MySQL запускается через `docker-compose.yml` из корня проекта, `--wait` дожидается готовности БД:

   ```bash
   docker compose up -d --wait                    # MySQL 8.4 на 3306
   ./gradlew runAll                               # http://localhost:9001 и http://localhost:8081/graphiql
   (cd rfr-gql-client && npm ci && npm run dev)   # http://localhost:3001
   ```

5. Убедитесь, что тесты работают:

   ```bash
   ./gradlew :rfr-e2e:test --tests '*RegistrationTest' --tests '*LoginTest'
   ./gradlew :rfr-e2e:allureReport
   ```

   При первом запуске Playwright сам скачает браузер. Оба теста зелёные два прогона подряд, в отчёте Allure видны шаги `@Step`. После прогона тестовые пользователи удалены:

   ```sql
   SELECT COUNT(*) FROM `rangiffler-auth`.`user` WHERE username LIKE 'lynx.%';
   SELECT COUNT(*) FROM `rangiffler-api`.`user`  WHERE username LIKE 'lynx.%';
   ```

## Часть 2. Агент с нашим skill

Настройте **один** агент на выбор — Claude Code, Cursor, Codex или GigaCode — так, чтобы он видел skill `rfr-page-object` и Playwright MCP.

Skill — это папка с файлом `SKILL.md`: YAML-заголовок с полями `name` и `description` и инструкции в Markdown. Агент читает `description` и сам решает, когда применить skill, или вы вызываете его явно. Поле `name` должно совпадать с именем папки. Исходник skill в проекте один — `.claude/skills/rfr-page-object/SKILL.md`; если агент ищет skills в другой папке, сделайте символическую ссылку, а не копию, чтобы правила не разъехались.

### Claude Code

- Установка: `curl -fsSL https://claude.ai/install.sh | bash` (или `npm install -g @anthropic-ai/claude-code`), затем `claude` в корне проекта и вход в аккаунт.
- Skills: проектные — `.claude/skills/<name>/SKILL.md`, личные — `~/.claude/skills/<name>/SKILL.md`. Наш skill уже на месте.
- Вызов: автоматически по `description` или явно — `/rfr-page-object`.
- MCP: в корне проекта выполните `claude mcp add playwright -s project -- npx @playwright/mcp@0.0.83 --isolated`. Команда создаст `.mcp.json`; при следующем запуске подтвердите сервер `playwright`.
- Документация: <https://code.claude.com/docs/en/skills>.

### Cursor

- Установка: скачайте Cursor с <https://cursor.com/download> и откройте папку проекта.
- Skills: `.cursor/skills/`, `.agents/skills/` в проекте и `~/.cursor/skills/`, `~/.agents/skills/` у пользователя. Для совместимости Cursor читает и `.claude/skills/`, так что наш skill подхватится без изменений.
- Вызов: автоматически по `description` или в чате агента — `/` и имя skill.
- MCP: `.cursor/mcp.json`

  ```json
  {
    "mcpServers": {
      "playwright": {
        "command": "npx",
        "args": ["@playwright/mcp@0.0.83", "--isolated"]
      }
    }
  }
  ```
- Документация: <https://cursor.com/docs/skills>.

### Codex

- Установка: `npm install -g @openai/codex`, затем `codex` в корне проекта и вход через аккаунт ChatGPT.
- Skills: `.agents/skills/` от текущей папки до корня репозитория и `~/.agents/skills/` у пользователя. Подключите наш skill ссылкой:

  ```bash
  mkdir -p .agents/skills
  ln -s ../../.claude/skills/rfr-page-object .agents/skills/rfr-page-object
  ```

- Вызов: автоматически по `description`, через `/skills` или упоминанием `$rfr-page-object` в запросе.
- MCP: в `~/.codex/config.toml`

  ```toml
  [mcp_servers.playwright]
  command = "npx"
  args = ["@playwright/mcp@0.0.83", "--isolated"]
  ```

- Документация: <https://developers.openai.com/codex/skills>.

### GigaCode

- Установка: плагин GigaCode для VS Code или IDE JetBrains (IntelliJ IDEA, GigaIDE) из маркетплейса IDE, вход через GitVerse; включите агентный режим.
- Skills (VS Code): `.gigacode/skills/<name>/SKILL.md` в проекте. Подключите наш skill ссылкой:

  ```bash
  mkdir -p .gigacode/skills
  ln -s ../../.claude/skills/rfr-page-object .gigacode/skills/rfr-page-object
  ```

- Вызов: автоматически по `description`; список и отключение skills — в настройках GigaCode, раздел Skills. Если skill не применился, начните новую сессию.
- Для JetBrains и MCP сверьтесь с актуальной документацией: <https://gitverse.ru/docs/ai/ai-assistant-gigacode/gigacode-for-vscode/skills>.

### Проверка настройки

Спросите агента: «Какие правила skill `rfr-page-object` относятся к конструктору и проверкам?» и попросите через Playwright MCP перечислить роли и доступные имена элементов на `http://localhost:3001`. Приложите оба ответа к PR.

## Часть 3. Наращиваем покрытие с агентом

Код пишет агент по skill, вы ставите задачу, ревьюите результат по чек-листу skill и подтверждаете прогоном Gradle. Проход сценария через MCP — не запуск теста.

1. **Дополните `ui/page/ProfilePage`**: сейчас там есть только `open()` и `checkThatUsernameIs(username)`. Добавьте First Name, Surname, Location, аватар (`setInputFiles`), Save, Reset. Подсказки:
   - Location — MUI `Select`, то есть `combobox` с именем `Location`. Option ищите по флагу — `getByRole(OPTION)` с фильтром по `IMG` с точным именем страны: имя самого option выглядит как «France France».
   - После `save()` дождитесь сохранения, иначе `reload()` обгонит мутацию `UpdateUser` (почему — на занятии 6). Skill запрещает работу с сетью в PO, поэтому ждите не ответ GraphQL, а сообщение «Your profile is successfully updated» — web-first проверкой в методе `checkThat...`.
   - Аватар после сохранения — `img` в `main` с `src` вида `data:image/...`.
   - Шапку и переход в профиль уже описывает компонент `ui/component/Header` (`goToProfile()`): используйте его, а не новые локаторы.
2. **`test/profile/ProfileTest`** на пользователе из `@User`: сохранение каждого поля и чтение после reload, Reset возвращает сохранённые значения, смена страны (страна выбирается детерминированно, без случайности).
3. **`test/auth/LoginNegativeTest`**: неверный пароль и несуществующий пользователь — в обоих случаях `Bad credentials` (Spring Security скрывает `UsernameNotFoundException`). Локатор ошибки — `.form__error` шаблона `rfr-auth`: у `<p>` нет роли, поэтому здесь допустим CSS. Пароль в текст `@Step` не подставляйте.
4. **1–2 новых правила в `rfr-page-object`**, выведенные из практики, например про `combobox`/option или про ожидание результата действия через web-first проверку.

Постановку задачи агенту стройте так: цель, контекст (skill, пакеты, что mock), критерии приёмки, «сначала предложи публичные методы, код — после моего ОК». В PR зафиксируйте, какое замечание ревью превратилось в правило skill.

