# AGENTS.md

This file provides guidance to Codex (Codex.ai/code) when working with code in this repository.

## Project status

**Pre-release.** The Android app has no released versions or users yet. The [Domain and Data modularization plan](DATA_DOMAIN_MODULARIZATION.md) defines the next storage baseline. During that refactor, start each module-owned Room database at version 1 and retire the old local migrations. Use a clean test installation. Existing test sessions, notification history and preferences may be lost at this boundary. Do not clear storage on normal startup. This decision covers Android storage only. Revisit upgrade compatibility before the first release.

Each Data module owns its local storage. Keep its databases, DAOs and entities internal. Use typed columns and related tables for structured data, and typed DataStore keys for small preferences. Do not persist objects or collections as JSON in local caches, Room or DataStore. Network JSON and document publishing formats remain supported. Use a clean test installation when switching across the storage boundary in either direction.

**Wandering Table** — a tabletop board game club app. The core layer, the auth flow (sign up / log in / password reset) and the main feature are implemented. After login the app opens `MainShellScreen` (`:feature:main`), which hosts the Home / Games / Profile tabs plus the Create sheet; the temporary Welcome screen is gone. Nine screens follow the design: Home, Games, Game Detail, Create Request, News Detail, Notifications, Notification Settings, Profile and the Create sheet. Two more have no mockup and exist because the Create sheet needs destinations: Create News (`POST /notes`) and Create Game (`POST /games` — without it a fresh club has an empty catalogue and no request can be posted at all).

Not built: tournaments, championships and leagues. The server supports them in full (`/events/tournaments`), but the design has no screens for them, so `:feature:main` filters the schedule down to `REGULAR_GAME`.

The remaining feature set can be inferred from the design mockups in `specs/` (`Wandering Table App Design.html` and `Wandering Table UI Kit.html`, bundled Figma-style exports — large single-file HTML, not meant to be edited by hand). They describe a club app for finding opponents and hosting board game sessions: sign up / log in, browse a game library (e.g. Chess, Azul, Wingspan, Settlers of Catan, Terraforming Mars), post/browse "Find an Opponent" requests with skill level and location, host/join games, club news and announcements, notifications, and a user profile with stats (wins, skill level).

When implementing new features, treat the design HTML files as the source of truth for screen names, copy, and flows, but do not attempt to parse or programmatically extract from them beyond visual/text reference.

The backend contract lives outside this repo, at `C:\Users\gohms\Desktop\wanderingtable\ANDROID_CLIENT_API.md` (reachable through the shortcut in `specs/`). Read it before adding any endpoint — several design elements have no server field behind them; the ones that matter are listed under "Design vs. API" below.

## Memory Tools (MCP)

- Always prioritize `codebase-memory` tools (`trace_call_path`, `query_graph`, `get_architecture`) over global text search (`grep`).
- Use the knowledge graph to understand structural relations, call hierarchies, and architecture before modifying files. This saves context tokens.
- After major changes (changes caused by the /plan-mode command) you can update AGENTS.md.

## Build system

- Gradle (Kotlin DSL), Android Gradle Plugin 9.3.1, Kotlin 2.3.21, convention plugins in `build-logic/` (`wanderingtable.android.application`, `.android.library`, `.compose`, `.domain.module`, `.hilt`).
- Use the module map below. Run `checkModuleBoundaries` to validate project edges and feature classpaths.
- `compileSdk`/`targetSdk` 37 (compile minor 1), `minSdk` 29.
- UI toolkit: Jetpack Compose (Material 3), via the `androidx.compose.bom` (2026.06.01) and the `org.jetbrains.kotlin.plugin.compose` plugin — no XML layouts.
- DI: Dagger Hilt (KSP) via the `wanderingtable.hilt` convention plugin.
- **Built-in Kotlin is opted out** (`android.builtInKotlin=false` + `android.newDsl=false` in `gradle.properties`): AGP 9's built-in Kotlin silently disables KGP compiler plugins, and the project needs `kotlin-parcelize`. The conventions apply classic `org.jetbrains.kotlin.android`.
- Dependency versions are centralized in `gradle/libs.versions.toml` (version catalog); add new dependencies there rather than hardcoding versions in `app/build.gradle.kts`.
- Note (Windows, this machine): `gradlew.bat` fails under the system Java 15; run Gradle as `java -jar gradle\wrapper\gradle-wrapper.jar -p <repo-root> <task>`.

## Common commands

Run from the repo root using the Gradle wrapper (`gradlew.bat` on Windows, `./gradlew` in POSIX shells):

```
gradlew assembleDebug              # Build debug APK
gradlew installDebug                # Build and install debug APK on a connected device/emulator
gradlew test                        # Run local unit tests (JVM, app/src/test)
gradlew testDebugUnitTest --tests "ru.gohasoft.wanderingtable.ExampleUnitTest"   # Run a single unit test class
gradlew connectedAndroidTest        # Run instrumented tests on a connected device/emulator (app/src/androidTest)
gradlew lint                        # Run Android Lint
```

