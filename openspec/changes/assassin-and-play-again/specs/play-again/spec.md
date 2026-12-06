# Spec Delta

## Purpose

Lets a table start its next game in the same lobby straight from the end screen, and moves every
device still on the game screen into that new game without anyone re-joining.

## ADDED Requirements

### Requirement: Any player can start the next game from the end screen
The end screen SHALL offer "Play again" to every player. Choosing it SHALL ask the server to start
the same lobby again. While that request is in flight the control SHALL be disabled.

#### Scenario: A player chooses Play again
- **WHEN** a player on the end screen chooses Play again
- **THEN** a start request for the same lobby code is sent once

### Requirement: Losing the Play again race is not an error
If another player already started the next game, the server rejects the second start with a
conflict. The app SHALL NOT show that conflict as an error; the next poll moves the player into the
new game. Any other failure SHALL be shown as an error.

#### Scenario: Two players choose Play again at once
- **WHEN** the start request fails with a conflict
- **THEN** no error is shown

#### Scenario: Start fails for another reason
- **WHEN** the start request fails because the server is unavailable
- **THEN** the error is shown

### Requirement: Every device moves into the new game
When a poll shows that the lobby's finished game has been replaced by a new one (the previous poll
had a winner and this one does not, or fewer quests are decided than before), the app SHALL reset
everything it kept about the previous game: the role is fetched again, the role is hidden again,
team, quest and assassin votes count as not cast, and any team or guess selection is cleared.

#### Scenario: The next game starts while a player watches the end screen
- **WHEN** the previous poll had winner GOOD and the next poll has no winner and no decided quests
- **THEN** the game screen shows the new game's first phase and fetches the player's new role

#### Scenario: A player missed the end of the game
- **WHEN** the previous poll had two decided quests and no winner, and the next poll has no decided quests and no winner
- **THEN** the app treats it as a new game and fetches the player's new role
