# rfr-e2e

E2E-тесты Rangiffler на JUnit 6 + Playwright Java + Allure 3: Page Object и компоненты в `ui/page` и `ui/component`,
тестовые пользователи создаются через JDBC в обеих схемах. Собственного `README.md` у модуля нет: как поднять стенд —
шаги 1–4 `../README.md`, репозиторные команды и CI — в `../CLAUDE.md`; правила Page Object (приоритет локаторов,
`checkThat…`, запрет сети и БД в Page Object) — в `../.claude/skills/rfr-page-object/SKILL.md`.

## Команды

Запускаются из корня репозитория. Нужен работающий стек из шагов 1–4 `../README.md`: MySQL (`bash localenv.sh`),
`rfr-auth`, `rfr-api`, `rfr-gql-client`.

```bash
./gradlew e2e                                          # все тесты (= :rfr-e2e:test), без отчёта
./gradlew e2eReport                                    # e2e + отчёт Allure, даже если тесты упали
./gradlew :rfr-e2e:test --tests '*LoginTest'           # один класс (можно полное имя)
./gradlew :rfr-e2e:test --tests '*LoginTest.letsExistingUserSignIn'   # один метод
./gradlew :rfr-e2e:allureReport                        # отчёт из накопленных build/allure-results
./gradlew :rfr-e2e:allureServe                         # отчёт через локальный сервер Allure
./gradlew :rfr-e2e:installPlaywright                    # Playwright CLI install chromium; аргументы CLI — через -PplaywrightArgs
```

- `e2e` и `e2eReport` объявлены в корневом `build.gradle`. Это обычные задачи, а не `Test`, поэтому `--tests` с ними
  не работает — только с `:rfr-e2e:test`. Параметры `-Drfr.*` из командной строки Gradle доходят до тестов при
  запуске через любую из этих задач (`systemProperties` у `test` в `build.gradle` модуля).
- `:rfr-e2e:test` всегда выполняется заново (`outputs.upToDateWhen { false }` в корневом `build.gradle`).
- Первая сборка отчёта скачивает в `build/allure` ≈0,5 ГБ: `node/` (Node.js для npm — `downloadNode`), `allure3/`
  (npm-пакет Allure 3 — `installAllure3`), `commandline/` (дистрибутив `allure-commandline` с собственным Node —
  `downloadAllure`). Повторно `downloadNode`, `installAllure3`, `downloadAllure` и `allureReport` — UP-TO-DATE.
- `installPlaywright` — вызов CLI Playwright (`com.microsoft.playwright.CLI`) из `testRuntimeClasspath`; по умолчанию
  `install chromium`, в CI — `-PplaywrightArgs="install --with-deps chromium"` (ставит и системные библиотеки Ubuntu
  через sudo). Без него браузеры всё равно скачиваются при первом `Playwright.create()`, но все три; в CI это отключено
  переменной `PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD`, поэтому ставится только Chromium.
- Каждый запуск `:rfr-e2e:test` печатает ≈50 строк `Playwright Host validation warning` со стеком
  `validateDependenciesLinux`: драйвер при `Playwright.create()` проверяет системные библиотеки всех установленных
  браузеров, а для Firefox и WebKit их в системе нет (в `~/.cache/ms-playwright` лежат все три). На Chromium и
  результат тестов это не влияет; убрать — доставить библиотеки всех браузеров `-PplaywrightArgs="install --with-deps"`
  (sudo).

## Тесты

- Лежат в `src/test/java/io/student/rangiffler/test`: `auth` (`LoginTest`, `LoginNegativeTest`, `RegistrationTest`)
  и `profile` (`ProfileTest`), все с `@Tag("deep")` — фильтрация по тегам в Gradle не настроена. Playwright
  подключается через `@UsePlaywright` (`com.microsoft.playwright.junit`), он инжектит параметр `Page`.
- Параллельный запуск выключен — `src/test/resources/junit-platform.properties`
  (`junit.jupiter.execution.parallel.enabled=false`); при включении режим `concurrent` задан и для классов, и для
  методов, стратегия `fixed` с parallelism 3.

## Фикстуры и уборка БД

- Параметр `@User TestUser` (→ `UserExtension`) заставляет `UserFixture` через JDBC создать случайного пользователя
  в обеих схемах — `rangiffler-auth` (`user` + `authority`, пароль кодируется тем же делегирующим энкодером, что и
  сервис) и `rangiffler-api` (`user` со страной `ru`). JDBC — Spring `JdbcClient` поверх HikariCP (`data/db/Databases`,
  `Jdbc`); SQL-шаблоны лежат в `src/test/resources/sql/{auth,api}`.
