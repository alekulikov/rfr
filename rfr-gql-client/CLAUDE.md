# rfr-gql-client

SPA Rangiffler на React 19 + Vite 8 + Apollo Client 4 + MUI 9, порт 3001: карта путешествий, лента фотографий, люди и дружба, профиль. Вход — через `rfr-auth` (Authorization Code + PKCE), данные — из `rfr-api` по GraphQL. Подробная справка: `README.md` в этом каталоге. Правила и команды всего репозитория: `../CLAUDE.md`.

## Команды

Запускаются внутри `rfr-gql-client`; это npm-проект, он не входит в сборку Gradle. `rfr-auth` (9001) и `rfr-api` (8081) должны быть запущены.

```bash
npm ci                 # установить из package-lock.json (подходит и npm install)
npm run dev            # dev-сервер на http://localhost:3001
npm run build          # tsc && vite build -> dist/ (в .gitignore)
npm run lint           # eslint, flat config, --max-warnings 0
npm run preview        # раздать dist/
```

- Node `^20.19.0 || >=22.12.0` (`engines` Vite 8; Vite 8 собирает Rolldown).
- На текущем дереве и `build`, и `lint` зелёные — так и должно оставаться. `tsc` запускается с `strict`, `noUnusedLocals`, `noUnusedParameters`: один неиспользуемый импорт или переменная ломает `npm run build`. `--max-warnings 0` делает каждое предупреждение ESLint фатальным (`react-refresh/only-export-components` настроен как `warn`).
- После каждого изменения `*.ts`/`*.tsx` в этом каталоге через `Edit`/`Write` хук `../.claude/hooks/typecheck-ts.sh` выполняет `npx tsc --noEmit`: его молчаливый успех означает, что типы в порядке, а при ошибке текст ошибок дописывается к результату правки. Вручную `tsc` и `npm run build` для проверки запускать не нужно.
- Сборка предупреждает об одном chunk’е больше 500 кБ (~1.1 МБ JS) — это предупреждение, а не ошибка.
- Тестового раннера в модуле нет; UI-тесты живут в `rfr-e2e`. Prettier и EditorConfig тоже нет, поэтому стиль меняется от файла к файлу (разные кавычки и точки с запятой, отступ 4 пробела) — подстраивайтесь под редактируемый файл, а не переформатируйте его.

## Конфигурация

- Переменные окружения попадают из `.env` через `import.meta.env` (`VITE_*`, значения описаны в `README.md`): `VITE_AUTH_URL` (`http://localhost:9001`), `VITE_API_URL` (`http://localhost:8081`), `VITE_FRONT_HOST`, `VITE_FRONT_URL` (`http://localhost:3001`), `VITE_CLIENT_ID` (`client`). `vite.config.ts` загружает env и привязывает dev-сервер к `VITE_FRONT_HOST:3001`.
- Порт 3001 фиксирован: `VITE_FRONT_URL/authorized` — это redirect URI, зарегистрированный у OAuth-клиента в `rfr-auth`. Dev-прокси нет — SPA ходит к обоим бэкендам кросс-origin, поэтому их CORS должен включать `http://localhost:3001`.
- `import.meta.env.DEV` включает логирование GraphQL- и сетевых ошибок в консоль в `apolloClient.ts`.

## Структура

