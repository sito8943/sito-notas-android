# SitoNotas: no pills, soft-cornered squares

Status: **done** (2026-12-18, notes 0.4.0: `e82f99c` theme/token, `91e3cdd` buttons, search, nav, badges, progress).

## Goal

Nothing stretched is a pill. In Notas the pill is **explicit, not a Material default**: one token (`Radius.fullShape`, 999 dp) drives every button, the search field and the kit auth buttons. So this is a **small change**: delete the `full` token, retarget about 9 usages and fix 3 Material defaults (nav indicator, nav badge, progress bar). About 9 files.

Rule (from `sito-skills/sito-web/SKILL.md` §4, in dp):

- 4 dp: inline/tiny icon buttons, thin bars (progress, chart bars). 6 dp: kbd.
- 8 dp: controls (inputs, selects, chips, tabs, nav/menu items, ALL buttons incl. large full-width CTAs).
- 12 dp: cards, tiles, popovers, images, notices.
- 16 dp: page panels, floating bars, banners, dialogs, sheets.
- Stretched shapes never get `CircleShape`, `RoundedCornerShape(999.dp)`, 50 percent or more than 16 dp. `CircleShape` only for true circles (equal width/height).

Inherited from SitoKit (already merged to `main`, composite build, applies now): `SettingsSegmentedRow` (small), `KitTextField` (`shapes.small`), `AuthScreen` (default button shape small, card `shapes.large`), kit dialogs (`shapes.large`). Notas only has to stop overriding them (see audit: `NotesNavHost.kt:347`).

## Decisions (2026-12-18, user)

- Radius by role, as above. `CircleShape` only for true circles.
- Full-width bars (bottom nav) have no radius; the active-tab indicator is a nav item, so 8 dp.
- Chips and toggles that were "soft pills" follow the rule: 8 dp.
- Buttons, all sizes including large full-width CTAs: 8 dp, same as the web (`--sito-ui-radius-pill` = `var(--radius-lg)`).
- Material3 maps `CornerFull` straight to `CircleShape`, so the theme `Shapes` does NOT fix `Button`/`FilledTonalButton`/`OutlinedButton`/`TextButton`, `SegmentedButton`, `Badge`, the `NavigationBar` indicator or `SearchBar`: they need an explicit shape. The theme does fix chips (small), dialogs/sheets (extraLarge) and cards.

## Theme/token change

**1. `ui/foundations/Radius.kt`**: remove `full` and `fullShape`. The compiler then finds every pill. Update the KDoc ("pastilla" line): buttons and search are `md` (8) now. Keep `sm/md/lg/xl`.

**2. `ui/theme/KitTheme.kt:25`**: today only `medium = 8 dp` and `large = 16 dp` are overridden; `extraSmall`, `small` (8 dp) and `extraLarge` (28 dp) are M3 defaults. Make it complete and mapped to the rule:

```kotlin
shapes = Shapes(
    extraSmall = Radius.smShape,   // 4: tiny icon buttons, tooltips
    small      = Radius.mdShape,   // 8: buttons, chips, fields (KitTextField), segmented
    medium     = Radius.lgShape,   // 12: cards, tiles, menus, notices (was 8)
    large      = Radius.xlShape,   // 16: kit setting groups, auth card, kit dialogs
    extraLarge = Radius.xlShape,   // 16: dialogs/sheets (default 28 is too round)
),
```

`medium` moves 8 to 12. Safe: grep shows nothing in Notas reads `shapes.medium` (only `KitTheme.kt`), and the kit now reads `small` for fields, `large` for cards. Note `NotesKitTheme` wraps only kit screens (Settings, Auth); `NotesDialog` already passes `Radius.xlShape` explicitly.

**Correction repeated:** this block does not fix buttons, badge, nav indicator or progress; those are explicit edits below.

## Audit table

`keep` = true circle or already right. `change` = edit needed. Paths relative to `app/src/main/java/dev/sito8943/sitonotas/`.

