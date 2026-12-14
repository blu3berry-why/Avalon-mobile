# Tasks

## 1. Stream source

- [ ] 1.1 Add `GameStateSource` + `GameStateStreamRejected` and a Ktor SSE implementation (`KtorGameStateSource`) that decodes `state` events into `Info`, ignores other events, and maps an HTTP rejection to `GameStateStreamRejected(status)`; verify with a `MockEngine` test that serves a `text/event-stream` body (state events decoded, heartbeat/other events ignored, bearer header sent, 404 → rejected)
- [ ] 1.2 Let `createHttpClient` take a log level (default unchanged) and add `createGameStateStreamClient` (SSE plugin, headers-only logging); verify `HttpClientFactoryTest` still passes

## 2. Repository

- [ ] 2.1 Rewrite `GameRepositoryImpl.observeGameInfo` as stream subscription + reconnect with 1/2/5 s backoff + re-fetch on every reconnect + sticky fallback to the existing poll loop after 4 event-less failures + 401 handling, behind `USE_GAME_STATE_STREAM`; verify with fake-source tests: first event, later events, reconnect re-fetch, fallback to polling, 401 on stream, switch off makes no stream call
- [ ] 2.2 Keep the existing polling tests green by running them with `useStream = false`; update `GameRepository.observeGameInfo` KDoc to describe the stream

## 3. Wiring

- [ ] 3.1 Bind `GameStateSource` in `CoreDataModule` (stream client on the shared engine + token storage, `GAME_BASE_URL`) and pass it to `GameRepositoryImpl`; verify `:androidApp:assembleDebug` and `:composeApp:desktopTest` compile and pass

## 4. Verification

- [ ] 4.1 Run the gate `./gradlew :core:domain:desktopTest :core:data:desktopTest :composeApp:desktopTest :androidApp:assembleDebug` with tasks executed (not UP-TO-DATE/FROM-CACHE) and record the result

## Workflow follow-up

- Owed: live run against the deployed server through the Traefik gateway (stream not buffered, heartbeat passes, 401 path).
- Archive after review and merge (owner).
