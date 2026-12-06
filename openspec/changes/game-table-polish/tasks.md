# Tasks

## 1. Design-system foundation (tokens)

- [x] 1.1 Create `:core:designsystem:foundation` (cmp.library) and register it in `settings.gradle.kts`; verify `:core:designsystem:foundation:compileKotlinDesktop` succeeds
- [x] 1.2 Add tokens: `Color.kt`, `Type.kt`, `Spacing.kt`, `Shape.kt`, `Sizes.kt`, `ExtendedColors` (good/evil), and move `AvalonTheme` from `composeApp/theme` into foundation; verify `:composeApp:compileKotlinDesktop` succeeds with `App()` using the moved theme

## 2. Atoms and molecules

- [x] 2.1 Create `:core:designsystem:atoms` depending only on foundation: `AvalonButton` (with loading), `AvalonOutlinedButton`, `AvalonTextButton` (destructive variant), `AvalonTextField` (password variant), `AvalonSwitch`, `AvalonCheckbox`, `AvalonProgress`, `AvalonDivider`; verify the module compiles for desktop
- [x] 2.2 Create `:core:designsystem:molecules` depending on atoms + foundation: `AvalonScreenScaffold` (snackbar error with dismiss + optional retry), `FullScreenLoading`, `ScreenContent` (padded, centred, optionally scrolling column), `LabeledSwitchRow`, `LabeledCheckboxRow`, `ConfirmDialog`; verify the module compiles for desktop

## 3. Error / loading behaviour in ViewModels

- [x] 3.1 Home: `DismissError` + `Retry` re-running the failed create/join, `canRetry` in state; verify new `HomeViewModelTest` cases pass
- [x] 3.2 Lobby: `DismissError` + `Retry` re-fetching settings when they failed to load, loading flag until the first player list; verify new `LobbyViewModelTest` cases pass
- [x] 3.3 Profile: clear `isLoading` when no username is stored; `DismissError` + `Retry` re-running the initial load; verify new `ProfileViewModelTest` cases pass
- [x] 3.4 Login, Register, Game: `DismissError` clears the error; verify new test cases pass
- [x] 3.5 Start-up: `resolveStartDestination` (Home / Login / Login-on-throw); verify `StartDestinationTest` passes

## 4. Screens on the design system

- [x] 4.1 Rebuild Login and Register screens on atoms/molecules with snackbar errors; verify `:composeApp:compileKotlinDesktop`
- [x] 4.2 Rebuild Home, Lobby and Profile screens with snackbar errors + Retry, lobby loading state; verify `:composeApp:compileKotlinDesktop`
- [x] 4.3 Rebuild Game screen (role colour via `good`/`evil` tokens) and `App()` with `FullScreenLoading` during the session check; verify `:composeApp:compileKotlinDesktop`

## 5. Enforcement and docs

- [x] 5.1 Add `DesignSystemConventionsTest` (colour/shape/dp literals and raw Material control imports outside the design-system modules); verify it passes on the rebuilt screens and fails when a literal is introduced (checked once by hand, then reverted)
- [x] 5.2 Update `CLAUDE.md` (module graph + layering rule + where the convention test lives) and annotate `docs/work-plan.md` Phase 3 with what this change delivered; verify by reading the diff

## 6. Integration

- [x] 6.1 Run the gate `:core:domain:desktopTest :core:data:desktopTest :composeApp:desktopTest :androidApp:assembleDebug` with test tasks actually executed (not FROM-CACHE / UP-TO-DATE); verify `BUILD SUCCESSFUL` and test counts in `build/test-results`

## Workflow follow-up

- Owed: Compose UI tests for the molecules and screens (work-plan Phase 6).
- Owed: a desktop/Android smoke run of the rebuilt screens by the owner.
- Proposed: move `DesignSystemConventionsTest` to Konsist when another source rule needs a real parser.
- Archive the change after review and merge (owner).
