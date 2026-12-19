# rfr-auth

Spring Authorization Server (OAuth 2.1 / OIDC) Rangiffler на порту 9001: регистрация пользователей, страница логина на Thymeleaf и выпуск JWT access token, которые валидирует `rfr-api`. Подробная справка: `README.md` в этом каталоге. Правила и команды всего репозитория: `../CLAUDE.md`.

## Команды

Запускаются из корня репозитория; единственное предусловие — MySQL (`bash localenv.sh`).

```bash
./gradlew :rfr-auth:bootRun             # 9001 (./gradlew runAll запускает оба бэкенда)
./gradlew :rfr-auth:build
./gradlew :rfr-auth:compileTestJava     # это запускает PostToolUse-хук после каждого изменения Java (../.claude/hooks/compile-java.sh)
curl http://localhost:9001/.well-known/openid-configuration   # проверка живости
bash ports.sh                           # убить всё, что держит 9001 / 8081 / 3001
```

Тестов в модуле нет. Проверяйте через SPA (`http://localhost:3001`) или `rfr-e2e` (`LoginTest`, `LoginNegativeTest`, `RegistrationTest`).

## Структура

| Пакет | Содержимое |
|---|---|
| `config/RangifflerAuthServiceConfig` | две `SecurityFilterChain` (`@Order(1)` — authorization server, `@Order(2)` — приложение), RSA `JWKSource` в памяти, `JwtDecoder`, `AuthorizationServerSettings` (issuer = `rangiffler-auth.base-uri`), делегирующий `PasswordEncoder` (`{bcrypt}`) |
| `config/AccessTokenCustomizer` | добавляет `aud=[rangiffler-api]` и `authorities=[read, write]` **только в access token**; отбрасывает authorities `FACTOR_*`, которые добавляет Spring Security 7 |
| `config/PublicClientRevocationAuthenticationConverter` / `…Provider` | позволяют публичному клиенту вызвать `POST /oauth2/revoke` с одним `client_id` (RFC 7009); это `final`-классы без стереотипов Spring, подключаются вручную в конфигурации |
| `config/ThemeCookieFilter` | `?theme=light\|dark` → cookie `rangiffler-theme` на 365 дней; сервлетный фильтр с наивысшим приоритетом |
| `controller/` | `LoginController` (`GET /login`, `GET /`), `RegisterController` (`GET`/`POST /register`), `CustomErrorController` (`/error`) |
| `model/RegistrationForm` | record, привязанный к форме регистрации: Bean Validation плюс `@EqualPasswords`, `@NoWhitespace` из `validation/` |
| `service/impl` | `UserServiceImpl.registerUser`, `DatabaseUserDetailsService` |
| `service/` | `OidcClearCookiesLogoutHandler` (при OIDC logout чистит `XSRF-TOKEN`, `JSESSIONID`, затем делегирует), `GlobalExceptionHandler` (любое исключение → `error.html`), `cors/CorsCustomizer` (origins фронта **и** auth) |
| `data/` | `UserEntity` (`"user"`, EAGER `authorities`), `AuthorityEntity`, `Authority {read, write}`, `repository/UserRepository` |
| `resources/templates` | `login.html`, `register.html`, `error.html`; статика в `resources/static` |

## Цепочки фильтров безопасности

1. **Order 1 — authorization server.** `securityMatcher(endpointsMatcher)` покрывает эндпоинты фреймворка (`/oauth2/*`, `/connect/logout`, `/userinfo`, `/.well-known/*`). `anyRequest().authenticated()`; неаутентифицированный браузерный запрос (`text/html`) перенаправляется на `/login`; `invalidSessionUrl("/login")`. CORS настроен на этой цепочке. Конвертер и провайдер публичного клиента подключены только для аутентификации клиента.
2. **Order 2 — приложение.** `permitAll`: `/.well-known/**`, `/register`, `/error`, `/images/**`, `/styles/**`, `/scripts/**`, `/fonts/**`; `formLogin().loginPage("/login")` (штатная обработка `POST /login` в Spring Security, CSRF включён). Остальное требует сессии.

`GET /login` показывает страницу логина **только если** в сессии есть сохранённый запрос к `/oauth2/authorize`, у которого `redirect_uri` содержит адрес фронта; иначе — редирект на фронт. `/` делает то же для анонимных пользователей, а аутентифицированных отправляет на фронт. Начинайте вход с `/oauth2/authorize` или кнопки Login в SPA, а не напрямую с `/login`.

## OAuth-клиент и токены

