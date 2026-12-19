# rfr-api

Бэкенд Rangiffler на Spring for GraphQL, порт 8081 (`POST /graphql`, GraphiQL на `/graphiql`), работает как OAuth 2.0 resource server для токенов, которые выдаёт `rfr-auth`. Подробная справка: `README.md` в этом каталоге. Правила и команды всего репозитория: `../CLAUDE.md`.

## Команды

Запускаются из корня репозитория. Предусловия — MySQL (`bash localenv.sh`) и работающий `rfr-auth`: JWKS эмитента резолвятся при старте, поэтому без `rfr-auth` приложение не запустится.

```bash
./gradlew :rfr-api:bootRun          # 8081 (./gradlew runAll запускает оба бэкенда в нужном порядке)
./gradlew :rfr-api:build            # компиляция, по пути выполняется generateJava
./gradlew :rfr-api:generateJava     # перегенерировать io.student.rangiffler.model.* из схемы
./gradlew :rfr-api:compileTestJava  # это запускает PostToolUse-хук после каждого изменения Java (../.claude/hooks/compile-java.sh)
```

Тестов в модуле нет. Изменения проверяйте через `curl` к `/graphql` (Bearer access token = `access_token` в `localStorage` SPA) или через `rfr-e2e`. GraphiQL включён, но `GET /graphiql` попадает под `anyRequest().authenticated()` — из браузера без токена будет 401.

## Структура

| Пакет | Содержимое |
|---|---|
| `config/RangifflerApiConfiguration` | единственная `SecurityFilterChain`: CSRF выключен, `POST /graphql` — `permitAll`, остальное требует аутентификации; конвертер JWT превращает claim `authorities` в authorities без префикса; регистрирует скаляр `Date` (`ExtendedScalars.Date`) |
| `config/GraphQlExceptionResolver` | `ResourceNotFoundException` → `NOT_FOUND`; `FriendshipActionException`, `IllegalArgumentException` → `BAD_REQUEST`; остальное отдается стандартной обработке Spring for GraphQL (`INTERNAL_ERROR`) |
| `controller/` | `@QueryMapping` / `@MutationMapping` / `@SchemaMapping` над интерфейсами `service/api`. На query-контроллерах `@PreAuthorize("hasAuthority('read')")` уровня класса, на mutation-контроллерах — `hasAuthority('write')` |
| `service/impl` | `UserServiceImpl`, `CountryServiceImpl` — граница транзакций модуля |
| `service/mock/FeedMockData` | разбирает `resources/mock/query_feed*.json` (Jackson 3, пакет `tools.jackson`) в сгенерированные `Photo` / `Stat`; перечитывает файл при каждом вызове |
| `data/entity`, `data/projection`, `data/repository` | JPA-сущности, record `UserWithStatus` (цель конструкторных выражений JPQL), репозитории Spring Data |
| `service/cors/CorsCustomizer` | CORS только для `rangiffler-front.base-uri`, с credentials |
| `util/` | `BytesAsString` / `StringAsBytes` — BLOB ↔ data URL |
| `resources/graphql/query.graphqls` | схема; источник истины для codegen |

## Сгенерированная GraphQL-модель

- DGS codegen (`com.netflix.dgs.codegen` 8.7.0) при каждой компиляции перегенерирует `io.student.rangiffler.model.types.*` и `model.DgsConstants`. Реальный путь вывода — `build/generated/sources/dgs-codegen/generated/sources/dgs-codegen/` (плагин дописывает свой сегмент к `generatedSourcesDir`). Эти классы никогда не править и не писать вручную — меняйте схему и перекомпилируйте.
- Сгенерированные типы — изменяемые POJO: конструкторы без аргументов и со всеми аргументами, геттеры **и сеттеры**, плюс `newBuilder()`. Для новых объектов предпочтительны билдеры; `PhotoMockMutationController` использует сеттеры, чтобы добавить лайк на месте.
- `typeMapping` в `build.gradle`: `UserConnection` / `PhotoConnection` → `org.springframework.data.domain.Page<User|Photo>` (резолверы возвращают `Page`, `pageInfo` выводится из него), `Date` → `java.time.LocalDate`.
- `User.friends`, `incomeInvitations`, `outcomeInvitations`, `Feed.photos`, `Feed.stat`, `Photo.likes` обслуживаются методами `@SchemaMapping`, а не сгенерированными сеттерами.

## Реальное и mock

| Поддерживается MySQL (`rangiffler-api`) | Mock — ничего не сохраняется |
|---|---|
| `Query.user` (при первом вызове создаёт профиль со страной `ru`), `Query.users`, `User.friends` / `incomeInvitations` / `outcomeInvitations`, `Mutation.user`, `Query.countries` | `Query.feed` (`Feed.photos`, `Feed.stat`), `Mutation.photo`, `Mutation.deletePhoto` |

