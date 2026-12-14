# Spec Delta

## Purpose

Keeps the game screen's view of the game current with the server: pushed state updates over a
live stream, recovery from dropped connections, and a polling fallback when the stream cannot
be used.

## ADDED Requirements

### Requirement: Game state is pushed over the game-state stream
While the game screen is open, the app SHALL subscribe to the game-state stream for the lobby, authenticated the same way as the game-state read, and SHALL replace the observed game state with every `state` event, mapped exactly as a game-state read result is.

#### Scenario: First event on connect
- **WHEN** the stream opens and delivers its first `state` event
- **THEN** the game screen's state equals that event's payload, mapped like a game-state read

#### Scenario: Later events
- **WHEN** a further `state` event arrives with a different game state
- **THEN** the observed game state is replaced by the new payload

#### Scenario: Identical snapshots
- **WHEN** two consecutive events carry the same game state
- **THEN** observers see the state once, not twice

#### Scenario: Stream request authentication
- **WHEN** the app opens the stream while logged in
- **THEN** the request carries the same `Authorization: Bearer` token as the game-state read

### Requirement: Reconnect with backoff and full re-fetch
When the stream closes or fails, the app SHALL reconnect after a short backoff that grows and is capped, and SHALL read the full game state with the existing game-state request on every reconnect before relying on the new stream.

#### Scenario: Stream drops after delivering events
- **WHEN** an open stream closes or fails
- **THEN** the app reads the full game state once, emits it, and opens the stream again

#### Scenario: Re-fetch failure
- **WHEN** the re-fetch on reconnect fails with a network error other than an expired session
- **THEN** the failure is emitted to observers and the app keeps trying to reconnect

### Requirement: Fallback to polling when the stream keeps failing
When several consecutive stream connections fail without delivering any event, the app SHALL stop using the stream for that game screen and SHALL poll the game state every 2 seconds instead, so the game stays playable.

#### Scenario: Server without the stream endpoint
- **WHEN** every stream connection attempt fails
- **THEN** after the failure limit the app reads the game state every 2 seconds and keeps emitting it

#### Scenario: A connection that delivers events resets the count
- **WHEN** a stream connection delivers at least one event before failing
- **THEN** earlier failures no longer count towards the fallback limit

### Requirement: Single switch for the transport
The choice between the stream and polling SHALL be controlled by one named switch in the data layer; turning it off SHALL make the game screen poll exactly as before this change, with no stream request made.

#### Scenario: Stream disabled
- **WHEN** the switch is off
- **THEN** no stream request is made and the game state is polled every 2 seconds

### Requirement: Expired session ends the live subscription
When the stream or the re-fetch is rejected because the session has expired, the app SHALL raise the session-expired event once, emit the unauthorized failure, and end the subscription without reconnecting or polling.

#### Scenario: Stream rejected with 401
- **WHEN** opening the stream returns 401
- **THEN** the session-expired event is raised, an unauthorized failure is emitted, and the subscription completes

### Requirement: Actions stay HTTP
Player actions (start, team pick, team vote, quest vote, assassin guess) SHALL continue to be sent as individual HTTP requests with unchanged requests and responses.

#### Scenario: Voting while subscribed
- **WHEN** a player votes while the stream is open
- **THEN** the vote is sent as the same HTTP request as before, and the resulting state arrives as a stream event
