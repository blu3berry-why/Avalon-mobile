# Tasks

> Execution: inline — two small groups in one design system + one screen.

## 1. Cinzel in the foundation

> verify: `./gradlew :core:designsystem:foundation:compileKotlinDesktop :composeApp:desktopTest`

- [x] 1.1 Add the Compose resources dependency to foundation; copy `Cinzel-Medium.ttf` to `composeResources/font/`; `avalonTypography()` sets display / headline / title to Cinzel; `AvalonTheme` uses it; a test asserts headline has the Cinzel family and body does not

## 2. Role art

> verify: `./gradlew :composeApp:desktopTest`

- [x] 2.1 Copy and downscale the role images into `composeApp/src/commonMain/composeResources/drawable`; `Role.artRes()` exhaustive mapping; test that every role resolves
- [x] 2.2 `RoleCard` art slot (shown only when revealed); `GameScreen` fills it for the role card and the end screen; render test checks the card with art and that a hidden card composes no art
- [x] 2.3 Update `CLAUDE.md` (resources live in foundation / `composeApp`) and annotate `docs/work-plan.md` Phase 3