| file:line | element | current | keep/change | target |
|---|---|---|---|---|
| ui/foundations/Radius.kt:17,22 | `full` / `fullShape` token | 999 dp | **change** | delete the token |
| ui/theme/KitTheme.kt:25-29 | `shapes` | only medium 8, large 16 | change | full `Shapes` above |
| ui/elements/NotesButton.kt:73 | all `NotesButton` (filled, outlined, text; ~25 call sites) | `Radius.fullShape` = pill | **change** | `Radius.mdShape` (8 dp). One edit fixes every button, incl. dialog buttons and full-width CTAs |
| ui/elements/NotesSearchField.kt:49 | search field clip (full width) | `Radius.fullShape` | **change** | `Radius.mdShape` (web search is a control; same as `NotesTextField`) |
| navigation/NotesNavHost.kt:347 | kit `AuthScreen` `buttonShape` | `Radius.fullShape` | **change** | `Radius.mdShape` (or delete the argument: kit default is now small) |
| navigation/NotesNavHost.kt:126 | `NavigationBar` (full width) | M3 default, no shape | keep | flat bar, no radius |
| navigation/NotesNavHost.kt:129-167 | `NavigationBarItem` indicator (`indicatorColor` only) | M3 pill | **change** | `indicatorShape = Radius.mdShape` if the Material3 version has it, else custom 8 dp highlight (step 4) |
| navigation/NotesNavHost.kt:136 | `Badge` on the "Compartidas" tab | M3 default (full) | **change** | replace with a small `Box` clip `Radius.smShape` (4 dp), `accent` fill, so 2 digits do not become a pill |
| ui/elements/CategoryChip.kt:60 | `ColorDot` (equal size) | CircleShape | keep | true circle |
| ui/elements/CategoryChip.kt:80,82 | `CategoryChip` | `mdShape` | keep | 8 dp |
| ui/elements/CategoryChip.kt:128,130 | `FilterTab` | `mdShape` | keep | 8 dp |
| ui/elements/CategoryChip.kt:154 | `CountBadge` (min 20x20, grows with digits; "pastilla roja" in KDoc line 147) | CircleShape | **change** | `Radius.smShape` (4 dp); fix the KDoc |
| ui/elements/CategoryChip.kt:190,197 | `DashedChip` clip and dashed stroke | `mdShape` / `Radius.md` | keep | 8 dp |
| ui/elements/NotesTextField.kt:79 | text field | `mdShape` | keep | 8 dp |
| ui/elements/NotesIconButton.kt:34 | `IconButton` (40 dp, equal) | M3 default circle | keep | true circle ripple |
| ui/patterns/NotesFab.kt:27 | FAB (56 dp, equal) | CircleShape | keep | round FAB = true circle |
| ui/patterns/NotesDialog.kt:35 | all dialogs | `xlShape` | keep | 16 dp |
| ui/patterns/EntityCard.kt:62 | card | `lgShape` | keep | 12 dp |
| feature/notes/ui/NoteCard.kt:47 | note card | `lgShape` | keep | 12 dp |
| feature/notes/ui/NotesGrid.kt:95 | drag shadow | `lgShape` | keep | 12 dp |
| feature/sharing/ui/SharedNotesScreen.kt:95 | row card | `lgShape` | keep | 12 dp |
| feature/sharing/ui/SharedNoteScreen.kt:208,210 | note panel | `lgShape` | keep | 12 dp |
| feature/sharing/ui/SharingComponents.kt:211 | preview block | `mdShape` | keep | 8 dp (inner block; revisit if it looks tight) |
| feature/sharing/ui/ShareNoteScreen.kt:173 | avatar (36 dp, equal) | CircleShape | keep | true circle |
| feature/settings/ui/SettingsScreen.kt:210 | settings group style | `xlShape` | keep | 16 dp (page panel) |
| feature/notes/ui/NotePreview.kt:126 | inner panel | `mdShape` | keep | 8 dp |
| feature/notes/ui/NoteEditorScreen.kt:417,419 | image/panel border | `lgShape` | keep | 12 dp |
| feature/notes/ui/NoteEditorScreen.kt:471,473 | `LinearProgressIndicator` (upload, full width, default round caps) | M3 default | **change** | `Modifier.clip(Radius.smShape)` (4 dp thin bar) and, to avoid the round caps, `strokeCap = StrokeCap.Butt` + `gapSize = 0.dp` where the API allows |
| feature/notes/ui/NoteEditorScreen.kt:599 | `Checkbox` (M3, 2 dp inner) | M3 | keep | square already |
| feature/notes/editor/EditorToolbar.kt:195 | `ToolButton` (48 dp, equal, active highlight) | `clip(CircleShape)` | keep | true circle (decision round 2) |
| feature/notes/editor/NoteImageViews.kt:103,111,120 | image and placeholder | `lgShape` | keep | 12 dp |
| feature/notes/editor/NoteImageViews.kt:139 | remove-image overlay (36 dp, equal) | CircleShape | keep | true circle |
| feature/notes/editor/NoteImageViews.kt:197 | viewer close (44 dp, equal) | CircleShape | keep | true circle |
| feature/notes/editor/RichNoteEditor.kt:201 | code/quote block | `lgShape` | keep | 12 dp |
| feature/notes/editor/RichNoteEditor.kt:234 | quote rule bar | `smShape` | keep | 4 dp thin bar |
| feature/categories/ui/CategoriesScreen.kt:194,198 | colour swatch (equal) | CircleShape | keep | true circle |
| ui/elements/FaIcon.kt | icon wrapper | n/a (not a shape) | change | delegate to kit (step 6) |
| README.md:41-42 | "soft-cornered chips, pill buttons and search" | doc | change | "soft-cornered chips, buttons and search" |

(The `NavigationBarItem` row is the only one with an API caveat; see step 4.)

Counts: **about 29 keep, 9 change** (token, theme, `NotesButton`, search field, auth `buttonShape`, nav indicator, nav badge, `CountBadge`, upload progress, `ToolButton`, plus FaIcon and README outside the shape count).

