# Spec Delta

## Purpose

The app adapts its layout to the width it is given: one column on phones, side by side panes on
the game screen when there is room.

## ADDED Requirements

### Requirement: Width class from available width
The app SHALL classify the available window width as `COMPACT` below 600 dp, `MEDIUM` from
600 dp to below 840 dp, and `EXPANDED` from 840 dp, and make the class available to every screen.

#### Scenario: Phone
- **WHEN** the available width is 360 dp
- **THEN** the width class is `COMPACT`

#### Scenario: Breakpoints are inclusive on the larger class
- **WHEN** the available width is exactly 600 dp, or exactly 840 dp
- **THEN** the class is `MEDIUM`, respectively `EXPANDED`

### Requirement: Game screen uses two panes when expanded
On an `EXPANDED` width the game screen SHALL show the quest track and role card in one pane and
the current phase content in a second pane, side by side. On `COMPACT` and `MEDIUM` it SHALL
show them in one column as before. The action bar and top bar are unchanged.

#### Scenario: Wide window
- **WHEN** the game screen is shown at 1024 dp width
- **THEN** the quest track and the phase card are laid out side by side

#### Scenario: Phone
- **WHEN** the game screen is shown at 360 dp width
- **THEN** the quest track is above the phase card in one column

### Requirement: Forms stay one column
Login, Register, Home, Lobby and Profile SHALL remain a single centred column no wider than the
content max width at every width class.

#### Scenario: Login on a wide window
- **WHEN** the login screen is shown at 1024 dp width
- **THEN** its controls are no wider than the content max width and are centred
