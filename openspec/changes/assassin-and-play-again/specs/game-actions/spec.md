# Spec Delta

## Purpose

Defines what the app sends when a player votes on a team or a quest, so votes work against the
server both before and after it takes the voter from the authenticated identity.

## ADDED Requirements

### Requirement: Vote requests work with old and new servers
Team votes and quest votes SHALL send the vote as `uservote` and the caller's own username as
`username`. The server that takes the voter from the identity header ignores `username`; the
deployed server that predates it requires it. The app SHALL NOT send any name other than the
logged-in player's.

#### Scenario: Team vote request body
- **WHEN** the logged-in player arthur approves a team
- **THEN** the request to the team-vote endpoint carries `uservote: true` and `username: "arthur"`

#### Scenario: Quest vote request body
- **WHEN** the logged-in player arthur plays a fail card
- **THEN** the request to the quest-vote endpoint carries `uservote: false` and `username: "arthur"`
