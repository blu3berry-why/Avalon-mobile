# Tasks

Gate: `export LC_ALL=C.UTF-8; ./gradlew :core:domain:desktopTest :core:data:desktopTest :composeApp:desktopTest :androidApp:assembleDebug`
(run with the sandbox disabled, see `docs/dev-env-gotchas.md`).

## 1. API slice and data layer

- [x] 1.1 Replace `SingleVote` with `VoteRequest { uservote (required), username (optional) }` on `/game/{lobbyCode}/vote` and `/game/{lobbyCode}/adventureVote` in `core/data/openapi/avalon-api.json`, and switch `GameRepositoryImpl` to `VoteRequest` (still filling `username`); verify `:core:data:compileKotlinDesktop` succeeds against the regenerated client
- [x] 1.2 Add `GameRepositoryImplTest` cases: the team-vote and quest-vote request bodies carry `uservote` and the caller's `username` on the right paths, and a `/character` response with `ARNOLD` and an empty `sees` maps to `Role.ARNOLD` (good, sees no one); verify they pass in `:core:data:desktopTest`

## 2. Assassin phase (ViewModel)

- [x] 2.1 Replace `GuessMerlin` with `SelectGuessTarget` / `ConfirmGuess`, add `guessTarget` and `guessCandidates` to `GameState`; verify new `GameViewModelTest` cases for candidates, pick-then-confirm, change of mind, confirm without a pick, send-once, and a failed guess keeping the selection

## 3. End of game and Play again (ViewModel)

- [x] 3.1 Add `EndReason` derivation to `GameState`; verify `GameViewModelTest` cases for assassin found Merlin, assassin missed, and decided on quests
- [x] 3.2 Inject `LobbyRepository` into `GameViewModel` (Koin wiring included) and add `PlayAgain`: sends one start for the lobby, disabled while in flight, 409 swallowed, other errors shown; verify `GameViewModelTest` cases for each
- [x] 3.3 Detect a new game in `onInfo` (winner cleared, or fewer decided quests) and reset role, role visibility, cast flags and selections; verify `GameViewModelTest` cases for both detection rules, including the new role being fetched

## 4. Game screen

- [x] 4.1 Rebuild the assassin section (candidate rows, "Name as Merlin" confirm, "The assassin is choosing…" for others), the end section (winner, how decided, own role revealed, players, Play again, Back to home) and the role section (`Role.displayName`, Arnold first-king hint) from existing atoms/molecules; verify `:composeApp:desktopTest` including `DesignSystemConventionsTest`

## 5. Integration

- [ ] 5.1 Run the gate with the test tasks actually executed (not UP-TO-DATE / FROM-CACHE); verify `BUILD SUCCESSFUL` and the new test cases in `build/test-results`
- [ ] 5.2 Run `openspec validate assassin-and-play-again` and confirm it passes

## Workflow follow-up

- Owed: a backend role-reveal endpoint so the end screen can list every player's role (needs an avalon-spring change).
- Owed: once `fix-assassin-endgame` is deployed, stop sending `username` in vote bodies and drop the domain parameter.
- Owed: a device run of a full game through the assassin guess and Play again against the new backend (roadmap M1-8).
- Archive the change after review and merge.
