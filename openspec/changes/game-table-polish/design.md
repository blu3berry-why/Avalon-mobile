# game-table-polish — design (draft)

## Decisions from the board

- Decision: Egy asztalnál, élőben ("Később lehet majd a távoli is elsőre élő") — Matyi, 2026-12-05, project-board #31
- Decision: Csak működjön ("Elsőre csak működjön, majd foglalkozunk a kinézettel később. Viszont a technikai felépítés a kinézetre jónak kell lennie -> design system, molecules and good cuts along the design layers. The architecture needs to be solid for the first version, thats not negotiable.") — Matyi, 2026-12-05, project-board #35

## What this means for the plan

- v1 is for in-person play: phones are open on the table, so no vote history or remote-play features yet.
- Visual polish (role art, fonts, icon) is deferred, **but** v1 must ship a design-system structure: tokens → atoms → molecules → screens, so the later restyle touches the design layer only. Non-negotiable for v1.

## Context

See proposal.md (Why). Current state: one UI module, `:composeApp`, holding six screens that
each write `Modifier.padding(24.dp)`, `widthIn(max = 360.dp)` and raw Material controls
directly; `theme/AvalonTheme.kt` is the only shared styling (an Avalon-blue seed over Material
defaults). Re-Claw (`core/designsystem/{foundation,atoms,molecules}`) is the structure to
mirror. The repo's version catalog declares ArchUnit but no module uses it; Konsist is absent.

## Goals / Non-Goals

**Goals:**
- Layer boundaries that the build enforces, not a folder convention someone has to remember.
- Every screen rebuilt on atoms/molecules so the later restyle is a design-layer change.
- Error/loading fixes from work-plan Phase 3 (see specs/error-recovery, specs/app-startup).

**Non-Goals:**
- Any visual identity work (fonts, role art, icon, app theme resource) — deferred by #35.
- Vote history, remote play — out by #31.
- Compose UI tests (work-plan Phase 6). ViewModel tests carry the behaviour here.
- Lobby Start gating and a Game exit path (Phase 3 items that are not error/loading work).

## Decisions

1. **Three Gradle modules, not packages.** `:core:designsystem:foundation`, `:atoms`,
   `:molecules`, each on `convention.cmp.library`, mirroring Re-Claw. Module dependencies make
   "atoms cannot see molecules" a compile error. *Alternative:* packages inside `:composeApp` —
   cheaper, but the layering would be enforced by nothing.
2. **Tokens.** `Color.kt` (seed palette, light/dark), `Type.kt` (Material default typography,
   named so a font can be swapped in one place), `Spacing.kt` (`AvalonSpacing` via a
   CompositionLocal and `MaterialTheme.spacing`, as Re-Claw does), `Shape.kt`
   (`AvalonShapes`), `Sizes.kt` (`AvalonSizes`: content max width, inline progress size and
   stroke). `ExtendedColors` with `good`/`evil` semantic roles for the game screen, so role
   colour is a token rather than "primary vs error".
3. **Plain text and layout stay direct.** Screens may use `Text` with
   `MaterialTheme.typography`/`colorScheme` tokens, and `Column`/`Row`/`Box`. Wrapping `Text`
   adds an indirection with no restyle benefit (typography already lives in the theme).
   Interactive controls, progress, dividers, dialogs, snackbar and scaffold go through atoms
   and molecules.
4. **Enforcement: a dependency-free source-scan test** in `:composeApp`'s `desktopTest`
   (`DesignSystemConventionsTest`), modelled on Re-Claw's Konsist `SourceConventionsTest`
   rule 4. It walks `composeApp/src/*Main` and `androidApp/src/main` with `java.io.File`, strips
   comments, and fails on `Color(0x`, `RoundedCornerShape(<digit>`, `<number>.dp`, and imports
   of raw Material controls. Failure messages say which token/atom to use. *Alternatives:*
   ArchUnit is in the catalog but works on bytecode, where `24.dp` is an inlined float and
   cannot be seen; Konsist (what Re-Claw uses) would be a new dependency. A regex scan over
   six files covers the rule today; moving it to Konsist is noted as a follow-up.
   The test runs in the gate (`:composeApp:desktopTest`), so a violation fails CI-equivalent
   verification.
5. **Error surfacing lives in one molecule.** `AvalonScreenScaffold(errorMessage, onDismissError,
   retryLabel?, onRetry?)` owns the `SnackbarHost`; it shows the message with
   `SnackbarDuration.Long` and a dismiss action, and on any outcome calls `onDismissError` (or
   `onRetry` then dismiss when Retry was tapped). Screens pass an already-mapped message string,
   so the auth/non-auth mapper split (`toAuthMessage` / `toUserMessage`) is unchanged.
6. **ViewModels own retry semantics.** Each VM gains `DismissError`; Home, Lobby and Profile
   gain `Retry`. Home remembers which request failed (`lastFailed: create | join(code)`) so
   Retry re-runs it; Lobby retries the settings fetch only when settings are still `null`
   (poll failures need no button — the next tick retries); Profile re-runs the initial load.
   The screen shows Retry only when the state says the error is retryable
   (`state.canRetry`), so action failures stay dismiss-only.
7. **Start-up resolver.** A small `suspend fun resolveStartDestination(authRepository)` returns
   `Home` or `Login`, catching non-cancellation exceptions as logged-out. `App()` shows the
   `FullScreenLoading` molecule while it is pending. Unit-tested with a fake `AuthRepository`.

## Risks / Trade-offs

- [Regex scan misses literals built indirectly, e.g. `val x = 24; x.dp`] → acceptable for v1;
  the rule targets the common slip, and review catches the rest. Konsist follow-up can tighten it.
- [Snackbar outcome races: an error replaced by a new one while showing] → the scaffold keys
  its effect on the message, so a new error cancels the old snackbar and shows the new one.
- [Rewriting six screens at once risks behaviour drift] → screens keep their state/action
  contracts; existing ViewModel tests (35) must stay green alongside the new ones.
- [No UI tests for the molecules] → owed to work-plan Phase 6.
