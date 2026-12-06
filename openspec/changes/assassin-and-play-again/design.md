# assassin-and-play-again — design

## Context

See proposal.md for why. The backend contract this follows is avalon-spring's
`fix-assassin-endgame` change (Avalon-Boardgame-with-Kubernetes, `openspec/changes/fix-assassin-endgame`),
read-only here. Facts from it that shape this design:

- `Info` gained **no** fields. The assassin phase is derived
  (`winner == NOT_DECIDED && goodScores >= 3 && !assassinHasGuessed`), which `GameState.phase`
  already does. The guessed name is not stored or returned.
- No endpoint returns other players' roles. `/game/{code}/character` returns the caller's only.
- `/lobby/{code}/start` has no identity check: any caller may start a lobby whose game has a winner.
  It resets `Info` in place (same lobby code, round 1, new roles) and returns 409 for a game in progress.
- `/vote` and `/adventureVote` take `VoteRequest(uservote, username?)`; `username` is ignored.

App side: `GameViewModel` polls `observeGameInfo` every 2 s and fetches the character once, when
it is still `null`. There is no string resource system; every screen uses literals.

## Goals / Non-Goals

**Goals:**
- Every new state is reachable from the ViewModel alone, so each is pinned by a ViewModel test.
- Play again needs no navigation: the game screen keeps polling the same lobby and resets itself.

**Non-Goals:**
- Showing other players' roles (no backend endpoint; see proposal Out of scope).
- Introducing Compose resources for strings.
- Compose UI tests (work plan Phase 6).

## Decisions

1. **Pick, then a Confirm button; no dialog.** The assassin taps a candidate row to select it
   (single selection, tap again to replace) and presses "Name as Merlin". State carries
   `guessTarget: String?`; actions are `SelectGuessTarget(player)` and `ConfirmGuess`. This
   replaces the old one-tap `GuessMerlin(player)`. *Alternative:* a `ConfirmDialog` on top of the
   pick. Rejected: the pick plus the button is already two deliberate steps, and a dialog adds a
   third state for no extra safety.
2. **Candidates are computed in `GameState`** (`guessCandidates = players - self - character.sees`),
   not in the composable, so the test pins them. The assassin cannot tell Oberon from good (Oberon is
   hidden from evil), so Oberon is a candidate. That matches the board game.
3. **The end screen's "how decided" is derived** from `winner` + `assassinHasGuessed`, as an
   `EndReason` enum on `GameState` (`ASSASSIN_FOUND_MERLIN`, `ASSASSIN_MISSED`, `QUESTS`). No server
   field is needed.
4. **Play again lives in `GameViewModel`, which gains a `LobbyRepository`.** *Alternative:* navigate
   back to the lobby screen and start from there. Rejected: everyone else is on the game screen, and
   the lobby screen only routes into the game on its own `start` or a `started` probe at entry. Staying
   on the game screen keeps every device on one polling loop.
5. **A 409 from Play again is swallowed.** It means another player won the race. The new game shows
   up on the next poll. Every other failure goes to the usual error snackbar.
6. **New-game detection in `onInfo`**: a poll is a new game when it has no winner and either the
   previous poll had a winner or fewer quests are decided than in the previous poll. The second
   clause covers a device that missed the end-of-game poll. On a new game the ViewModel resets
   `character`, `roleVisible`, all `*Cast` flags, `selectedTeam` and `guessTarget`. The existing
   "fetch the character while it is null" rule then fetches the new role. *Alternative:* re-fetch the
   character on every poll. Rejected: one extra request per player every 2 s, all game long.
7. **The vote body follows the new contract, but the app still sends `username`.** The OpenAPI slice
   replaces `SingleVote` with `VoteRequest` (`uservote` required, `username` optional), matching the
   new server. The app keeps filling `username` with the logged-in player's name, because the
   deployed server predates `fix-assassin-endgame` and still requires it. The new server ignores it.
   *Alternative:* stop sending `username`. Rejected for now: until the backend change is deployed,
   every vote from a new app build would fail with 400. Dropping it (and the domain parameter) is a
   follow-up once the backend is live.
8. **Strings stay as literals in `GameScreen`**, matching every other screen. A resource system is a
   separate, app-wide change.
9. **Role names come from one `Role.displayName` helper** in the game package, used by the role
   section and the end screen. Arnold gets a one-line ability hint there too.

## Risks / Trade-offs

- [Other players' roles are not shown at the end] → At one table (board #31) players reveal their own
  screens, and the end screen shows each player their own role without the toggle. A backend
  role-reveal endpoint is the follow-up.
- [The guess, the Play again start or a poll can race the state] → The server is the source of truth.
  A rejected guess keeps the selection for a retry. A lost Play-again race is silent. The poll always
  wins.
- [New-game detection misfires if a poll arrives with fewer decided quests for any other reason] → The
  server never un-decides a quest within a game, so only a restart produces that.

## Migration Plan

Client-only, and safe in either deploy order for voting (decision 7). The assassin phase and Play
again need the `fix-assassin-endgame` backend. Against the old server, good's third success still
ends the game at once, and Play again gets a 409 that surfaces as an error. Rollback is the previous
app build.
