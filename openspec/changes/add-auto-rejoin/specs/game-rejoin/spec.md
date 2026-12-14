# Spec Delta

## Purpose

Remembers on the device which lobby the logged-in player is in, so that reopening the app after it
was closed or killed puts them straight back into that lobby or game while it is still running.

## ADDED Requirements

### Requirement: The current lobby is remembered for the logged-in player
When the player creates a lobby or joins one successfully, the app SHALL store that lobby code on
the device together with the username of the logged-in player. A later create or join SHALL
replace the stored code.

#### Scenario: Player joins a lobby
- **WHEN** player "arthur" joins lobby "ABCD" successfully
- **THEN** lobby code "ABCD" is stored for "arthur"

#### Scenario: Player creates a lobby
- **WHEN** player "arthur" creates a lobby and the server returns code "WXYZ"
- **THEN** lobby code "WXYZ" is stored for "arthur"

#### Scenario: Join fails
- **WHEN** a join request fails
- **THEN** the stored lobby code is unchanged

### Requirement: Reopening the app returns the player to a running lobby or game
On start, after a stored login is restored, if a lobby code is stored for the logged-in player
the app SHALL ask the server for that lobby's state and SHALL open the lobby screen when the game
has not started, or the game screen when it has started and has no winner, provided the player is
listed in that lobby.

#### Scenario: Stored lobby is waiting for players
- **WHEN** the app starts logged in as "arthur" with "ABCD" stored, and the server reports lobby "ABCD" not started with "arthur" among its players
- **THEN** the app opens the lobby screen for "ABCD"

#### Scenario: Stored game is in progress
- **WHEN** the app starts logged in as "arthur" with "ABCD" stored, and the server reports "ABCD" started, with no winner, with "arthur" among its players
- **THEN** the app opens the game screen for "ABCD"

#### Scenario: Back from a rejoined screen
- **WHEN** the player leaves a lobby or game screen that was opened by rejoin
- **THEN** the player lands on Home

#### Scenario: Nothing stored
- **WHEN** the app starts logged in with no lobby code stored
- **THEN** the app starts on Home and no lobby state is requested

### Requirement: A lobby that is no longer running for the player is forgotten silently
If the server reports the stored lobby does not exist, has a winner, or does not list the player,
or the stored code belongs to a different username, the app SHALL delete the stored code, start on
Home and show no message.

#### Scenario: Stored game has finished
- **WHEN** the server reports the stored lobby's game has a winner
- **THEN** the stored code is deleted and the app starts on Home without a message

#### Scenario: Stored lobby no longer exists
- **WHEN** the server answers the stored lobby's state request with not found
- **THEN** the stored code is deleted and the app starts on Home without a message

#### Scenario: Player is no longer in the lobby
- **WHEN** the server's player list for the stored lobby does not contain the logged-in player
- **THEN** the stored code is deleted and the app starts on Home

#### Scenario: Code stored by another account
- **WHEN** the stored code belongs to "merlin" and the app starts logged in as "arthur"
- **THEN** the stored code is deleted, no lobby state is requested, and the app starts on Home

### Requirement: An unanswered rejoin check keeps the code and does not block start
If the lobby state cannot be determined (no connection, server error, timeout), the app SHALL
start on Home and SHALL keep the stored code so the next start tries again. The check SHALL NOT
delay start by more than a few seconds.

#### Scenario: Server unreachable
- **WHEN** the lobby state request fails because there is no internet connection
- **THEN** the app starts on Home and the stored code is kept

#### Scenario: Server does not answer in time
- **WHEN** the lobby state request has not answered within the rejoin time limit
- **THEN** the app starts on Home

### Requirement: The remembered lobby is forgotten when the player is done with it
The app SHALL delete the stored lobby code when the player leaves the end screen of a finished
game, when the player leaves a lobby, and on logout.

#### Scenario: Leaving the end screen
- **WHEN** the player chooses Back to home on the end screen of a game with a winner
- **THEN** the stored lobby code is deleted

#### Scenario: Leaving the lobby
- **WHEN** the player leaves the lobby screen
- **THEN** the stored lobby code is deleted

#### Scenario: Logout
- **WHEN** the player logs out
- **THEN** the stored lobby code is deleted along with the session
