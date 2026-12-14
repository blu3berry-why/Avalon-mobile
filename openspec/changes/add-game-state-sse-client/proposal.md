# Proposal

## Why

The game screen learns about other players' moves by polling `GET /game/{lobbyCode}` every 2 s,
so every table move shows up on the other phones up to 2 s late, and each open game costs a
request every 2 s per player. Board decision #39 (in `openspec/changes/ship-friends-build/design.md`,
"Decision: SSE for game state, actions stay HTTP") replaces the polling with a server-sent
event stream. The server side now exists (`GET /game/{lobbyCode}/stream`, contract in the
avalon-spring repo's `docs/game-state-sse.md`), so the client can switch over.

This change is the client half of #39 only. It does not propose or apply the
`ship-friends-build` umbrella change (web target, guest login, rejoin).

## What Changes

- The live game state is pushed: the app subscribes to the game-state stream and each `state`
  event replaces the game state the game screen shows, through the same mapping the poll
  result used.
- On a dropped stream the app reconnects with a short, capped backoff and re-fetches the full
  state with the existing `GET /game/{lobbyCode}` on every reconnect.
- If the stream keeps failing (server too old for the endpoint, a gateway that buffers the
  stream), the app falls back to the existing 2 s polling so the game stays playable. One
  clearly named switch also turns the stream off entirely.
- An expired session on the stream is handled like an expired session on the poll: the
  session-expired event is raised once and the subscription ends.
- Actions (start, team pick, votes, assassin guess) stay plain HTTP calls. Unchanged.

Out of scope: the lobby screen's own player-list polling and the lobby/join/rejoin flow
(another lane owns it); fetching the character from the stream (the stream carries no role
data, the existing `GET /character` fetch stays); the web target.

## Capabilities

### New Capabilities

- `game-state-sync`: how the app keeps the game screen's state current with the server — push
  subscription, reconnect and re-fetch, fallback to polling, and session expiry on the live
  channel.

### Modified Capabilities

None. No main spec covers game-state polling today.

## Impact

- `:core:data`: `GameRepositoryImpl.observeGameInfo` changes from a poll loop to a stream
  subscription with a polling fallback; a new stream source built on Ktor client SSE (part of
  `ktor-client-core`, no new dependency); a second `HttpClient` for the stream with the same
  bearer-token interceptor; Koin wiring in `CoreDataModule`.
- `:core:domain`: KDoc on `GameRepository.observeGameInfo` only; the interface is unchanged,
  so `:composeApp` callers see no API change.
- Server: needs avalon-spring with the stream endpoint. Older servers keep working through the
  polling fallback.
- Gateway: the Traefik ForwardAuth path must not buffer `text/event-stream`; not yet verified
  (owed live check).
