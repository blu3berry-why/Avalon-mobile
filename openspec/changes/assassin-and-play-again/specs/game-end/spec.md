# Spec Delta

## Purpose

Defines what every player sees once a game has a winner: who won, how the game was decided, and
the player's own role, so the table can settle the game before playing again or leaving.

## ADDED Requirements

### Requirement: The end screen shows the winner
When the polled game has a winner, the game screen SHALL show the end of the game with the
winning side.

#### Scenario: Evil wins
- **WHEN** the polled game's winner is EVIL
- **THEN** the end screen says evil won

### Requirement: The end screen says how the game was decided
The end screen SHALL say how the winner was decided: the assassin found Merlin (evil won after the
assassin guessed), the assassin missed Merlin (good won after the assassin guessed), or decided on
the quests (no assassin guess was made).

#### Scenario: The assassin finds Merlin
- **WHEN** the winner is EVIL and the assassin has guessed
- **THEN** the end screen says the assassin found Merlin

#### Scenario: The assassin misses
- **WHEN** the winner is GOOD and the assassin has guessed
- **THEN** the end screen says the assassin missed Merlin

#### Scenario: Evil wins on quests
- **WHEN** the winner is EVIL and the assassin has not guessed
- **THEN** the end screen says the game was decided on the quests

### Requirement: The end screen reveals the player's own role and lists the players
The end screen SHALL show the caller's own role without the show/hide toggle, and SHALL list every
player in the game. Other players' roles SHALL NOT be shown, because the server does not expose them.

#### Scenario: Merlin at the end of the game
- **WHEN** the caller is Merlin and the game has a winner
- **THEN** the end screen shows "Merlin" as their role and lists every player's name

### Requirement: A player can leave from the end screen
The end screen SHALL offer a way back to the home screen.

#### Scenario: Back to home
- **WHEN** the player chooses to go back home on the end screen
- **THEN** the app shows the home screen
