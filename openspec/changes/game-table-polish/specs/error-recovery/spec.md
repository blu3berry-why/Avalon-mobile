# Spec Delta

## Purpose

Defines how screens surface failures to players at the table: every error can be dismissed,
expires on its own, offers a retry where retrying is meaningful, and no screen loads forever.

## ADDED Requirements

### Requirement: Errors are dismissible and auto-expiring
Every screen SHALL show a failure as a transient message that the player can dismiss and that
disappears on its own. Dismissing or expiry SHALL clear the error from screen state, so the same
failure happening again is shown again.

#### Scenario: Player dismisses an error
- **WHEN** a failure message is shown and the player dismisses it
- **THEN** the message disappears and the screen state holds no error

#### Scenario: The same failure happens twice
- **WHEN** an error was dismissed and the same kind of failure occurs again
- **THEN** the message is shown again

### Requirement: Retry where retrying is meaningful
A failure message SHALL offer Retry when re-running the failed request is the useful next step:
creating or joining a lobby on Home, the lobby-settings fetch in Lobby, and the initial profile
load in Profile. Retry SHALL re-run the request that failed.

#### Scenario: Retry a failed lobby join
- **WHEN** joining a lobby fails and the player taps Retry
- **THEN** the join is sent again with the same code

#### Scenario: Retry a failed create
- **WHEN** creating a lobby fails and the player taps Retry
- **THEN** a new create request is sent

#### Scenario: Retry the lobby settings fetch
- **WHEN** the first settings fetch in a lobby fails and the player taps Retry
- **THEN** settings are fetched again and shown on success

#### Scenario: Retry the profile load
- **WHEN** the initial profile load fails and the player taps Retry
- **THEN** the profile is loaded again and shown on success

#### Scenario: Action failures offer no retry
- **WHEN** a login, registration, settings save, lobby start or game action fails
- **THEN** the message is dismissible but offers no Retry, because the player re-submits with the same control

### Requirement: No screen loads forever
A screen SHALL leave its loading state whenever its load completes, fails or cannot start.

#### Scenario: Profile without a stored username
- **WHEN** the profile screen opens and no username is stored
- **THEN** the loading state ends and the session is logged out

#### Scenario: Lobby before the first player list
- **WHEN** the lobby screen opens and the first player list has not arrived yet
- **THEN** a loading indicator is shown in place of the player list, and replaced by the list when it arrives
