# Spec Delta

## Purpose

Defines what the app shows between launch and its first real screen, and how the start screen
is chosen when the stored-session check succeeds or fails.

## ADDED Requirements

### Requirement: Loading screen during the session check
While the app checks for a stored session, it SHALL show a loading screen instead of a blank
window.

#### Scenario: Cold start
- **WHEN** the app launches and the session check has not completed
- **THEN** a loading indicator is shown

### Requirement: Start screen follows the session check
The app SHALL start on Home when a stored session exists and on Login otherwise. If the session
check fails with an error, the app SHALL treat the player as logged out and start on Login.

#### Scenario: Stored session
- **WHEN** the session check reports a stored session
- **THEN** the app starts on Home

#### Scenario: No stored session
- **WHEN** the session check reports no stored session
- **THEN** the app starts on Login

#### Scenario: Session check throws
- **WHEN** the session check fails with an error
- **THEN** the app starts on Login instead of crashing or staying on the loading screen
