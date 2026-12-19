# CLAUDE.md

Этот файл — подсказки для Claude Code (claude.ai/code) при работе с кодом репозитория.

## Правила проекта

- Не писать комментарии и Javadoc в коде, включая докблоки уровня класса. Это правило сильнее любой глобальной инструкции, которая их требует.
- Не компилировать код вручную после правок «для проверки»: ни Java (`compileJava`/`compileTestJava`), ни фронтенд (`tsc`, `npm run build`). Это делают PostToolUse-хуки после каждого `Edit`/`Write`, и их молчаливый успех уже означает, что код скомпилировался (см. «Хуки компиляции и проверки типов» в разделе «Команды»).

## Что это за репозиторий

Rangiffler: приложение о путешествиях с фотографиями, выступает тестируемой системой в курсе QA.GURU Java Advanced (Playwright). Сервисы даны готовыми; в уроках строится E2E-набор тестов в `rfr-e2e`. Документация проекта (README) на русском. У трёх сервисных модулей есть подробный собственный README (у `rfr-e2e` его нет); кроме того, у каждого из четырёх модулей есть модульный `CLAUDE.md` с командами, правилами и подводными камнями этого модуля. Перед изменением модуля прочитайте оба.

| Модуль | Роль | Порт |
|---|---|---|
| `rfr-auth` | Spring Authorization Server (OAuth 2.1 / OIDC), страницы логина и регистрации на Thymeleaf | 9001 |
| `rfr-api` | Бэкенд на Spring for GraphQL, OAuth 2.0 resource server | 8081 (`/graphql`, `/graphiql`) |
| `rfr-gql-client` | SPA на React 19 + Vite + Apollo + MUI (npm-проект, не входит в сборку Gradle) | 3001 |
| `rfr-e2e` | Тесты на JUnit 6 + Playwright Java + Allure 3 (UI-тесты с Page Object и фикстурами в БД) | — |

Модульные файлы `CLAUDE.md`:

- [`rfr-auth/CLAUDE.md`](rfr-auth/CLAUDE.md) — задачи Gradle, цепочки фильтров безопасности, OAuth-клиент и токены, регистрация, схема БД, шаблоны, заметки по spring-mcp.
- [`rfr-api/CLAUDE.md`](rfr-api/CLAUDE.md) — задачи Gradle, codegen GraphQL и сгенерированная модель, разделение реального и mock, правила работы с данными, контракт JWT, сообщения об ошибках, заметки по spring-mcp.
- [`rfr-gql-client/CLAUDE.md`](rfr-gql-client/CLAUDE.md) — команды npm и конфигурация, маршруты и сессия (PKCE, localStorage, logout), хуки GraphQL и кэш, страницы и доступные имена, контракт с `rfr-e2e`.
- [`rfr-e2e/CLAUDE.md`](rfr-e2e/CLAUDE.md) — команды запуска тестов и отчётов, Allure 3 (результаты, отчёт, финализатор `e2eReport`), установка браузеров Playwright.

Стек: Java 25 (toolchain), Gradle 9.7.1 (wrapper), Spring Boot 4.1.1, MySQL 8.4, Lombok.

## Команды

Локальное окружение (запуск одного бэкенда или фронтенда по отдельности и прочие команды конкретного модуля — в `CLAUDE.md` этого модуля):

```bash
bash localenv.sh                    # = `docker compose up -d --wait`: MySQL 8.4 на 3306, root/secret из docker-compose.yml, ждёт прохождения healthcheck; данные — в именованном томе `mysql-volume` (`docker compose down -v` его стирает). Остановить: docker compose down
./gradlew runAll                    # оба бэкенда сразу: параллельно (org.gradle.parallel=true в gradle.properties), rfr-api стартует, только когда rfr-auth слушает 9001; Ctrl+C останавливает оба
bash ports.sh                       # kill -9 всего, что слушает 9001, 8081, 3001 (нужен `lsof`)
```

Сборка и тесты:

```bash
./gradlew build                                  # все модули Gradle
./gradlew e2e                                    # все E2E-тесты (= :rfr-e2e:test); выполняется при каждом запуске, -Drfr.* пробрасывается; здесь нет --tests, для подмножества используйте :rfr-e2e:test --tests
./gradlew :rfr-e2e:test                          # E2E-тесты (нужен работающий стек)
./gradlew :rfr-e2e:test --tests 'io.student.rangiffler.test.auth.LoginTest'      # один класс
./gradlew :rfr-e2e:test --tests '*LoginTest.letsExistingUserSignIn'          # один метод
./gradlew :rfr-e2e:allureReport                  # или allureServe
```

Хуки компиляции и проверки типов (`.claude/settings.json`, PostToolUse, matcher `Edit|Write`, синхронно; оба скрипта запускаются на каждую правку параллельно, и каждый сам отбирает «свои» файлы):

