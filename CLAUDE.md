# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project rules

- Do not write comments or Javadoc in code, including class-level docblocks. This overrides any global rule that asks for them.

## What this repository is

Rangiffler: a travel-photo app used as the system under test in the QA.GURU Java Advanced (Playwright) course. The services are given; the lessons build the E2E test suite in `rfr-e2e`. Project documentation (READMEs) is in Russian, and each module has a detailed README of its own: read it before changing that module.

| Module | Role | Port |
|---|---|---|
| `rfr-auth` | Spring Authorization Server (OAuth 2.1 / OIDC), Thymeleaf login and register pages | 9001 |
| `rfr-api` | Spring for GraphQL backend, OAuth 2.0 resource server | 8081 (`/graphql`, `/graphiql`) |
| `rfr-gql-client` | React 19 + Vite + Apollo + MUI SPA (npm project, not part of the Gradle build) | 3001 |
| `rfr-e2e` | JUnit 6 + Playwright Java + Allure 3 tests (UI tests with page objects and database fixtures) | — |

Stack: Java 25 toolchain, Gradle 9.7.1 wrapper, Spring Boot 4.1.1 (Jackson 3, package `tools.jackson`), MySQL 8.4, Lombok.

## Commands

Local environment (when started separately, order matters: `rfr-api` fetches the issuer's JWKS from `rfr-auth` at startup and fails if it is not up yet):

```bash
bash localenv.sh                    # = `docker compose up -d --wait`: MySQL 8.4 on 3306, root/secret via docker-compose.yml, blocks until the healthcheck passes. Stop: docker compose down
./gradlew runAll                    # both backends at once: parallel (org.gradle.parallel=true in gradle.properties), rfr-api starts only after rfr-auth listens on 9001; Ctrl+C stops both
./gradlew :rfr-auth:bootRun         # 9001 (alone)
./gradlew :rfr-api:bootRun          # 8081 (alone; needs rfr-auth already running)
cd rfr-gql-client && npm i && npm run dev   # 3001
bash ports.sh                       # kill -9 whatever listens on 9001, 8081, 3001
```

Build and tests:

```bash
./gradlew build                                  # all Gradle modules
./gradlew e2e                                    # all E2E tests (= :rfr-e2e:test); re-runs every time, -Drfr.* passes through; no --tests here, use :rfr-e2e:test --tests for a subset
./gradlew :rfr-api:generateJava                  # regenerate GraphQL model from the schema (runs on compile anyway)
./gradlew :rfr-e2e:test                          # E2E tests (needs the whole stack running)
./gradlew :rfr-e2e:test --tests 'io.student.rangiffler.test.auth.LoginTest'      # one class
./gradlew :rfr-e2e:test --tests '*LoginTest.letsExistingUserSignIn'          # one method
./gradlew :rfr-e2e:allureReport                  # or allureServe
```

Frontend (`rfr-gql-client`): `npm run build` (tsc + vite), `npm run lint` (ESLint, `--max-warnings 0`).

There are no unit tests in `rfr-api` or `rfr-auth`.

## Architecture

### Authentication flow across services

1. The SPA runs Authorization Code + PKCE against `rfr-auth` as the public client `client` (no secret, consent required). The redirect URI `http://localhost:3001/authorized` is fixed in `rfr-auth/src/main/resources/application.yaml`, so the front must stay on port 3001.
2. `AccessTokenCustomizer` in `rfr-auth` adds `aud=rangiffler-api` and an `authorities` claim to the access token.
3. The SPA keeps tokens in `localStorage` and sends only the access token to `rfr-api` as `Authorization: Bearer`. No refresh token is issued; on 401 the client clears the session.
4. `rfr-api` (`RangifflerApiConfiguration`) validates the JWT against issuer `http://localhost:9001` and audience `rangiffler-api`, maps the `authorities` claim to authorities without a prefix, and enforces access with `@PreAuthorize("hasAuthority('read'|'write')")` on controllers (users get both from the `authority` table in `rfr-auth`). `POST /graphql` itself is `permitAll` at the HTTP layer.
5. Logout revokes the access token via `/oauth2/revoke` (custom public-client revocation provider in `rfr-auth`) and then calls OIDC `/connect/logout`.

There is no user sync between services: `rfr-api` creates its own user profile on the first `Query.user` for the JWT subject.

### `rfr-api` GraphQL

- The schema `src/main/resources/graphql/query.graphqls` is the source of truth. DGS codegen generates Java types into `io.student.rangiffler.model.*` (`build/generated/sources/dgs-codegen`); never hand-write these classes. `UserConnection`/`PhotoConnection` map to Spring Data `Page<...>`, scalar `Date` to `LocalDate`.
- Controllers use Spring for GraphQL annotations (`@QueryMapping`, `@SchemaMapping`, `@MutationMapping`) over `service/api` interfaces with `service/impl` implementations.
- `GraphQlExceptionResolver` turns `ResourceNotFoundException` / `FriendshipActionException` into GraphQL errors with `classification` `NOT_FOUND` / `BAD_REQUEST`; the front shows those messages to the user.
- Real (MySQL-backed): users, countries, people search, friendship. Mock (`FeedMockQueryController`, `PhotoMockMutationController`, `FeedMockData` reading `resources/mock/*.json`): feed, photos, likes, statistics. Mock mutations return a plausible object but persist nothing, and `photo`/`like`/`statistic` tables exist in the migration but are unused. A successful UI action on photos therefore proves nothing about persistence.

### Data

Each service owns its own MySQL schema (`rangiffler-auth`, `rangiffler-api`), created on connect (`createDatabaseIfNotExist=true`) and migrated by Flyway from `db/migration/<schema>`. Hibernate `ddl-auto` is `none`: schema changes go through a new Flyway migration.

### `rfr-gql-client`

Every GraphQL operation lives in its own hook in `src/hooks` with a stable `operationName` (`GetFeed`, `FriendshipAction`, `CreatePhoto`, …); tests rely on these names to intercept requests. Apollo normalizes by `id` and the mutation response updates the cache immediately, so verify persistence with an independent read.

### `rfr-e2e`

Tests live under `src/test/java/io/student/rangiffler/test`. The AspectJ weaver is attached as a `-javaagent` for Allure steps. JUnit parallel execution is configured in `src/test/resources/junit-platform.properties` (currently disabled; fixed parallelism 3 when enabled).
