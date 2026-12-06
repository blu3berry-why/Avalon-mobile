# Proposal

## Why

The migrated app works end to end, but every screen styles itself with raw `dp`/`Color`
literals and raw Material components, and every failure is a dead end: errors are a permanent
red `Text` with no retry, `ProfileViewModel` spins forever without a stored username, and
`App()` renders nothing while the token check runs. Board decision #35 makes a layered design
system non-negotiable for v1 (so the later restyle touches only the design layer), and #31
scopes v1 to in-person play at one table — so this is the moment to cut the layers before more
screens are written against the flat structure.

## What Changes

- New design-system modules mirroring Re-Claw's `core/designsystem` layering:
  `:core:designsystem:foundation` (tokens: colour, type, spacing, shape, sizes + `AvalonTheme`),
  `:core:designsystem:atoms` (buttons, text field, switch, checkbox, progress, divider),
  `:core:designsystem:molecules` (screen scaffold with error snackbar, full-screen loading,
  labelled switch/checkbox rows, confirm dialog, screen content column).
  Looks stay plain (Material defaults + the existing Avalon-blue seed); role art, fonts and the
  launcher icon remain deferred (#35).
- All six screens (Login, Register, Home, Lobby, Game, Profile) are rebuilt on atoms/molecules
  and tokens; `composeApp/theme/AvalonTheme.kt` moves into the foundation module.
- A source-convention test in `:composeApp`'s desktop tests fails the build on colour, shape or
  `dp` literals outside the design-system modules, and on raw Material component imports in
  screen code.
- Errors are shown through a dismissible, auto-expiring snackbar; Home (create/join), Lobby
  (settings fetch) and Profile (initial load) offer Retry.
- `ProfileViewModel` clears its loading state when there is no stored username.
- `App()` shows a loading screen while the token check runs, and treats a failing check as
  logged out.
- Lobby shows a loading state until the first player list arrives.

Out of scope: vote history and remote-play features (#31); launcher icon, app theme resource,
Cinzel font and role art (deferred by #35); Lobby Start-button gating on server rules and a
Game leave/exit path (Phase 3 items that are not error/loading work); Compose UI tests (work
plan Phase 6).

## Capabilities

### New Capabilities
- `design-system`: the layering contract (tokens → atoms → molecules → screens) and its
  build-time enforcement.
- `error-recovery`: how screens surface failures — dismissible, auto-expiring messages with a
  retry where a retry is meaningful — and never leave a screen loading forever.
- `app-startup`: what the app shows while it decides between the logged-in and logged-out start
  screen, and how it handles a failing session check.

### Modified Capabilities
(none — `openspec/specs/` is empty)

## Impact

- New Gradle modules under `core/designsystem/` registered in `settings.gradle.kts`;
  `:composeApp` depends on all three. No new external dependencies.
- `composeApp` screen files rewritten; ViewModels gain `DismissError` / `Retry` actions
  (Home, Lobby, Profile) and `DismissError` (Login, Register, Game).
- New tests: ViewModel tests for dismiss/retry, the profile fix and the start-up resolver; the
  design-system convention test.
- `CLAUDE.md` module graph gains the design-system modules and the layering rule.
- `docs/work-plan.md` Phase 3: the error/loading bullets delivered here are annotated; the box
  stays unticked because the identity half is deferred.