There are currently no linters/formatters configured beyond Android Lint and `kotlin.code.style=official` (set in `gradle.properties`).

## Localization

- User-facing strings must be localized in both English and Russian. Keep the English source strings in each module's `src/main/res/values/strings.xml` and add matching Russian translations in `src/main/res/values-ru/strings.xml`.
- Keep the resource names and format placeholders (such as `%1$s` and `%1$d`) identical between locales. When adding or changing a string, update both locale files in the same change.
- Do not hardcode user-facing text in Kotlin or Compose; use string resources. English is the fallback locale when a translation is unavailable, so Russian resource files should cover every key from the module's English file.

## Kotlin file organization

- Put each top-level type in its own file named after the type (for example, `DeepLinkManager.kt`). This applies to classes, interfaces, enums, objects, annotations, type aliases, and their data, sealed, value, and functional variants, including in tests.
- Apply this rule to new code immediately. When working on an existing file that declares several top-level types, split them into separate files as part of that task. Preserve behavior and update references as needed. Leave unrelated files alone and avoid a repository-wide cleanup.

## Module boundaries

Use the android-domain-layer, android-data-layer and android-module-structure skills together. Business contracts belong in :domain:auth, :domain:user, :domain:game (including events and tables), :domain:news, :domain:notification and :domain:remote-ui. Auth exports user. Notification and remote-ui export :core:deeplink. Keep :core:domain for Result, its helpers and shared exceptions. Only :app includes Data implementations. Each owner keeps its own storage and exports Room schemas under schemas/. See [verification and clean install](MODULARIZATION_REPORT.md).

## Architecture notes