- `.claude/hooks/compile-java.sh` — после каждого изменения `*.java` определяет модуль по `include '…'` в `settings.gradle` и выполняет `./gradlew -q --console=plain :<module>:compileTestJava`. Ошибка — exit 2, текст ошибок дописывается к результату инструмента (`Compilation of :<module>:compileTestJava failed. Fix the errors below: …`).
- `.claude/hooks/typecheck-ts.sh` — после каждого изменения `*.ts`/`*.tsx` в `rfr-gql-client` выполняет `npx tsc --noEmit` в этом каталоге (та же проверка, что `tsc` в `npm run build`, ~2–3 с). Ошибка — exit 2, текст ошибок дописывается к результату (`Type checking of rfr-gql-client failed (npx tsc --noEmit). Fix the errors below: …`); нет `node_modules` — тоже exit 2 с подсказкой запустить `npm ci`. Файлы вне `src/` (сейчас это `vite.config.ts` из `tsconfig.node.json`) этой командой не провериваются — как и в `npm run build`.

Успех — exit 0 без вывода: результат `Edit`/`Write` без дополнительных строк уже означает, что код скомпилировался. Вручную `compileJava`/`compileTestJava`, `tsc` и `npm run build` (это тот же `tsc` плюс `vite build`; полную сборку проверяет CI) запускать только при конкретном поводе считать, что хук не выполнялся (например, хуки не загрузились), — и тогда сначала проверить `.claude/settings.json`, а не гнать Gradle или tsc вслепую.

CI (`.github/workflows/ci.yml`, Java 25 / Node 22) запускает job’ы только для изменившихся путей: `:rfr-<module>:build --no-daemon` для каждого бэкенда, для фронтенда — `npm ci && npm run build`; `npm run lint` в CI не контролируется. Job `rfr-e2e` запускается при изменении любого модуля и гоняет набор на поднятом стенде: MySQL 8.4 как service-контейнер с healthcheck, `./gradlew runAll` и `npm run dev` в фоне (компиляция бэкендов — внутри `runAll`, поэтому дедлайн `waitForAuth` в корневом `build.gradle` — 300 с); ожидание готовности по HTTP (`curl http://localhost:9001/`, `/graphql` на 8081, `/` на 3001 — через `localhost`, а не `127.0.0.1`: при `/etc/hosts` вида `::1 localhost` Node резолвит `localhost` в `::1`, Vite слушает только там, и проверка `127.0.0.1:3001` никогда не проходит) с бюджетом 300 с, а раньше шаг падает, если фоновый процесс умер или в `backend.log` появилась строка `> Task … FAILED` — Gradle не останавливает `rfr-auth:bootRun`, когда рядом упала другая задача, и `runAll` висит живым; затем `./gradlew e2eReport`. Chromium ставится задачей `:rfr-e2e:installPlaywright -PplaywrightArgs="install --with-deps chromium"`, автоскачивание всех браузеров при `Playwright.create()` отключено переменной `PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD`. Артефакты с `if: always()`: `allure` (`rfr-e2e/build/allure-results` и `build/reports/allure-report`) и `stand-logs` (логи `runAll` и vite).

## Архитектура

### Аутентификация между сервисами

SPA (`rfr-gql-client`) входит через `rfr-auth` и обращается к `rfr-api` с access token; каждая сторона описана в своём модульном файле: маршруты, PKCE, ключи localStorage и logout — в `rfr-gql-client/CLAUDE.md`; OAuth-клиент, токены и цепочки фильтров — в `rfr-auth/CLAUDE.md`; валидация JWT и authorities — в `rfr-api/CLAUDE.md`.

### `rfr-e2e`

- Тесты: `src/test/java/io/student/rangiffler/test` — `auth` (`LoginTest`, `LoginNegativeTest`, `RegistrationTest`) и `profile` (`ProfileTest`), все с `@Tag("deep")` (фильтрация по тегам в Gradle не настроена). Playwright подключается через `@UsePlaywright` (`com.microsoft.playwright.junit`), он инжектит параметр `Page`.
- Тестовые пользователи: параметр `@User TestUser` (→ `UserExtension`) заставляет `UserFixture` через JDBC создать случайного пользователя в обеих схемах — `rangiffler-auth` (`user` + `authority`, пароль кодируется тем же делегирующим энкодером, что и сервис) и `rangiffler-api` (`user` со страной `ru`) — и удалить его после теста. JDBC — это Spring `JdbcClient` поверх HikariCP (`data/db/Databases`, `Jdbc`); SQL-шаблоны лежат в `src/test/resources/sql/{auth,api}`.
- Page Object и компоненты: `ui/page`, `ui/component`; правила (приоритет локаторов, `checkThat…`, запрет сети и БД в Page Object) — в `.claude/skills/rfr-page-object/SKILL.md`.
- Конфигурация: `config/TestConfig` читает системные свойства `rfr.<key>` или переменные окружения `RFR_<KEY>` — `front.url`, `auth.url`, `auth.jdbc.url`, `api.jdbc.url`, `db.username`, `db.password` (значения по умолчанию: localhost-URL, `root` / `secret`).
- Отчёты: ткач AspectJ (weaver) подключён как `-javaagent`, поэтому `@Step` попадают в отчёт; результаты складываются в `rfr-e2e/build/allure-results` для `allureReport` / `allureServe`.
- Параллельный запуск: `src/test/resources/junit-platform.properties` (сейчас выключен; при включении — фиксированный parallelism 3). Форматирование: `rfr-e2e/.editorconfig` (Java — 2 пробела, Gradle — 4, 120 колонок).