Поведение mock, важное для тестов: один и тот же JSON для любого пользователя (`withFriends=false` → 4 фото, `true` → 7); `Feed.photos(country:)` фильтрует по **захардкоженному соответствию «страна → id фото»** в `FeedMockData.mockPhotoIdsByCountry` (`nl`, `fr`, `ru`, `us`, `cz`, `de`, `th`; любой другой код → пустой список); `Feed.stat` игнорирует фильтр, а его страна содержит только `code`; `deletePhoto` всегда возвращает `true`; `photo` с `like` правит свежую копию в памяти, потерянную при следующем чтении; `photo` без `like` требует `country` и (для нового фото) `src` и всегда отвечает `isOwner: true`. Успешное действие над фото в UI ничего не доказывает о сохранении.

Таблицы `photo`, `like`, `photo_like`, `statistic` существуют в `V1__schema_init.sql`, но у них нет сущностей и репозиториев — их реализация и есть дипломная задача. Следуйте существующему шаблону: сущность → репозиторий → `service/api` + `service/impl` → заменить mock-контроллер.

## Правила работы с данными

- `ddl-auto: none`. Изменения схемы — новая миграция `db/migration/rangiffler-api/V2__*.sql`; `V1` никогда не править.
- `user` — зарезервированное слово: сущности используют `@Table(name = "\"user\"")`; в нативном SQL заключайте в кавычки.
- ID — это `UUID`, хранящийся как `BINARY(16)` (`GenerationType.AUTO`). Аватары и флаги — `LONGBLOB` с data URL — конвертируйте через `BytesAsString` / `StringAsBytes`.
- Каждый запрос списка людей — конструкторное выражение JPQL в `UserRepository`, заполняющее `UserWithStatus(..., friendshipStatus, isRequester)`; `UserServiceImpl.calculateFriendStatus` превращает его в `FriendStatus` (`ACCEPTED` → `FRIEND`, `PENDING` → `INVITATION_SENT`, если я инициатор, иначе `INVITATION_RECEIVED`, нет строки → `NOT_FRIEND`). Поиск — регистронезависимый `like %searchQuery%` по username, firstname и last name; сортировка всегда `username asc`.
- `FriendshipEntity` — одна строка на пару (`requester`, `addressee`, `PENDING | ACCEPTED`, `@Version`), защищена уникальным индексом по `(least(requester_id, addressee_id), greatest(...))` и `check (requester_id <> addressee_id)`. Переходы описаны в сущности (`request`, `accept`, `assertCanDecline`) и в `addFriend` / `acceptInvitation` / `declineInvitation` / `removeFriend`; `OptimisticLockingFailureException` и `DataIntegrityViolationException` превращаются в `FriendshipActionException`, так что гонки отдаются как `BAD_REQUEST`, а не 500.
- Пагинация по умолчанию: `users`, `friends`, `*Invitations` — страница 0, размер 10; `Feed.photos` — страница 0, размер 12. Отрицательная страница или `size=0` → `IllegalArgumentException` → `BAD_REQUEST`.
- Неиспользуемый код, который можно удалять, когда трогаете эту область: `util/GqlQueryPaginationAndSort`, `CountryRepository.findAllByNameContainsIgnoreCase` / `findByName`, `UserService.stat` (возвращает `List.of()`) / `currentUser`, трёхаргументный конструктор `ResourceNotFoundException`.

## Контракт безопасности с `rfr-auth`

- `spring.security.oauth2.resourceserver.jwt.issuer-uri: http://localhost:9001`, `audiences: rangiffler-api`. Проходят только access token; `id_token` (`aud=client`) отклоняется фильтром с 401 до попадания в GraphQL.
- Текущий пользователь = claim `sub`, читается в контроллерах через `@AuthenticationPrincipal Jwt`; клиенты никогда не передают своё имя пользователя сами.
- Отозванные токены работают до `exp` (30 мин): отзыв отслеживается только внутри `rfr-auth`.

## Ошибки

HTTP-статус остаётся 200, даже если в ответе есть `errors`; всегда смотрите `errors[].extensions.classification`. Сообщения, которые SPA показывает пользователю: `Country not found by code: xx`, `User not found by id: …`, `Invitation already sent`, `Already friends`, `There is already an incoming invitation from this user`, `No pending invitation from this user`, `Cannot perform friendship action on yourself`, `Photo country is required`, `Photo src is required`, `Photo not found by id: …`. Сегодня на эти строки не ссылаются ни `rfr-e2e`, ни `rfr-gql-client`.

## Заметки по инструментам (spring-mcp)

- GraphQL-маппинги не видны в `list_project_endpoints` (он видит только REST) — читайте контроллеры.
- Оба бэкенда имеют общий корневой пакет `io.student.rangiffler`, и `UserServiceImpl`, `UserService`, `UserRepository`, `CorsCustomizer` есть в обоих модулях с одинаковыми FQN. Передавайте `moduleName: rfr.rfr-api` там, где инструмент это принимает; у `get_bean_injection_info` параметра модуля нет, и он сначала резолвит `rfr-api` — проверяйте `filePath` в его выводе.
- Идентификатор источника данных для инструментов миграции: `rfr.rfr-api.main:dataSource`.
