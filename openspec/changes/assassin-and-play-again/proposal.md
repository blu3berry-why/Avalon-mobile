# Proposal

## Why

The backend change `fix-assassin-endgame` (avalon-spring) makes a game end properly: after
good's third successful quest the game waits in an assassin phase, only the assassin may guess,
the guess decides the winner, and a finished lobby can be started again with last game's Arnold
as first king. The app has a one-tap guess with no confirmation, a bare "Good/Evil wins" end
screen with no way to continue, and no way to reach Arnold's ability. To play a full evening at
one table (board #31), the app has to finish a game cleanly and start the next one.

## What Changes

- **Assassin phase**: the assassin picks one player from the candidates (everyone except
  themself and the evil players they can see) and then confirms; nothing is sent until the
  confirm. Everyone else sees "The assassin is choosing…".
- **End of game**: the end screen shows the winner, how it was decided (assassin found Merlin,
  assassin missed, or decided on quests), the player's own role, and the player list.
- **Play again**: every player on the end screen can start the next game in the same lobby. Every
  device on the game screen notices the new game on its next poll and resets: new role, cleared
  votes, cleared guess. No navigation is needed; the game screen stays put.
- **Arnold**: shown as a good role that sees no one, with a one-line explanation that they are
  the first king if the table plays again.
- **API slice**: `/game/{code}/vote` and `/game/{code}/adventureVote` now take
  `VoteRequest { uservote, username? }`. The app still fills `username` with the logged-in player,
  because the deployed server predates the backend change and requires it. The new server ignores
  it. Not breaking against either server.

Out of scope:
- **Every player's role on the end screen.** The backend exposes no endpoint that returns other
  players' roles (`/character` returns the caller's only, `Info` carries no roles) and this change
  may not alter the backend. The end screen shows the caller's own role. A role-reveal endpoint is
  a backend follow-up; once it exists the end screen adds one list.
- **The assassin's guessed name.** The server does not store or return it, so the end screen
  says whether Merlin was found, not whom the assassin named.
- Moving UI strings into a resource system: the app has no string resources today (every screen
  uses literals), so the new strings follow the existing convention.

## Capabilities

### New Capabilities
- `assassin-phase`: how the app runs the assassin's Merlin guess after good's third success: who
  sees what, the candidate list, pick-then-confirm, and failure handling.
- `game-end`: what every player sees once a game has a winner.
- `play-again`: starting the next game in the same lobby from the end screen, and how every
  device moves into it.
- `role-display`: how a player's own role and what it lets them see are shown, including Arnold.
- `game-actions`: what the app sends for team and quest votes, compatible with servers before and
  after identity-header voting.

### Modified Capabilities
(none: `openspec/specs/` is empty)

## Impact

- `core/data/openapi/avalon-api.json`: `SingleVote` replaced by `VoteRequest` on the two vote
  endpoints; regenerated client.
- `:core:data` `GameRepositoryImpl`: sends `VoteRequest`; new MockEngine tests for the vote body
  and for mapping an Arnold character.
- `:composeApp` `GameViewModel` gains `LobbyRepository` (for Play again), guess selection and
  confirm, and new-game detection; `GameScreen` assassin and end sections rebuilt from existing
  atoms and molecules. Koin wiring updated. New ViewModel tests for each new state.
- No new dependencies, no new modules, no backend change.