- Уборка происходит через Store: `UserExtension` кладёт `UserFixture` в `Store` и только затем вызывает `create()`.
  JUnit 6 при закрытии Store сам вызывает `close()` у значений-`AutoCloseable` (параметр
  `junit.jupiter.extensions.store.close.autocloseable.enabled` по умолчанию включён, в `junit-platform.properties`
  не отключён) — `UserFixture.close()` удаляет строки в обеих схемах после каждого теста, в том числе упавшего.
  Поэтому: не отключать этот параметр, не забирать фикстуру из Store через `remove()` (это отменяет автозакрытие),
  класть её в Store до `create()`.
- Пользователь, созданный через UI, убирается так же: `RegistrationTest` открывает `new UserFixture(TestUser.random())`
  без `create()` в try-with-resources — фикстура только удаляет по `username`.
- Контроль после прогона: `rangiffler-auth`.`user` и `authority`, `rangiffler-api`.`user` — 0 строк (справочные
  `country` и `flyway_schema_history` тестами не трогаются). Имена тестовых пользователей — `lynx.<uuid>`
  (`RandomDataUtils.USERNAME_PREFIX`).

## Конфигурация

- `config/TestConfig` ищет значение по ключу сначала в системном свойстве `rfr.<key>`, затем в переменной окружения
  `RFR_<KEY>` (верхний регистр, `.` → `_`, например `RFR_AUTH_DB_URL`), иначе берёт значение по умолчанию. Ключи:
  `front.url` (`http://localhost:3001` — `LandingPage`, `MainPage`, `ProfilePage`), `auth.url`
  (`http://localhost:9001` — `RegisterPage` открывает `/register` на `rfr-auth`), `auth.db.url`, `api.db.url`
  (`jdbc:mysql://localhost:3306/rangiffler-{auth,api}?serverTimezone=UTC` — `Databases`), `db.username`, `db.password`
  (`root` / `secret`).
- Форматирование — `rfr-e2e/.editorconfig`: Java — отступ 2 пробела (продолжение — 4), Gradle — 4, 120 колонок, LF,
  final newline, без хвостовых пробелов.

## Отчёты

- Результаты — `build/allure-results` (Allure Java adapter; `@Step` попадают в отчёт благодаря AspectJ-ткачу в
  `-javaagent`), отчёт — `build/reports/allure-report/allureReport/index.html` (статистика — `summary.json` в корне
  отчёта, `stats`). Результаты между прогонами не чистятся: отчёт склеивает их по тестам, повторные прогоны попадают
  в `retries`.
- Тот же ткач включает и `allure-playwright` — в коде тестов он не используется: аспект `AllurePlaywrightAspect`
  (`META-INF/aop-ajc.xml` в jar'е, перехватывает `newPage`/`close` и вызовы `Page`/`Frame`/`Locator`/`Assertions`) и
  слушатель `AllurePlaywrightLifecycle` через `META-INF/services`. Поэтому под каждым `@Step` в отчёте лежат шаги
  Playwright (`Navigate to …`, `Click …`, `Expect …`), а консоль закрытых страниц попадает во вложение
  `Console messages` (есть не у каждого теста). В шаге `Fill …` виден вводимый пароль — `<redacted>` скрывает не его.
- `Screenshot`/`Page source` при падении включены (`AllurePlaywrightConfig`), но тест-кейс останавливает
  `AllureJunitPlatform` (Platform `TestExecutionListener`) в `executionFinished` — уже после `@AfterEach`, где
  `@UsePlaywright` закрыл браузер. На упавшем тесте (`page.navigate` на закрытый порт) вложений не было вовсе —
  на скриншот при падении рассчитывать нельзя.
- `allureReport` очищает свой каталог (`clean.set(true)` в `build.gradle` модуля). Без этого Allure 3 при генерации
  в непустой каталог кладёт новый отчёт в подкаталог `awesome/`, а корневой `index.html` остаётся от первой сборки —
  после упавшего прогона там был бы прежний зелёный отчёт.
- `e2eReport` — это `dependsOn 'e2e'`, а отчёт подключён финализатором:
  `project(':rfr-e2e').tasks.named('test') { finalizedBy ':rfr-e2e:allureReport' }` внутри `tasks.register('e2eReport')`.
- Финализатор висит на `:rfr-e2e:test`, а не `e2eReport.finalizedBy`: при падении тестов падает `:rfr-e2e:test`,
  задачи `e2e` и `e2eReport` не выполняются вовсе, а финализаторы запускаются только у задач, дошедших до выполнения, —
  отчёт не был бы построен. Финализатор `:rfr-e2e:test` выполняется и после `FAILED`.
- Строка с `finalizedBy` находится внутри `register`, а не на верхнем уровне: блок выполняется, только когда задача
  `e2eReport` реально запрошена (`./gradlew e2e` и `./gradlew :rfr-e2e:test --tests …` её не реализуют). Вынесенная
  наверх, она строила бы отчёт после каждого прогона, включая одиночные тесты.
- При упавших тестах `./gradlew e2eReport` завершается с ошибкой (`Execution failed for task ':rfr-e2e:test'`) —
  это ожидаемо, отчёт при этом построен.
