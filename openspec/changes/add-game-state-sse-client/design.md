# Design

## Decisions from the board

- Decision: SSE for game state, actions stay HTTP (follow-up to #37) — Matyi, 2026-12-05,
  project-board #39 (recorded in `openspec/changes/ship-friends-build/design.md`).

## Context

`GameRepositoryImpl.observeGameInfo` is a `flow { while(true) { GET; emit; delay(2 s) } }`
with `distinctUntilChanged`, stopping on `UNAUTHORIZED`. `GameViewModel` and nothing else
collects it (the lobby screen only calls `getGameInfo` once per tick of its own loop). The
`GameRepository` interface was written as the push seam ("D1"): callers see a `Flow`, so the
transport is repository-internal.

The server contract (avalon-spring `docs/game-state-sse.md`): `GET /game/{lobbyCode}/stream`,
`text/event-stream`; a `state` event carrying the same JSON body as `GET /game/{lobbyCode}`
(`Info`) is sent on connect and after every state change; `:heartbeat` comment every 15 s;
server closes after 30 min; no `Last-Event-ID` replay; 404 empty body for unknown lobbies;
the gateway injects the identity header from the bearer token.

The generated kmpgen `Api` client cannot stream, and the contract says not to use it for this.

## Goals / Non-Goals

**Goals:** stream on Android, iOS and desktop (all share `:core:data` commonMain); keep the
`GameRepository` interface and every caller unchanged; testable without a network via a fake
stream source.

**Non-Goals:** role/character via the stream; changing `GameViewModel`; lobby polling;
cross-pod fan-out (server-side concern).

## Decisions

1. **A small `GameStateSource` seam in `:core:data`.** `fun interface GameStateSource {
   fun states(lobbyCode: String): Flow<Info> }` — emits each decoded `state` payload,
   completes when the server closes the stream, throws on failure
   (`GameStateStreamRejected(status)` for an HTTP rejection). The repository owns reconnect,
   re-fetch and fallback; the source owns only the wire. Tests fake the source.
   *Alternative:* fake SSE bytes through `MockEngine` in every repository test — couples the
   reconnect tests to Ktor's SSE parser and makes "connection fails N times" awkward. One
   source-level desktop test covers the real Ktor path instead: OkHttp against a local JDK
   `HttpServer`, because `MockEngine` lacks `SSECapability` and SSE-capable engines build the
   session object themselves.

2. **Ktor client SSE (`io.ktor.client.plugins.sse`), on a dedicated `HttpClient`.** It ships in
   `ktor-client-core` 3.4.1, works on OkHttp (Android, desktop) and Darwin (iOS). The client is
   built with the same `createHttpClient` (same engine, same bearer-token interceptor) plus the
   `SSE` plugin; the stream request disables the 30 s request timeout and keeps the 30 s socket
   timeout, which with the server's 15 s heartbeat doubles as dead-connection detection. Logging
   for this client is headers-only so the logging plugin never tries to buffer an endless body.
   Only `event: state` is decoded (`AvalonJson`, `ignoreUnknownKeys`); comments and other
   event types are ignored.

3. **Reconnect loop in the repository.** Attempt 1 connects directly (its first event is the
   full state). Every later attempt first does `getGameInfo` (existing GET + mapping), emits it,
   then reconnects. Backoff before a reconnect: 1 s, 2 s, 5 s (capped), indexed by consecutive
   failures. A connection that delivered at least one event resets the failure count, so the
   30-minute server close reconnects after 1 s. Stream errors themselves are not emitted to
   observers; the re-fetch result is what the UI sees, which keeps the "error banner on a
   dropped read" behaviour of the poll era.

4. **Fallback after 4 consecutive event-less failures, sticky for the subscription.** Covers
   an old server (404 on `/stream`), and a buffering gateway (200, then no bytes until the 30 s
   socket timeout). Once fallen back, that collection polls until it is cancelled; the next
   time the game screen subscribes it tries the stream again. *Alternative:* periodically
   retry the stream from polling — more moving parts for a case (server upgraded mid-game)
   that a screen re-entry already covers.

5. **The switch: `GameRepositoryImpl.USE_GAME_STATE_STREAM`** (a `const` in the companion, fed
   to a `useStream` constructor parameter defaulting to it). Off → `observeGameInfo` is the
   old poll loop byte for byte. The automatic fallback calls the same poll function. Tests pass
   `useStream = false` for the polling tests.

6. **401 on the stream** (`GameStateStreamRejected(401)`) → `sessionManager.emit(SessionExpired)`,
   emit `Failure(UNAUTHORIZED)`, complete — same as the poll loop. Done in the repository so
   the source stays free of session concerns.

## Risks / Trade-offs

- [Traefik ForwardAuth buffers `text/event-stream`] → the fallback switches to polling after
  ~4 × 30 s socket timeouts; live check against the deployed gateway is owed.
- [Character fetch retried only on the next state change] → `GameViewModel` fetches the
  character while it is null on every emitted state; under polling that retried every 2 s,
  under the stream it retries on the next event. The server publishes `started` after roles are
  dealt, so the first fetch normally succeeds; a failed fetch recovers on the next move.
  Accepted, no ViewModel change.
- [Two HTTP clients on one engine] → both share the platform engine instance already shared by
  the game and auth clients; OkHttp/Darwin handle concurrent requests.

## Migration Plan

Ship the client; it works against old servers via the fallback. Rollback: set
`USE_GAME_STATE_STREAM = false`.
