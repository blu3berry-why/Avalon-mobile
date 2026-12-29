# Design

## Context

`ScreenContent` centres a column; children use `Modifier.contentWidth()` (max
`MaterialTheme.sizes.contentMaxWidth`, 360 dp). The game screen is the only screen with enough
content to benefit from a second column.

## Decisions

- **Width class, not device class.** Window width is what changes on tablets, split-screen,
  desktop windows and (later) browsers, so the class is derived from the available width at the
  root, via `BoxWithConstraints`, not from a platform API. One pure function
  `AvalonWidthClass.fromWidth(Dp)` carries the breakpoints and is unit-tested.
- **Provided as a CompositionLocal from `App()`.** Screens and molecules read
  `MaterialTheme.widthClass`; render tests provide a class directly.
- **Only the game screen goes two-pane.** Form screens keep their column: stretching a login form
  helps nobody.
- **Breakpoints live in `AvalonSizes`** (`mediumBreakpoint = 600.dp`, `expandedBreakpoint = 840.dp`,
  `wideContentMaxWidth = 1040.dp`), so the design-system convention test keeps `dp` literals out
  of screens.

## Assumptions (worker, reversible)

- Breakpoints follow the Material window-size classes (600 / 840 dp). Alternative: 720 / 1024 dp
  to keep small tablets in one column. Changing it is one constant.
- `MEDIUM` keeps the single column. Alternative: two panes from 600 dp. Chosen because a
  6-player grid in half of 600 dp gets cramped.
- No new dependency (`material3-adaptive`, `material3-window-size-class`): the logic is ~20
  lines and the library allowlist stays untouched.
