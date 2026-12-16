# Proposal

## Why

Board decision #34 (`openspec/changes/ship-friends-build/design.md`): when the app is reopened
it should put the player back into the game they were in. Today a killed app, an OS
process kill or a phone restart drops the player on Home with no memory of the lobby code, so
they have to ask the table for it and re-join by hand, mid-game.

This change delivers the Android/iOS slice of #34. Web rejoin by lobby code and guest rejoin by
nickname are out of scope: there is no web target yet and guest login does not exist yet.

## What Changes

- The app remembers the lobby code, and the username it belongs to, when the player creates or
  joins a lobby.
- On start, after a stored login is restored, the app asks the server (existing
  `GET /game/{lobbyCode}` only) whether that lobby is still running for this user:
  - lobby not started and the player is in it → open the lobby screen;
  - game started, no winner yet, and the player is in it → open the game screen;
  - anything else (lobby gone, player not in it, game finished, code stored by another user) →
    forget the code silently and start on Home as today.
- The remembered code is forgotten when the player leaves the finished game's end screen, when
  they leave a lobby, and on logout.
- No server changes, no new endpoints.

## Capabilities

### New Capabilities
- `game-rejoin`: remembering the player's current lobby on the device and returning them to it
  when the app starts again.

### Modified Capabilities
(none)

## Impact

- `:core:domain`: new `RejoinRepository` contract and `RejoinTarget` model.
- `:core:data`: new active-lobby storage on the existing encrypted `Settings` (the store that
  already holds the auth token), `RejoinRepositoryImpl`, `AuthRepositoryImpl.logout` also clears
  the remembered lobby, Koin wiring.
- `:composeApp`: start-destination resolution gains the rejoin step, `HomeViewModel` remembers the
  code, `App.kt` navigation forgets it on lobby leave / game exit and performs the initial
  navigation into the lobby or game.
- Untouched on purpose: the game-state polling path (`GameRepositoryImpl.observeGameInfo`,
  `GameViewModel`, `LobbyViewModel`'s poll loop), which the parallel SSE lane is replacing.