- Entry point: `WanderingTableApp` (`@HiltAndroidApp`) → `MainActivity` (`@AndroidEntryPoint`), which injects `Navigation3Router` and renders `NavigationHost(router, startScreen)` inside `WanderingTableTheme` (theme lives in `:core:uikit`).
- `:core:domain` is pure Kotlin. It contains Result, flow helpers and common exceptions. Each subject owns its models and repository interfaces.
- `:core:data` — pure Kotlin: `ResultFlow` (offlineOnly/onlineOnly/offlineFirst, repositories only) and `withErrorHandling` (data sources: maps framework exceptions to `AppException` by HTTP status). No Android/OkHttp here. `offlineFirst` is deliberately **not** `inline`: inlining its `crossinline suspend` lambdas into `channelFlow` crashes the JVM back end as soon as a caller omits an optional argument and goes through the `$default` bridge.
- `:core:network` — the shared HTTP stack: `Json`, two OkHttp/Retrofit pairs behind the `@PlainClient` / `@AuthenticatedClient` qualifiers, `AuthInterceptor` (Bearer header) and `TokenAuthenticator` (serialized, single-flight refresh on 401). It never depends on a data module: `:data:auth` fulfils its `TokenProvider` / `TokenRefresher` interfaces via Hilt. New feature APIs take `@AuthenticatedClient Retrofit`; only public endpoints use `@PlainClient`. `BASE_URL` comes from the `wt.baseUrl` Gradle property (default `http://10.0.2.2:8050/`, the emulator's host alias) — a new host also needs an entry in `app/src/main/res/xml/network_security_config.xml` while the dev backend is cleartext.
- `:data:auth` — the `AuthRepository` implementation. Tokens live in a Preferences DataStore, AES/GCM-encrypted with an Android Keystore key (`KeystoreTokenCipher`); the session user snapshot is cached alongside them in the clear. Token expiry is handled reactively (401 → refresh), never by inspecting a JWT. `GET /users/me` is the only source of the signed-in user's id/name/roles. Session fields use individual keys in auth_tokens. Read current profile data and roles through UserRepository.
- Password reset is a three-screen flow inside `:feature:auth` — Forgot password → `EnterResetCodeScreen(email)` → `NewPasswordScreen(resetToken)` — over `POST /auth/forgot-password`, `/auth/verify-reset-code` and `/auth/reset-password`. A **six-digit code by email**, not a link, so there is no deep link and no manifest intent-filter. `forgot-password` answers 204 even for an unregistered address, so the code screen is reached either way and neither screen can reveal who has an account; a rejected code is spent server-side, so its message points at the resend rather than at retyping. The reset succeeds into the **login screen**, never into the app: the server revokes every refresh token of the account, and `resetPassword` deliberately leaves the local token store untouched (the reset may be for a different account than the one signed in on this device). These are the only `:feature:auth` screens that take arguments, so they use the assisted-injection pattern; the typed code goes into `SavedStateHandle`, the password fields never do.
- `:core:presentation` — MVI base (`MviViewModel<State, Event, Effect>`; screens are wired with the `MviContent` helper in `ObserveEffects.kt`, which collects effects and hands the composable `state` + an `EventHandler` receiver), navigation (Nav3 Router/Command/`NavigationHost`, package `core.presentation.navigation` — there is **no** separate `:core:navigation` module), Parcelable UI configs (`InfoScreenConfig`, `SnackbarScreenConfig`, `ButtonConfig`, `Action`) and resources (`TextResource`, `IconResource`) with error→config mappings (`AppException.infoScreenConfig` / `.snackbarConfig`).
- `:data:game` owns game.db and three repositories for the catalog, events and tables. In both game modules put the layer first, then catalog, event, table or history (for example, model/event and repository/catalog). The repositories share one LocalDataSource and one RemoteDataSource. Active schedules keep independent scope membership and tolerate an empty catalog. History pages and table windows have their own child rows. Event details stay online.
- `:data:news` owns news.db, feed order, cover URLs and the two optional document IDs. Fetch the document through RemoteUiRepository. `:data:user` owns user.db with profile, role and ordered favorite rows. Both use `:core:image` with explicit byte and pixel limits.
- `:data:notification` owns notification.db, device settings in notification_settings, registration and Android push delivery. `:data:remote-ui` owns remote-ui.db, account-aware caching, download and ETag handling. The player in `:core:remote-compose` has no persistence.
- During offline-first refresh keep cached results visible. Collect the flow for updates. Register one CacheCleaner per database through Hilt into the lazy set managed by auth. Logout clears each database independently and keeps notification settings. The encrypted session is cleared separately.
- Screens are `@Serializable` subclasses of `ComposableScreen`; navigation goes only through `Router.execute(Forward/Replace/Back/BackTo/NewRoot/ShowSnackbar(config))` from ViewModels. Details — see the `android-navigation` and `android-presentation-mvi` skills.
- `:feature:main` keeps a single back-stack entry while the user is inside the app: `MainShellScreen` owns the bottom bar, and Home / Games / Profile are plain composables inside it (each with its own `hiltViewModel`, scoped to that one `NavEntry`). Switching tabs is state, not navigation, so system back leaves the app rather than unwinding tabs. The bar's fourth slot, Create, opens a sheet instead of switching tabs. Detail screens (Game Detail, News Detail, Create Request, Create News, Notifications, Notification Settings) are real `ComposableScreen`s pushed on top.
- Club Administration (`:feature:main/clubadmin`) is the Profile row only a `CLUB_MANAGER` sees. It manages the manager's own roles — the supported way to grant yourself `GAME_CREATOR` so the catalogue can be filled — and grants roles to another member found by email. Both halves send the **full** role set, because `PATCH /users/{id}/roles` replaces rather than adds; that is why `GET /users?email=` returns the target's current roles. `CLUB_MANAGER` cannot be revoked from yourself (the server answers 409), so that switch is inert on your own account.
- The Create sheet is role-gated: each option is present only when the account holds the exact role its endpoint demands — `NEWS_CREATOR` for Post Club News, `GAME_CREATOR` for Add a Game — so no option in it can end in a 403. `CLUB_MANAGER` is deliberately **not** treated as a superset. There is no role hierarchy: the server maps one authority per stored role (`JwtAuthFilter` → `ROLE_${it.name}`), has no `RoleHierarchy` bean, and guards creation with `@PreAuthorize("hasRole('GAME_CREATOR')")` / `hasRole('NEWS_CREATOR')`. Where a manager does get extra power it is written out by hand (`NewsNoteService.delete`, `EventService`). So an account holding only `CLUB_MANAGER` gets a 403 from `POST /games` and `POST /notes` — it grants itself the specific role via `PATCH /users/{id}/roles` instead. Verified against the server sources; re-check them before loosening this. A manager who needs one of those roles grants it to themselves in Club Administration.
- PushTokenProvider and channel contracts live in `:domain:notification`. The app uses PushChannels and NotificationIntents. MainShellViewModel binds the token and Profile unbinds on logout.

## Design vs. API

Four things the mockups show have no server field behind them. Do not invent endpoints for them; the current handling is deliberate:

- **Skill level and table/location on a play.** `POST /events/regular-games` accepts only `gameId`, `title`, `description`, `startsAt`, `durationMinutes` and the participant bounds. Create Request still renders both controls (validated locally) but never sends them, and every card in the schedule reads "Any level". See `SkillLevelUi`.
- **Another member's name.** There is no user-lookup endpoint — only `GET /users/me` and `/users/{id}/stats` (which has no name). Cards say "Hosted by you" or "Hosted by a club member", and avatars for other members are `?`.
- **News category and cover image.** `/notes` stores id, title, content, createdAt and ownerId. The category badge is dropped, the cover slot renders `CoverPlaceholder`, and the byline is "by you" or "by the club".
- **A single news post.** There is no `GET /notes/{id}`; `NewsRepository.getNewsItem` reads the feed and picks the match, raising `NetworkException.NotFound` when it is gone.

Also: the design's "Member since" has no field (accounts carry no creation date) and the profile's "Level" is derived from total wins — the server ranks players only inside a league.


# Skills 

You can find all instructions about architecture in skills folder.
You have to write all updates using these skills.
The skills will be updated as the application grows.
