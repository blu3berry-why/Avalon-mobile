# Spec Delta

## Purpose

Defines how the app shows a player their own secret role and what that role lets them see,
including Arnold, the good role whose only ability carries over to the next game.

## ADDED Requirements

### Requirement: Arnold is a good role that sees no one
The app SHALL accept Arnold as a role from the server, show it on the good side, and show no
"you see" list for it.

#### Scenario: A player is dealt Arnold
- **WHEN** the server says the caller's role is ARNOLD with an empty sees list
- **THEN** the role shows as "Arnold" in the good colour and no other players are listed

### Requirement: Arnold's ability is explained
When the caller's role is Arnold, the role section SHALL say that Arnold is a loyal servant this
game and will be the first king if the table plays again.

#### Scenario: Arnold reveals their role
- **WHEN** an Arnold player shows their role
- **THEN** the role section includes the first-king explanation
