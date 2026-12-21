# UI states plan — Sito Notas (Android)

Date: 2026-12-17

Summary: offline-first with Room, so most screens never wait long. Already good: first-use vs no-results text on the notes list, retry on shared notes, upload progress in the editor, plurals. Weak spots: no clear button or query in no-results, blank screens while loading, no error IDs, and little accessibility semantics on errors.

## Top gaps

1. No-results state says "Ninguna nota coincide" but does not show the query nor a "clear" button (`NotesScreen.kt:112`).
2. First-use empty state has no button (text says "Pulsa +"); same for categories (`CategoriesScreen.kt:59`).
3. Loading shows nothing (`state.loading -> Unit` in Notes, Trash, Categories, PublicNote, SharedNote): blank flash, no skeleton, no delayed spinner.
4. Error states have Retry but no error ID or copy button (`SharingComponents.kt:88`); local save failures in the editor not verified.
5. Backup export/import shows only a spinner in the button, no step or count while running (`SettingsScreen.kt:114`, `BackupStatus.Working` has no data).
6. Errors are not exposed to accessibility (no `error()`/`stateDescription` semantics found; only a search field `contentDescription`, `NotesSearchField.kt:67`).
7. No persistent marker when sync fails on the main screens (only in Settings, not verified elsewhere).

## Checklist

| # | Check | Status | Evidence | Fix |
|---|-------|--------|----------|-----|
| 1 | Shell kept while loading | Has | `Page.kt` template; screens swap only the body (`NotesScreen.kt:111`) | none |
| 2 | Delayed spinner, min time | Missing | `CircularProgressIndicator` only in `NotesButton.kt:96`, `NoteImageViews.kt:114,188`, editor progress `NoteEditorScreen.kt:471` | kit `DelayedProgress` |
| 3 | Long ops with progress | Partial | image upload text with index/percent (`NoteEditorScreen.kt:461-463`); backup only `Working` (`SettingsViewModel.kt:48`); sync status in Settings via SitoKit (`SettingsScreen.kt:95`) | `Working(step, done, total)` |
| 4 | Skeletons | Missing | none found (`rg Skeleton`) | `NotesGrid` skeleton cards (not verified size) |
| 5 | Optimistic toggles | Has | Room is the source of truth, favorite toggles write locally and sync later (`NoteRepository.kt`; not read in detail) | none |
| 6 | Refetch keeps old data | Has | Room flows keep list; `SharedNotesViewModel.kt:66` sets `loading` but keeps `notes` (`SharedNotesScreen.kt:76`) | none |
| 7 | Empty states | Partial | `EmptyState` (`Page.kt:79`) icon + text only; filtered vs first-use split at `NotesScreen.kt:114`; Trash `TrashScreen.kt:52`; Shared `SharedNotesScreen.kt:77`. No action button, no query, no "all done" | add `action` slot |
| 8 | null = loading | Partial | `NotesUiState.loading=true` default with `emptyList()` (`NotesViewModel.kt:30`): ok. Shared keeps `error` separate (`SharedNotesViewModel.kt:21`) | Trash/Categories: confirm `loading` |
| 9 | Plain error + Retry + ID | Partial | Retry in `SharingErrorState` (`SharingComponents.kt:105`); no ID | error ID in kit |
| 10 | Partial failures isolated | Partial | sync summary in Settings (SitoKit); persistent failure marker on main screens not found | badge on Notes top bar |
| 11 | Submit spinner, no repeats | Has | `NotesButton(loading=...)` (`NotesButton.kt:96`), `CategoriesScreen.kt:210`, `ShareNoteScreen.kt:150`; width stability not verified | check width |
| 12 | Failed save keeps input | Partial | category form keeps `name`, sets `error` (`CategoriesViewModel.kt:76-86`); editor not verified | check |
| 13 | Validate on blur/submit | Partial | category error cleared on change (`CategoriesViewModel.kt:64`); no live validation seen | none |
| 14 | Not color only; semantics | Partial | error text exists; no `semantics { error() }` or live region found | add on fields and `EmptyState`/error |
| 15 | Imperfect data | Has | untitled fallback `NoteCard.kt:59`, `SharedNotesScreen.kt:103` | none |
| 16 | Big numbers | N/A | only counts | none |
| 17 | Overflow | Partial | `maxLines=2` on card title (`NoteCard.kt:62`), `maxLines=1` chips; `NotesText` default Ellipsis (`NotesText.kt:25`); `softWrap` for long URLs not set | wrap long tokens in note/share link text |
| 18 | Plurals | Has | `categories_uses`, `trash_purge_in`, kit plurals (`strings.xml:103,121`); zero form not verified | check `one/zero` in es/en |

## Work items

Shared first: in `mobile/SitoKit/ui` (size M) add `DelayedProgress` (500 ms delay, 200 ms minimum), `EmptyState` with optional action, `ErrorState` with Retry, error ID and copy button, and a `Skeleton` shimmer box with `semantics`. Then adopt in SitoNotas replacing local `EmptyState` (`ui/templates/Page.kt`) and `SharingErrorState`. Reuse across Wallet and Habit. Test: Compose UI tests with `mainClock`.

Then one PR each:

1. Empty states with action, size S. Files: `ui/templates/Page.kt`, `NotesScreen.kt`, `CategoriesScreen.kt`, `values*/strings.xml` (es, en). First use: headline, sentence, one "Nueva nota" button; no results: show the query and "Borrar búsqueda" button (reuse `notes_search_clear`, `viewModel` clear filters). Acceptance: both buttons work, TalkBack reads them. Test: Compose test on `NotesScreen` with empty and filtered state.
2. Loading shell, size M. Files: `NotesScreen.kt:111`, `TrashScreen.kt:51`, `CategoriesScreen.kt:58`, `PublicNoteScreen.kt:53`, `SharedNoteScreen.kt:104`. Replace `Unit`/empty `Box` with kit skeleton (cards matching `NotesGrid` columns) after 500 ms. Acceptance: no layout jump when data arrives; fast Room reads show nothing.
3. Errors with ID, size S. Files: `SharingComponents.kt:88`, `SharingError.kt`, strings. Use kit `ErrorState`; error ID shown after a second failed retry with copy. Test: unit test of the ID formatting plus Compose test.
4. Backup progress, size S. Files: `SettingsViewModel.kt:47-52,125`, `NotesBackup.kt`, `SettingsScreen.kt:114`, strings. `Working` carries a label ("Exportando 12 de 80 notas"); show it under the button with a plurals string. Test: ViewModel test with fake `NotesBackup`.
5. Accessibility, size S. Files: `NotesTextField.kt`, `NotesSearchField.kt`, `EmptyState`, `CategoriesScreen.kt` form. Add `semantics { error(msg) }`, error icon next to text, `liveRegion` on status text. Test: `onNodeWithText().assert(SemanticsProperties.Error)`.
6. Sync failure marker, size S. Files: `NotesScreen.kt` top bar, `core/sync` state (SitoKit sync-core). Persistent dot with count of failed items, opens Settings sync. Not only a snackbar.
