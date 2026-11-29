# SitoNotas (Kotlin) - Agent Instructions

Native Android client of Sito Notes, offline-first. The web app is the product spec.

## Stack
- Kotlin 2.3.21, AGP 9.2.0, KSP 2.3.11, Java 17; Jetpack Compose (BOM 2026.06.00) + Material3.
- Room 2.8.4 (db `sito-notas.db`, schemas in `app/schemas/`), DataStore.
- SitoKit (`../SitoKit`, composite build): network, auth, sync-core, ui.
- minSdk 26, target 36, compile 37. Package `dev.sito8943.sitonotas`, appId `com.sito8943.notas`. One Gradle module (`app`).

## Commands
- Compile (narrowest): `./gradlew :app:compileDebugKotlin -q 2>&1 | tail -40`
- Build debug APK: `./gradlew :app:assembleDebug -q 2>&1 | tail -40`
- Unit tests: `./gradlew :app:testDebugUnitTest -q 2>&1 | tail -40`
- Single test: `./gradlew :app:testDebugUnitTest --tests "dev.sito8943.sitonotas.<Class>" -q 2>&1 | tail -40`
- No lint task configured beyond the above.

## Structure (`app/src/main/java/dev/sito8943/sitonotas/`)
- `core/di/AppContainer` manual DI (no Hilt/Retrofit); `core/data` Room; `core/sync` sync engine + realtime; `core/network` ImageLoader; `core/settings` DataStore; `core/model` search rules.
- `feature/{notes,categories,trash,sharing,backup,settings,sync}` screens + ViewModels; notes editor is Markdown rich-text.
- `ui/` design system; `navigation/` single NavHost.
- `docs/PENDING.md` pending work. `PROJECT_CONTEXT.md` has structure + sync design (read on demand, only for sync/structure work).

## Conventions
- Before changing anything read: `PROJECT_CONTEXT.md`, backend contract `../../servers/notes` (controllers, DTOs, requests), web `../../apps/notes/src/features/notes`, then the real code path. Rules inherited from SitoWallet.
- Web app is the spec; if it looks like a bug, say so before "fixing" it here.
- Do not invent backend URLs, DTOs, endpoints or ordering rules.
- Inspect Git state before editing; if changes are not yours, ask. Never overwrite/discard existing work.
- Auth, HTTP client, sync coordinator, settings/sign-in UI live in SitoKit: change them there and keep FocusHabit building (SitoKit/README.md "Rule").
- Room is the local source of truth; UI observes `Flow`s via repositories; no in-memory cache on Room; composables never touch a DAO.
- `core/data` only layer touching Room; kit `RestClient` (and `ImageLoader`, `RealtimeClient`) only HTTP; `core/sync` orchestrates, knows no screens.
- Local `id` != `remoteId`; PATCH/DELETE target `remoteId`. Never fake a push the server did not confirm.
- No destructive migrations: every schema change ships a `Migration` + test; export schema to `app/schemas/` and commit.
- State down, events up: immutable `StateFlow` in ViewModel; reusable composables take values + callbacks.
- Fail explicitly: network/auth/parse failures become visible state.
- Never commit credentials, tokens, keystores or `local.properties`. Never log note contents or auth material. Cleartext only in debug manifest. Tokens encrypted with Android Keystore. Sign out only when the server rejects the refresh token (`RefreshOutcome`).

## Don't read
- `build/`, `app/build/`, `.gradle/`, `.kotlin/`, `dist/`, `*.apk`, `*.jks`, `keystore.properties`, `local.properties`, `gradle/wrapper`, images.
