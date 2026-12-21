# SitoNotas (Kotlin) - Agent Instructions

Before changing code: load skill `sito-android` (releases: `sito-release`). This file only holds what is specific to this repo; it wins over the skill.

Native Android client of Sito Notes, offline-first. The web app is the product spec.

## Identity
- Room db `sito-notas.db` (schemas in `app/schemas/`). Package `dev.sito8943.sitonotas`, appId `com.sito8943.notas`.
- Single test: `./gradlew :app:testDebugUnitTest --tests "dev.sito8943.sitonotas.<Class>" -q 2>&1 | tail -40`

## Structure (`app/src/main/java/dev/sito8943/sitonotas/`)
- `core/di/AppContainer` manual DI; `core/data` Room; `core/sync` sync engine + realtime; `core/network` ImageLoader; `core/settings` DataStore; `core/model` search rules.
- `feature/{notes,categories,trash,sharing,backup,settings,sync}` screens + ViewModels; notes editor is Markdown rich-text.
- `ui/` design system; `navigation/` single NavHost.
- `docs/PENDING.md` pending work. `PROJECT_CONTEXT.md` has structure + sync design (read on demand, only for sync/structure work).

## Specifics
- UI: shared rules "Shapes: no pills" and "UI states" in the `sito-android` skill; this app's audits and steps in `plans/PLAN-no-pills.md` and `plans/ui-states.md`.
- Search SitoKit (`../SitoKit`) and `core/util` before writing a helper.
- Before changing anything read: `PROJECT_CONTEXT.md`, backend contract `../../servers/notes` (controllers, DTOs, requests), web `../../apps/notes/src/features/notes`. Rules inherited from SitoWallet.