Клиент описан в `application.yaml` (`spring.security.oauth2.authorizationserver.client.oidc-client`), а не в коде: публичный клиент `client` (`client-authentication-methods: none`), только `authorization_code`, `require-proof-key: true`, redirect `http://localhost:3001/authorized`, post-logout `http://localhost:3001/logout`, scopes `openid` / `profile`, согласие обязательно (для одного `openid` не показывается), TTL access token — **30m**, TTL кода авторизации — 5m, сессия — 30m (`JSESSIONID`, max-age cookie 1800 с). Refresh token не выдаётся.

- Access token: `sub` = имя пользователя, `aud` = `rangiffler-api` (свойство `rangiffler-api.audience`), `authorities` = строки пользователя в `authority`, отсортированные, без `FACTOR_*`. `rfr-api` требует `read` для query и `write` для mutation.
- `id_token`: стандартные OIDC-claims, `aud` = `client`; SPA использует его только как `id_token_hint` при logout.
- RSA-ключ генерируется при каждом старте (`jwkSource()`); авторизации и согласия хранятся в памяти. Перезапуск делает недействительными все токены и сессии.
- `POST /oauth2/revoke` инвалидирует токен только внутри `rfr-auth`; `rfr-api` валидирует JWT локально и принимает его до `exp`.

## Регистрация (`POST /register`, form-urlencoded, CSRF-токен той же сессии)

Поля `RegistrationForm`: `username`, `password`, `passwordSubmit` — не пустые, без символов `Character.isWhitespace` (U+00A0 разрешён), username 3–50 символов, password 3–12 символов, пароли равны (несовпадение отображается на `password`). Успех → HTTP 201; `register.html` скрывает форму (`th:if="${username == null}"`) и показывает "Congratulations! You've registered!" (на этот текст ссылается `RegisterPage` в `rfr-e2e`). Ошибка валидации или занятое имя (`DataIntegrityViolationException` → ``Username `x` already exists``) → HTTP 400 с той же формой и ошибками полей в `.form__error`. Каждый новый пользователь получает `read` и `write`; пароли хранятся как `{bcrypt}`.

Записи создаются только в `rangiffler-auth`. Профиль в `rangiffler-api` появляется при первом авторизованном `Query.user`; две таблицы `user` связаны только по имени пользователя.

## База данных

Схема `rangiffler-auth`, `ddl-auto: none`, единственная миграция Flyway `db/migration/rangiffler-auth/V1__schema_init.sql`: `user` (`id binary(16)`, уникальный `username` varchar(50), `password`, четыре boolean-флага; PK `(id, username)`) и `authority` (`user_id`, MySQL `enum('read','write')`). Изменения схемы — в `V2__*.sql`. `columnDefinition = "UUID default gen_random_uuid()"` на сущностях инертен — DDL никогда не генерируется.

## Шаблоны и статика

Thymeleaf; статические ресурсы кэшируются на 365 дней (`spring.web.resources.cache.cachecontrol.max-age`), а `styles.css` подключается как `styles.css?v=3` во всех трёх шаблонах — при правке стилей поднимайте `v`. Стандартная whitelabel-страница ошибок выключена; `CustomErrorController` и `GlobalExceptionHandler` обе рендерят `error.html` с `status`, `error`, `message`, `path`, `frontUri` (`NoResourceFoundException` → 404, неизвестный статус → 500). Включены `spring.mvc.log-request-details: true` и `DEBUG` для `org.springframework.web` / `security` / `oauth2`. Логгеры `LOG` в `RegisterController` и `UserServiceImpl` не используются.

## Заметки по инструментам (spring-mcp)

- `list_project_endpoints` показывает `/login`, `/`, `/register`, `/error`; эндпоинты OAuth/OIDC предоставлены фреймворком и в списке отсутствуют. `isSecured: false` из `get_endpoint_info` означает «нет безопасности на уровне аннотаций» — приведённые выше цепочки всё равно действуют.
- Оба бэкенда имеют общий корневой пакет `io.student.rangiffler`, и `UserServiceImpl`, `UserService`, `UserRepository`, `CorsCustomizer` есть в обоих модулях с одинаковыми FQN. Передавайте `moduleName: rfr.rfr-auth` там, где инструмент это принимает; у `get_bean_injection_info` параметра модуля нет, и он сначала резолвит `rfr-api` — проверяйте `filePath` в его выводе.
- `get_properties_values` резолвит вложенные YAML-ключи, если указан полный путь (например, `…client.oidc-client.token-settings.access-token-time-to-live` → `30m`). Идентификатор источника данных: `rfr.rfr-auth.main:dataSource`.
