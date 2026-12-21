# Code health plan — SitoNotas (Android)

Date: 2026-12-21

Status: **in progress** (steps 1, 3, 5-7 done in 0.4.2; step 2 won't do; step 4 deferred to the SitoKit plan)

Summary: Largest-but-one app (103 main files) and the healthiest: 0 TODOs, 0.29% duplication, a cancel-safe `runCatchingNonCancel`, sharing errors reach UI state with error IDs. Remaining issues are copies shared with other apps (Wallet, FocusHabit, the kit), a few dropped failures, and no lint rules or CI.

## Top gaps

1. ~~Copies of kit/sibling code~~ **Done in 0.4.3:** `AccountSwitchDialog`, `ServerTime`, `runCatchingNonCancel`, `AppLocale`, `BorderWidth`, `Elevation`, `Spacing` and `ThemePreference` now come from SitoKit 0.2.0. Left: `feature/backup/NotesBackup.kt` `parse` (kept: it ignores offsets, `ServerTime` honours them).
2. Failure dropped: `feature/sharing/UnseenShares.kt:35` only handles `onSuccess`, so a failed count refresh leaves a stale badge silently.
3. `runCatching{}.getOrNull()` in UI helpers (`feature/notes/ui/NoteEditorScreen.kt:525,528`, `feature/notes/images/NoteImagePreparer.kt:113,127`, `ShareLinks.kt:30,32`) are parse/probe fallbacks, mostly fine; `NoteImagePreparer` returning `null` for size/orientation hides unreadable images (not verified what the UI shows).
4. `runCatchingNonCancel` lives inside `feature/sharing/ShareNoteViewModel.kt:196` (internal); 8 plain `runCatching` remain in main code.
5. No detekt/ktlint, no CI.

## Checklist

| # | Check | Status | Evidence | Fix |
|---|-------|--------|----------|-----|
| 1 | TODO/FIXME/HACK/XXX with ticket or date | OK | 0 matches in `*.kt`, `*.kts`, `*.xml` outside build dirs | Keep 0; detekt `ForbiddenComment` |
| 2 | Wrong abstraction (boolean flags) | Partial | `NotesTextField` 3 Booleans (`ui/elements/NotesTextField.kt:44`); `NotesButton`, `NotesConfirmationDialog`, `FilterTab` 2 each; no positional `true, false, null` | Split password/multiline modes into named wrappers if a 4th flag arrives |
| 3 | Duplicated helpers | Partial | jscpd: 3 clones, 36 lines (0.29%); cross-repo duplicates in gap 1 | Delete local `AccountSwitchDialog`; move shared tokens/`ServerTime` to the kit (see SitoKit plan) |
| 4 | Silent fake success | Partial | `UnseenShares.kt:35`; `ServerTime.kt:24-27` and `NotesBackup.kt:214` return `null` for bad dates; no mock/fake data; "fallback" hits are sync retry (`core/sync/SyncPush.kt:89,209`) and a comment about destructive migration (`NotesDatabase.kt:35`) | Surface the unseen-count failure |
| 5 | Errors surface to UI | Partial | `ShareNoteViewModel.kt:108-117` sets `sharesError` + error ID and keeps old data; `PublicNoteViewModel.kt:60`/`SharedNoteViewModel.kt:72` track failure streaks; backup/import paths not verified | Verify backup/import error states |
| 6 | Lint guard | Missing | No detekt/ktlint/`lint.xml`/`lint {}` block in Gradle files; only default Android lint | detekt rules (see Steps) |
| 7 | One-command setup | Partial | Wrapper 9.4.1, `libs.versions.toml`, `local.properties.example`, README (56 lines) with `./gradlew assembleDebug`/`testDebugUnitTest`, mentions SitoKit; Java 17 compat only (`app/build.gradle.kts:104`), no JDK in README | README: JDK 17 + clone `../SitoKit`; toolchain |
| 8 | CI builds + tests on fresh machine | Missing | No `.github/workflows/` | Workflow (see Steps) |
| 9 | Agent docs | OK | `CLAUDE.md` 19, `AGENTS.md` 42 lines, both mention reuse; `PROJECT_CONTEXT.md` 120 lines (staleness not verified) | Make sure AGENTS.md says "search SitoKit first" |

## Steps

1. ~~**Step 1 (S)**: handle failure in `UnseenShares.refresh` (log + keep last count, or error flag). Files: `feature/sharing/UnseenShares.kt`.~~ **Done.** A failed count refresh is logged (`Log.w`, tag `UnseenShares`) and keeps the last count; cancellation still propagates.
2. ~~**Step 2 (S)**: delete local `AccountSwitchDialog`, use the kit's.~~ **Done (0.4.3).** Uses the kit overload `AccountSwitchDialog(coordinator) { pending, onUpload, onDiscard -> ... }`; `MainActivity.kt` draws the same `NotesDialog`/`NotesButton` UI in a private composable.
3. ~~**Step 3 (S)**: move `runCatchingNonCancel` to `core/` (or the kit) and use it in the 8 plain `runCatching` sites. Files: `ShareNoteViewModel.kt` + call sites.~~ **Done.** `runCatchingNonCancel` now lives in the kit (`dev.sito8943.kit.network`, 0.4.3). Every `runCatching` in suspend code already used it; the 7 remaining plain `runCatching` (`RichNoteEditor`, `NoteImagePreparer` x2, `NoteEditorScreen` x2, `ShareLinks` x2) are non-suspend parse/probe fallbacks and stay.
4. ~~**Step 4 (M)**: share `ServerTime`/`AppLocale`/tokens via the kit.~~ **Done for `ServerTime`, `AppLocale` and tokens (0.4.3).** `NotesBackup.parse` stays local: it reads only `LocalDateTime` text (offsets give null), `ServerTime` also reads offsets.
5. ~~**Step 5 (S)**: README JDK line, toolchain.~~ **Done.** README names JDK 17+ (no `gradle-daemon-jvm.properties`, so Gradle runs on `JAVA_HOME`); `CLAUDE.md` says to search SitoKit first. `jvmToolchain` not added.
6. ~~**Step 6 (M)**: detekt (`io.gitlab.arturbosch.detekt`, pinned in `libs.versions.toml`) with `config/detekt.yml` enabling `EmptyCatchBlock`, `SwallowedException`, `ForbiddenComment` (`TODO:`/`FIXME:`/`HACK:`/`XXX:` unless `TODO(#123)`); baseline for existing hits. Files: `build.gradle.kts`, `app/build.gradle.kts`, `gradle/libs.versions.toml`, `config/detekt.yml`. Note only: nothing is installed by this plan.~~ **Done.** detekt 1.23.8, baseline of 298 hits; `app/lint-baseline.xml` baselines the existing lint findings (182 errors, mostly `MissingTranslation`, and 103 warnings).
7. ~~**Step 7 (M)**: `.github/workflows/ci.yml`: checkout, Temurin 17, `gradle/actions/setup-gradle`, `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lint`, then `npx jscpd@4 --min-lines 10 --threshold 3 app/src/main`. Files: `.github/workflows/ci.yml`.~~ **Done.** CI needs the `SITOKIT_TOKEN` secret (without it the job warns and skips); Temurin 17; jscpd is blocking (threshold 3%).
