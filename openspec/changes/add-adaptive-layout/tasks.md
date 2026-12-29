# Tasks

> Execution: inline — three small, sequential groups in one design system + one screen.

## 1. Width class

> verify: `./gradlew :composeApp:desktopTest`

- [x] 1.1 `AvalonWidthClass` + `fromWidth`, breakpoint tokens in `AvalonSizes`, `LocalWidthClass`, `MaterialTheme.widthClass`, `ProvideWidthClass` (BoxWithConstraints); `App()` wraps the nav host; `WidthClassTest` covers 359 / 599 / 600 / 839 / 840 dp

## 2. Two-pane game screen

> verify: `./gradlew :composeApp:desktopTest`

- [x] 2.1 `TwoPaneContent` molecule (two scrolling panes, centred under `wideContentMaxWidth`) and a render-based layout test that measures pane positions
- [x] 2.2 `GameContent` uses `TwoPaneContent` on `EXPANDED`, single column otherwise; render test writes phone / tablet / wide PNGs for the main phases and asserts the two-pane positions

## 3. Forms and docs

> verify: `./gradlew :composeApp:desktopTest` then `scripts`-equivalent CI gate (`:androidApp:assembleDebug`)

- [ ] 3.1 Render test: Login, Home, Lobby, Profile at 1024 dp stay centred and no wider than the content max width
- [ ] 3.2 `CLAUDE.md` design-system section mentions the width class; `docs/work-plan.md` annotated
