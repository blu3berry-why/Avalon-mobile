# Spec Delta

## Purpose

Defines the layered design system (tokens → atoms → molecules → screens) that every screen is
built from, so a later visual restyle changes the design layer only and never screen code.

## ADDED Requirements

### Requirement: Style values come only from design tokens
Colour, typography, spacing, shape and size values SHALL be defined only in the design-system
token layer. Screen code SHALL reference tokens and MUST NOT contain colour, shape or `dp`
literals.

#### Scenario: Screen file with a colour literal fails the build
- **WHEN** a screen source file outside the design-system modules contains a `Color(0x…)` literal
- **THEN** the convention test fails and names the file and the token to use instead

#### Scenario: Screen file with a dp literal fails the build
- **WHEN** a screen source file outside the design-system modules contains a literal such as `24.dp`
- **THEN** the convention test fails and names the file

#### Scenario: Shape literal fails the build
- **WHEN** a source file outside the design-system modules contains `RoundedCornerShape(<number>…)`
- **THEN** the convention test fails

### Requirement: Layers depend only downward
Atoms SHALL depend only on tokens; molecules SHALL depend only on atoms and tokens; screens SHALL
depend on molecules, atoms and tokens. A lower layer MUST NOT depend on a higher one.

#### Scenario: Atom cannot use a molecule
- **WHEN** an atom references a molecule
- **THEN** compilation fails because the atoms module does not depend on the molecules module

### Requirement: Screens use design-system components for interactive controls
Screen code SHALL build buttons, text fields, switches, checkboxes, progress indicators,
dividers, dialogs, snackbars and scaffolds from design-system atoms and molecules, not from raw
Material components. Plain text and layout primitives MAY be used directly.

#### Scenario: Raw Material button in a screen fails the build
- **WHEN** a screen source file imports a raw Material control such as `androidx.compose.material3.Button`
- **THEN** the convention test fails and points to the matching design-system atom

### Requirement: v1 looks stay plain
The token layer SHALL keep Material defaults plus the existing Avalon-blue seed palette, with
light and dark variants. Role art, custom fonts and a launcher icon are not part of v1.

#### Scenario: Theme follows the system dark mode
- **WHEN** the device is in dark mode
- **THEN** screens render with the dark token palette
