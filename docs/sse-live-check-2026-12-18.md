# Live check: game-state SSE stream through Traefik (2026-12-18)

Roadmap item 59, owed by `openspec/changes/add-game-state-sse-client/tasks.md`. Read-only run against
`https://avalon.blu3berry.com` with a throwaway guest session (`POST /guest`), one lobby created
(`POST /lobby/create`), joined and left again. No game state was changed.

## Result: the deployed server does not serve the stream yet

| Probe | Expected (contract) | Observed |
|---|---|---|
| `GET /game/{code}` on the new lobby, bearer token | 200 `Info` | 200, `Info` JSON |
| `GET /game/{code}/stream`, `Accept: text/event-stream`, bearer token | 200 `text/event-stream`, a `state` event on connect | **404, empty body** (HTTP/2, via Cloudflare) |
| Same without `Accept` | n/a | 404 |
| `GET /game/{code}/stream` without token | 401 | 401 |
| `GET /game/{code}/stream` with garbage token | 401 | 401 |
| `GET /game/zzzzzz/stream` (unknown lobby) | 404 | 404 |

The 401 path through the gateway works (forward-auth rejects before the route is resolved). An existing
lobby and an unknown lobby both give an identical empty 404 on `/stream`, while `GET /game/{code}` on
the same lobby is 200, so the route itself is missing from the running avalon-spring build. Most
likely the deployed image predates the server's `game-state-sse` change.

## What this means for the client

- The client behaves as designed for this case (design decision 4): 404 on `/stream` is an event-less
  failure, and after 4 of them the subscription falls back to the 2 s poll loop. Nothing breaks, but
  there is also no push yet.
- **Not verified, still owed:** stream not buffered by Traefik, the 15 s `:heartbeat` passing through,
  and the 30 min server close. These need a server build that serves `/stream`.

## Next step for the owner

Deploy an avalon-spring build that includes `GET /game/{lobbyCode}/stream` (see the server's
`docs/game-state-sse.md`), then re-run this check:

```bash
B=https://avalon.blu3berry.com
T=$(curl -s -X POST $B/guest -H 'Content-Type: application/json' -d '{"nickname":"sseprobe"}' | jq -r .token)
C=$(curl -s -X POST $B/lobby/create -H "Authorization: Bearer $T" | jq -r .code)
curl -sN --max-time 45 -H "Authorization: Bearer $T" -H 'Accept: text/event-stream' $B/game/$C/stream
curl -s -X POST $B/lobby/$C/leave -H "Authorization: Bearer $T"
```

Expect a `state` event immediately (not after a buffer flush) and a `:heartbeat` line roughly every 15 s.
