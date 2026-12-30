# Proposal

## Why

Board decision #35 deferred the app's visual identity until the design-system layers existed;
they do (`game-table-polish`). The pre-migration `app/` had the Cinzel display font and per-role
art, and the rewrite dropped both: the role reveal prints a name in the Material default font.
Board item 82 (M4-1) brings them back, touching the foundation layer and the role card only.

## What Changes

- Cinzel Medium ships in `:core:designsystem:foundation` as a Compose resource and becomes the
  display / headline / title font of `AvalonTheme`. Body and label text keep the platform font.
- The nine role images are copied out of the legacy `app/` (read-only) into `:composeApp`'s
  `commonMain/composeResources/drawable`, downscaled to a card-sized width.
- `RoleCard` gets an optional `art` slot (molecules stay free of app resources); the game screen
  fills it with the role's picture on the card and on the end screen.
- Tests: every `Role` maps to an image resource; a render test shows the role card with art.

## Non-Goals

- A new launcher icon or app theme (done in board item 55, PR #20).
- Redrawing or replacing the art. The placeholder images stay placeholders.
- Bold / light Cinzel weights: the old app shipped one weight.

## Impact

Foundation (`Type.kt`, `AvalonTheme`), molecules (`RoleCard`), `:composeApp` game screen,
new resource directories, `libs.versions.toml` (Compose resources artifact).
