# Spec Delta

## Purpose

Visual identity (display font, role art) enters through the design-system foundation and one
molecule slot, so screens stay free of style values.

## ADDED Requirements

### Requirement: Display typography uses Cinzel
`AvalonTheme` SHALL set the display, headline and title text styles to the bundled Cinzel font.
The font file SHALL be a resource of the foundation module, and no other module SHALL name it.

#### Scenario: Headline style carries the Cinzel family
- **WHEN** `AvalonTheme` is composed
- **THEN** `MaterialTheme.typography.headlineSmall.fontFamily` is the Cinzel family, and `bodyMedium.fontFamily` is not

### Requirement: Every role has art
Every `Role` SHALL map to an image resource in the app; the mapping SHALL be exhaustive.

#### Scenario: All roles resolve to a drawable
- **WHEN** the mapping is evaluated for each `Role` entry
- **THEN** it returns a resource and no entry throws

### Requirement: The role card can show the role's picture
`RoleCard` SHALL accept an optional art slot rendered when the role is revealed and nothing when it
is hidden, so a hidden role leaks no picture.

#### Scenario: Hidden card shows no art
- **WHEN** `RoleCard` is composed with `visible = false` and an art slot
- **THEN** the art slot is not composed