| Путь | Содержимое |
|---|---|
| `src/api/apolloClient.ts` | единственный `ApolloClient`: цепочка линков `ErrorLink → SetContextLink (Bearer) → HttpLink(${VITE_API_URL}/graphql)`; кэш с `Feed: { merge: true }` |
| `src/api/authClient.ts` | обёртки `fetch` для `POST /oauth2/token` (`credentials: "include"`) и `POST /oauth2/revoke`; не-2xx ответ бросает типовой `Error` |
| `src/api/authUtils.ts` | PKCE на `crypto-js` (случайный 32-байтный verifier, challenge S256), ссылки authorize / register / logout, хелперы токенов, `clearSession` |
| `src/api/graphqlError.ts` | `errorMessage(error, fallback)`, `isUnauthorized(error)` |
| `src/hooks/` | по хуку на каждую GraphQL-операцию, каждая — именованная операция в шаблоне `gql` |
| `src/pages/` | `LandingPage`, `Redirect`, `Authorized`, `Logout`, `MyTravelsPage`, `PeoplePage`, `ProfilePage` — по папке на страницу, `index.tsx`, именованный экспорт |
| `src/components/` | та же конвенция (`PascalCase/index.tsx`, именованный экспорт); `AppContent` содержит маршруты, `PrivateRoute` — оболочку аутентифицированной части |
| `src/context/` | `SessionContext`, `CountriesContext`, `DialogContext` (диалог создания/редактирования фото), `SnackBarContext`; хуки `useCountries` / `useDialog` / `useSnackBar` вне своего провайдера бросают исключение |
| `src/types/` | написанные вручную TS-отражения схемы GraphQL |
| `src/theme.tsx` | тема MUI с `cssVariables` и `colorSchemes` light/dark |
| `src/components/PhotoModal/index.tsx` | мёртвый код — его никто не импортирует; из этой папки используется только `formValidate.ts`, живой диалог — `context/DialogContext.tsx` |

## Маршруты и сессия

| Маршрут | Поведение |
|---|---|
| `/` | `LandingPage`: выполняет `GetUser`; пока грузится — `Loader`; при наличии данных редирект на `/my-travels`; иначе Login (генерирует PKCE и уводит на `rfr-auth`, как и `/redirect`) и ссылка Register на `rfr-auth/register?theme=…` |
| `/redirect` | `initLocalStorageAndRedirectToAuth()` → `/oauth2/authorize?response_type=code&client_id=…&scope=openid&redirect_uri=…/authorized&code_challenge=…&code_challenge_method=S256&theme=…` |
| `/authorized` | OAuth callback: `code` + сохранённый `codeVerifier` → `POST /oauth2/token` → `saveTokens(access_token, id_token)` → через 500 мс на `/`; без `code` или verifier — сразу на `/` |
| `/logout` | точка возврата после logout: `clearSession()` → `/` |
| `/my-travels`, `/people`, `/profile` | обёрнуты в `PrivateRoute` |

- `PrivateRoute` выполняет `GetUser` — именно этот вызов создаёт профиль в API при первом входе. Загрузка → `Loader`; `UNAUTHORIZED` / `FORBIDDEN` (классификация GraphQL или HTTP 401, см. `isUnauthorized`) → `<Navigate to="/">`; любая другая ошибка → `QueryErrorAlert` с Retry. При наличии данных вкладывает `SessionContext` (`user`, `updateUser` = refetch) → `CountriesProvider` (`GetCountries`) → `DialogProvider`, затем `MenuAppBar` + `Sidebar` / `Drawer` + `<Outlet/>`.
- Logout (`MenuAppBar`): `POST /oauth2/revoke` для access token (неудача только логируется) → `apiClient.clearStore()` → `/connect/logout?id_token_hint=<id_token>&post_logout_redirect_uri=<VITE_FRONT_URL>/logout&theme=…`; без `id_token` чистит хранилище и сразу идёт на `/`.
- HTTP 401 от `rfr-api` (`ErrorLink`): `clearSession()` + `window.location.replace("/")`. Refresh token нет; пользователь входит заново (пока жива сессия `rfr-auth` — без пароля). Время жизни токенов — забота `rfr-auth` (`../rfr-auth/CLAUDE.md`).
- Ключи localStorage: `access_token`, `id_token`, `codeVerifier`, `codeChallenge`, `mui-mode` (`light` / `dark` / `system`), `rangiffler-map-collapsed`. `clearSession()` удаляет только первые четыре.

## Слой GraphQL

- Apollo Client 4: React-хуки импортируются из `@apollo/client/react` (`useQuery`, `useMutation`, `useApolloClient`, `ApolloProvider`); `gql` и классы ошибок (`CombinedGraphQLErrors`, `ServerError`, `ErrorLike`) — из `@apollo/client`.
- Хуки и имена операций (имена сохранять — это естественная точка для перехвата запросов в тестах, хотя сегодня `rfr-e2e` их по имени не перехватывает):

