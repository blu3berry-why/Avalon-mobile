# Proposal

## Why

Every screen is one centred column, capped at 360 dp (`contentMaxWidth`). On a phone that is
right. On a tablet or the desktop window it leaves two thirds of the screen empty, and the game
screen — the one screen people stare at for an hour — pushes the quest track, the role card and
the phase card into a single long scroll even when there is room to show them side by side.
Roadmap M3-1 (board item 85) asks for a phone / tablet / wide layout. The web target (item 86)
builds on it, because a browser window is any width.

## What Changes

- A width class (`COMPACT` < 600 dp, `MEDIUM` < 840 dp, `EXPANDED` otherwise — the Material
  window-size breakpoints) in `:core:designsystem:foundation`, provided once at the root of
  `App()` from the real available width, readable as `MaterialTheme.widthClass`.
- A `TwoPaneContent` molecule: two scrolling panes side by side, centred under a wide max width.
- The game screen shows its status pane (quest track + role card) and its phase pane (the card
  for the current phase) side by side on `EXPANDED`, and keeps today's single column on
  `COMPACT` and `MEDIUM`.
- Form screens (Login, Register, Home, Lobby, Profile) stay one centred column on every width;
  a render test covers each width so a later change cannot silently stretch them.
- Render tests for phone, tablet and wide widths write PNGs next to the existing phone shots.

## Out of scope

- Navigation rails or drawers: there is one flow, no top-level destinations.
- Landscape-specific phone layouts beyond what the width class already gives.
- Fonts, art, restyle (deferred by decision #35).
- Web target (item 86) and iOS (item 87).

## Impact

`:core:designsystem:foundation`, `:core:designsystem:molecules`, `:composeApp` game screen.
No domain, data or server change.
