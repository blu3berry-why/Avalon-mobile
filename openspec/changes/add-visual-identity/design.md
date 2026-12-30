# add-visual-identity — design

## Context

Plan: `docs/work-plan.md` Phase 3 (Identity). Shared assets go to Compose resources, not to
`androidApp`, so Android, iOS and desktop get them.

## Decisions

- Font lives in foundation (`composeResources/font/cinzel_medium.ttf`), so the type scale is the
  one place that names it. `Typography` needs a composable font loader, so
  `AvalonTypography` becomes `@Composable avalonTypography()` called from `AvalonTheme`.
- Role art lives in `:composeApp` (not in molecules): the molecule takes `art: (@Composable () -> Unit)?`,
  the screen supplies it. The layering test already forbids molecules from importing app code.
- `Role.artRes()` in `:composeApp` is an exhaustive `when`, so a new role fails to compile
  until it has art.

## Assumptions (worker, reversible)

- Cinzel stays Medium-only and is applied to display / headline / title styles. Alternative:
  also label styles, or add Bold. One edit in `Type.kt`.
- Images are downscaled to 480 px wide to keep the repo small; the originals are up to 6.5 MB.
  Alternative: copy the originals untouched. The legacy files remain in git history either way.
- Only the `*_c.png` (card) variants are copied; `good.png`, `evil.png`, `neutral.png`,
  `morgana.png` and `background.png` are not used by any current screen.
- Roles with no `_c` image of their own (`PERCIVAL`, `ARNOLD`, `ASSASSIN`, `MORDRED`, `OBERON`) use
  the `*_placeholder_c.png` files; `SERVANT_OF_ARTHUR` / `MINION_OF_MORDRED` use their own.
- The Compose resources artifact is added with the plugin accessor `compose.components.resources` (as
  Re-Claw does), not as a catalog coordinate: with a pinned `1.8.2` coordinate the plugin's
  `generateResClass = auto` stops generating `Res`. The foundation, atoms and molecules scripts also
  declare `compose.runtime` explicitly, because without it their `compileCommonMainKotlinMetadata`
  lost the Compose runtime once the resources artifact was on the classpath. Alternative: a
  convention-plugin line for every CMP library.
- Resource classes get explicit packages (`...foundation.resources`, `hu.blu3berry.avalon.resources`)
  instead of the plugin default, so the import is stable if the module path changes.