| Хук | Операция | Примечания |
|---|---|---|
| `useGetUser` | `GetUser` | также выполняется в `LandingPage` и `PrivateRoute` |
| `useGetCountries` | `GetCountries` | через `CountriesProvider` |
| `useGetFeed` | `GetFeed` | переменные `withFriends`, `page`, `size` (`FEED_PAGE_SIZE = 12`), `country`; `fetchPolicy: "cache-and-network"`; `fetchMore` дописывает edges для бесконечной прокрутки; возвращает флаги `initialLoading` / `refreshing` / `loadingMore` |
| `useQueryPeople` | `GetPeople` | `page`, `size` 10, `searchQuery` (`""`, если пусто) |
| `useGetFriends` / `useGetInvitations` / `useGetOutcomeInvitations` | `GetFriends` / `GetInvitations` / `GetOutcomeInvitations` | та же форма, что у `GetPeople`; читают `user.friends` / `incomeInvitations` / `outcomeInvitations` |
| `useUpdateUser` | `UpdateUser` | без refetch: `User` нормализуется по `id`, ответ обновляет шапку и профиль через кэш |
| `useUpdateFriendshipStatus` | `FriendshipAction` | перечитывает четыре people-запроса, `awaitRefetchQueries`, в том числе после ошибки |
| `useCreatePhoto` / `useUpdatePhoto` / `useDeletePhoto` | `CreatePhoto` / `UpdatePhoto` / `DeletePhoto` | перечитывают `GetFeed` |
| `useLikePhoto` | `LikePhoto` | без refetch; полагается на нормализацию `Photo` по `id` |

- Мутации получают `{ onError, onCompleted }` от вызывающего кода, и вызывающий код показывает snackbar. `useCreatePhoto` дополнительно нужен `withFriends`, чтобы перечитать нужную ленту.
- `src/types/*.ts` поддерживаются вручную по `rfr-api/src/main/resources/graphql/query.graphqls` (codegen нет). Известное расхождение: `User.friendStatus` не включает `"NOT_FRIEND"`. `Connection<T>` — это `edges[].node` + `pageInfo { hasPreviousPage, hasNextPage }`.
- Кэш: у `User` и `Photo` есть `id`, они нормализуются; у `Feed`, `Country`, `Stat`, `Likes` — нет, и `Feed` полагается на `merge: true`. Успешная мутация сразу перерисовывает карточку — это не доказательство сохранения; проверяйте независимым чтением (refetch или перезагрузка). Фото, лайки и лента на бэкенде — mock (`../rfr-api/CLAUDE.md`).
- Ошибки: `errorMessage(error, fallback)` возвращает серверный `message` только при `extensions.classification` `BAD_REQUEST` или `NOT_FOUND`; всё остальное (`INTERNAL_ERROR`, сеть) даёт fallback, так что пользователь никогда не видит внутренних деталей. Серверные сообщения перечислены в `../rfr-api/CLAUDE.md`.

## Страницы и контракт UI

