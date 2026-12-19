# rfr-e2e

E2E-тесты Rangiffler на JUnit 6 + Playwright Java + Allure 3: Page Object и компоненты в `ui/page` и `ui/component`,
тестовые пользователи создаются через JDBC в обеих схемах. Собственного `README.md` у модуля нет: заметки о тестах,
фикстурах, конфигурации и форматировании — в разделе `### rfr-e2e` корневого `../CLAUDE.md`, правила Page Object —
в `../.claude/skills/rfr-page-object/SKILL.md`.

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
- Первая сборка отчёта скачивает Allure 3 и Node в `build/allure` (несколько сотен мегабайт), далее эти задачи
  UP-TO-DATE.

## Отчёты

- Результаты — `build/allure-results` (Allure Java adapter; `@Step` попадают в отчёт благодаря AspectJ-ткачу в
  `-javaagent`), отчёт — `build/reports/allure-report/allureReport/index.html`. Результаты между прогонами не
  чистятся: отчёт склеивает их по тестам, повторные прогоны попадают в `retries`.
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
- `installPlaywright` — вызов CLI Playwright (`com.microsoft.playwright.CLI`) из `testRuntimeClasspath`; по умолчанию
  `install chromium`, в CI — `-PplaywrightArgs="install --with-deps chromium"` (ставит и системные библиотеки Ubuntu
  через sudo). Без него браузеры всё равно скачиваются при первом `Playwright.create()`, но все три; в CI это отключено
  переменной `PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD`, поэтому ставится только Chromium.
