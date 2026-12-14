# Design

## Decisions from the board

Copied verbatim from `openspec/changes/ship-friends-build/design.md`:

- Decision: Újranyitáskor automatikusan visszakerül a játékba ("Androidon és iOS-en jó lenne ha megjegyezné a kódot és lehetőség lenne visszacsatlakozni ha még fut a játék. Szintén weben is de lobby code alapján is lehessen visszacsatlakozni mert akkor ha a böngésző záródik be akkor is működik. A Guest visszacsatlakozás izgalmas de szerintem ott pedig név alapján lehetne megoldani ugyanezt") — Matyi, 2026-12-05, project-board #34

This change implements only the Android/iOS part. The web and guest parts wait for a web target
and for guest login.

## Context

- Persistent key-value storage already exists: `SecureSettingsFactory.create()` returns a
  multiplatform-settings `Settings` (EncryptedSharedPreferences on Android, Keychain on iOS, JVM
  Preferences on desktop) and `SecureSettingsTokenStorage` keeps the JWT and username in it. No new
  dependency is needed.
- The server's `GET /game/{lobbyCode}` returns the lobby's `Info` object both before and after the
  game starts (avalon-spring `GameService.getGameInfo` → `lobbyByCode(code).info`). `Info` carries
  `started`, `winner` and `playersName`, and `playersName` is the same list that
  `GET /lobby/{code}/playernames` returns. A missing lobby is a non-2xx response. So one existing
  call decides the whole question; no endpoint is missing.
- Start-up already waits on an async check (`resolveStartDestination` behind a
  `FullScreenLoading`). The rejoin check extends that step.
- A parallel lane (`feat/game-state-sse-client`) replaces the game-state polling. This change must
  not edit `GameRepositoryImpl`, `GameViewModel` or `LobbyViewModel`.

## Goals / Non-Goals

**Goals:**
- Rejoin decided by one request, before the first screen is shown.
- Back navigation from a rejoined screen behaves as if the player came from Home.

**Non-Goals:**
- A "Rejoin?" prompt. The board decision and the task both say go straight in.
- Rejoin after the session expired mid-game (a 401 during the check behaves like any other
  expired session today).
- Web and guest rejoin.

## Decisions

### D1 — One `RejoinRepository` in the domain, storage behind it in data
`:core:domain` gets `RejoinRepository { remember(code); forget(); findRejoinTarget(): RejoinTarget? }`
and `RejoinTarget` (`Lobby(code)` / `Game(code)`). `:core:data` implements it on an
`ActiveLobbyStorage` (interface + `Settings` implementation, same shape as `TokenStorage`) and on
the `GameRepository.getGameInfo` contract.

Alternative considered: put the decision logic in a composeApp ViewModel. Rejected because the
"is it still running" rules are data rules (they read server state and own the stored code), and
the data-layer test seam is where the other repositories are tested.

### D2 — Store in the existing encrypted `Settings`, bound once in Koin
A `single<Settings>` is created from `SecureSettingsFactory` and shared by `TokenStorage` and
`ActiveLobbyStorage`, under separate keys (`active_lobby_code`, `active_lobby_username`).
`TokenStorage.clear()` removes only its own keys, so the two stores stay independent.

Alternative considered: a second, unencrypted settings file. Rejected — it adds a platform
factory per target for no gain; the lobby code is low-value but harmless to encrypt.

### D3 — Logout clears it in `AuthRepositoryImpl.logout`
Logout is already one data-layer call; adding the clear there means every logout path (Home,
Profile, a future one) gets it. Session expiry (401) does **not** clear it: the code is bound to a
username, so logging back in as the same player can still rejoin.

### D4 — The decision table
`findRejoinTarget()`:
1. Nothing stored → `null`, no request.
2. Stored for a different username than the logged-in one → clear, `null`, no request.
3. `getGameInfo(code)`:
   - success, player not in `players` → clear, `null`
   - success, `started` and `winner != NOT_DECIDED` → clear, `null`
   - success, `started` → `Game(code)`
   - success, not started → `Lobby(code)`
   - failure `NOT_FOUND`, `CONFLICT`, `BAD_REQUEST`, `FORBIDDEN` → clear, `null` (the server says
     no)
   - any other failure (no internet, timeout, 5xx, 401, unknown) → keep, `null` (we don't know)

### D5 — Time limit at the call site
`resolveStartDestination` wraps the rejoin check in `withTimeoutOrNull(5.seconds)`. The HTTP
client's own limits are 10 s connect / 30 s request, which is too long to hold the loading
screen. A timeout keeps the code (treated as "don't know"). A thrown exception from the check is
also treated as Home, matching the existing "a failing session check must not crash start" rule.

### D6 — Navigation: start on Home, then navigate once
The `NavHost` start destination stays `HomeRoute`; when the start resolution returns a rejoin
target, a one-shot effect navigates to `LobbyRoute(code)` or `GameRoute(code)` with Home below it.
This gives the same back stack as a normal join, so the lobby's `popBackStack()` on leave and the
game's "Back to home" work unchanged. The effect is guarded by a `rememberSaveable` flag so a
restored back stack is not pushed a second time.

### D7 — Who remembers and who forgets
- `HomeViewModel` calls `remember(code)` after a successful create or join, before emitting
  `EnterLobby` (unit-testable, and Home is the only entry point into a lobby).
- `App.kt` calls `forget()` in the lobby's `onLeft` and the game's `onExit` callbacks. Doing it at
  the nav layer keeps `LobbyViewModel` and `GameViewModel` untouched for the SSE lane. `onExit` is
  only reachable from the end screen, i.e. a game with a winner.

### D8 — No new strings
Rejoin is silent: it reuses the existing loading screen and shows no message when a code is
dropped. No user-visible text is added. (The KMP app has no string resource files yet; every
screen uses literals.)

## Risks / Trade-offs

- [The SSE lane changes or removes `GameRepository.getGameInfo`] → the rejoin check depends only on
  the one-shot `getGameInfo` contract, not the polling flow; if the lane renames it, the conflict
  is a one-line call-site change in `RejoinRepositoryImpl`.
- [Player killed the app on the end screen of a finished game but the table pressed Play again
  meanwhile] → the next start sees `winner == NOT_DECIDED` again with the player listed, so it
  rejoins the new game. That is the desired outcome.
- [Process killed while start resolution is in flight] → the code is untouched until the server
  answers, so nothing is lost.
- [401 during the check] → the session-expired event is emitted before the nav graph listens, so
  the app lands on Home with a dead token, same as today with an expired stored token. Not made
  worse by this change.