- **`/my-travels`** (`MyTravelsPage`): состояние — это `withFriends` (переключатель `aria-label="Travels filter"`, "Only my travels" / "With friends") и `countryFilter` (`WorldMap`, построенная по `Feed.stat`: клик по стране фильтрует, повторный клик сбрасывает; поповер `VisitedCountries` с "Clear country filters"; `Chip` с `aria-label="Country filter: <name>"`, чей значок удаления имеет `aria-label="Reset country filter"`). `PhotoContainer` рисует карточки `PhotoCard` 4:3 со скелетонами, `loadMore` через `IntersectionObserver` и пустые состояния "No travels yet" / "No photos from <country>". `PhotoCard`: флаг + страна, описание, кнопка лайка `aria-label="like"`, а для `isOwner` — меню `aria-label="Photo actions"` с Edit / Delete. `AddPhotoFab` (`aria-label="Add photo"`, при прокрутке сжимается в круг) открывает диалог "Add photo"; Edit открывает "Edit photo". Карточка карты помнит своё состояние в `rangiffler-map-collapsed`.
- **`/people`** (`PeoplePage`): заголовок "People", `Tabs` с `aria-label="People tabs"` — Friends, All People, Outcome invitations, Income invitations — каждая вкладка `PeopleTable` (колонки Avatar, Username, Name, Surname, Location, Actions; ниже брейкпоинта `md` — компактные карточки). Поиск в тулбаре с placeholder "Search people" (`aria-label="search people"`). `ActionButtons` соответствуют ADD / ACCEPT / REJECT / DELETE.
- **`/profile`** (`ProfileForm`): `firstname` ("First Name", ≤ 50), `surname` ("Surname", ≤ 100), `username` (недоступен для правки), select `location` (по умолчанию `ru`), загрузка аватара, чей file input подписан "Update avatar"; кнопки Reset / Save.
- **Диалог фото** (`DialogContext`): загрузка изображения (file input `id="image__input"`, `accept="image/*"`, кнопка "Upload new image"), `Select` страны (`id="country"`, по умолчанию `ru`), описание ("About this photo", multiline, ≤ 255); кнопки Save / Close. Валидация живёт в `formValidate.ts` рядом с каждой формой: поля — это `{ value, error, errorMessage }`, `formValidate` возвращает копию с ошибками, `formHasErrors` разрешает отправку. Сообщения: "Please upload an image", "You have to select country", "Description length has to be not longer that 255 symbols", "First name length has to be not longer that 50 symbols", "Surname length has to be not longer that 100 symbols".
- **Snackbar** (`SnackBarContext`): MUI `Alert` в `Snackbar` справа снизу, `autoHideDuration` 3 с, роль `alert`. Тексты успеха: "New post created", "Post updated", "Post deleted", "Post was succesfully liked" (опечатка в оригинале), "Your profile is successfully updated", "Invitation sent", "Invitation accepted", "Invitation declined", "Friend deleted", "Invitation cancelled". При ошибке показывается серверное сообщение для `BAD_REQUEST` / `NOT_FOUND`, иначе fallback: "Can not create new post", "Can not update post", "Can not delete post", "Post was not liked", "Can not update user", "Can not send invitation", "Can not accept invitation", "Can not decline invitation", "Can not delete friend", "Can not cancel invitation".
- **Тема**: CSS-переменные MUI 9, `useColorScheme()`; `index.html` добавляет класс `light` / `dark` из `mui-mode` до монтирования React (без мигания), `ThemeProvider` стартует в `light`; переключение — в `MenuAppBar` ("Toggle dark mode"), а `authUtils.currentTheme()` передаёт выбранную тему в каждую ссылку на `rfr-auth` как `?theme=`. Стили — смесь `sx` и `styles.css` у отдельных компонентов; шрифты — из `@fontsource/roboto`.

## Контракт с `rfr-e2e`

- `rfr-e2e` управляет этой SPA через Playwright и ищет элементы по роли + доступному имени, метке, placeholder и тексту; `data-testid` нигде не используется, и GraphQL-запросы по имени операции сегодня не перехватываются. Правила Page Object — в `.claude/skills/rfr-page-object/SKILL.md`.
- Поэтому доступные имена — это тестовый контракт: каждый `aria-label` (`Logout`, `Profile`, `Toggle dark mode`, `open drawer`, `Add photo`, `like`, `Photo actions`, `People tabs`, `Travels filter`, `Reset country filter`, `Clear country filters`, `Rangiffler logo`), тексты кнопок и вкладок, метки полей, placeholder’ы, заголовки и тексты snackbar выше. Переименовать или убрать что-то из этого — ломающее изменение для набора тестов: обновляйте Page Object в том же изменении, а новым интерактивным элементам давайте доступное имя, а не test id.
- Snackbar — единственная точка синхронизации после сохранения (Page Object не могут ждать сеть): они проверяют текст успеха сразу после действия, а через 3 с он исчезает.
- Доступное имя опций MUI `Select` складывается из `alt` флага и подписи ("France France"), поэтому Page Object находят опцию по картинке флага.