## Steps (in order, each small and verifiable)

0. **Before shots.** Notes list (search field, filter tabs, FAB, cards), editor (toolbar with an active toggle, upload progress, category dialog), Shared (tab badge, buttons), Categories (dialog, swatches), Trash, Settings, sign-in (AuthScreen), bottom bar. Light and dark. Store in `plans/shots/` (untracked).
1. **Tokens and theme.** Delete `Radius.full/fullShape`, update its KDoc, replace `KitTheme.shapes` with the full `Shapes`. Compile: the errors list every pill site.
2. **Buttons.** `NotesButton.kt:73` to `Radius.mdShape`; `NotesNavHost.kt:347` to `Radius.mdShape` (or drop the argument). Check dialog buttons and the AuthScreen look.
3. **Search and toolbar.** `NotesSearchField.kt:49` to `Radius.mdShape`; `EditorToolbar.kt:195` to `Radius.mdShape`.
4. **Bottom bar.** Active indicator 8 dp. `NavigationBarItem` takes no shape in some Material3 versions; check the version in `gradle/libs.versions.toml` first. If it has no `indicatorShape`, hide the indicator (`indicatorColor = Transparent`) and draw the 8 dp highlight behind the icon with `Modifier.background(color, Radius.mdShape)`. Replace `Badge` (line 136) with a small `Box` (4 dp clip, accent fill) so a 2-digit count stays a square.
5. **Counts and bars.** `CountBadge` to `Radius.smShape` + fix KDoc; upload `LinearProgressIndicator` (2 sites) clip 4 dp and butt caps.
6. **FaIcon delegation (least churn).** Keep `ui/elements/FaIcon.kt` with the same signature and body replaced by a call to `dev.sito8943.kit.ui.elements.FaIcon(icon, contentDescription, modifier, tint, size)`, keeping the Notas default `tint = NotesTheme.colors.textMuted`. The 24 call sites stay untouched, the Notas default stays, and the duplicated aspect-ratio code goes away. Replacing call sites would be 24 edits to lose only a default argument: not worth it. Check the kit parameter order and that `contentDescription` has no default clash.
7. **README** line 41-42: remove "pill".
8. **Grep gate.** Zero results for `fullShape`, `Radius.full`, `RoundedCornerShape(999`, `percent =` shapes; remaining `CircleShape` only at `CategoryChip.kt:60`, `NotesFab.kt:27`, `ShareNoteScreen.kt:173`, `NoteImageViews.kt:139,197`, `CategoriesScreen.kt:194,198`. Command: `grep -rnE "fullShape|Radius\.full|RoundedCornerShape\(\s*(50|999)|CircleShape" app/src/main/java`.
9. **After shots**, same screens, light and dark, side by side with step 0.
10. **Compile and test** (from `SitoNotas/`, commands from the `sito-android` skill): `./gradlew :app:compileDebugKotlin -q 2>&1 | tail -40`, then `./gradlew :app:testDebugUnitTest -q 2>&1 | tail -40`, then `./gradlew :app:assembleDebug -q 2>&1 | tail -40`. Run on a device for the final look.
11. **CHANGELOG** entry (`style: no pills, 8 dp buttons ...`, with hashes) and a version per `sito-release`.

## Decisions, round 2 (2026-12-18, user)

- Badges: always a 4 dp square (a badge is a stretched shape once it has 2 digits); replace M3 `Badge` with a small `Box` where needed.
- Editor `ToolButton` (48 dp, equal width/height): **keep `CircleShape`**, it is a true circle (the web dashboard keeps round `.icon-action`). This row moves from change to keep.

## Risks and open questions

- `NavigationBarItem` indicator shape depends on the Material3 version (step 4); worst case is a small custom highlight.
- The two-digit tab count is the only real "stretched" badge case; 4 dp squares for both badges (`Badge` and `CountBadge`) is my proposal. If you prefer round single-digit badges, keep a circle only when the count is 1 digit.
- `medium` 8 to 12 is safe today (nothing reads it), but any future `Card`/`DropdownMenu` will now be 12 dp; intended.
- 8 dp full-width buttons in dialogs will sit close to the 16 dp dialog radius; concentric radii say the inner radius should be smaller than the outer, which holds (8 < 16).
- `ToolButton` goes from a 48 dp circle to an 8 dp square highlight; the toolbar will look denser. Confirm in shots.
- The search field changes from pill to 8 dp; it will now match the text fields. Web does the same via the `--sito-ui-radius-pill` override.

## Estimated size

- Files: about 9 (`Radius.kt`, `KitTheme.kt`, `NotesButton.kt`, `NotesSearchField.kt`, `NotesNavHost.kt`, `CategoryChip.kt`, `EditorToolbar.kt`, `NoteEditorScreen.kt`, `FaIcon.kt`) plus `README.md` and `CHANGELOG.md`.
- About 12 line edits plus one new `Shapes` block.
- About 1.5-2 hours with screenshots, half of it on before/after and device checks.
