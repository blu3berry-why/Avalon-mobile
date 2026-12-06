# Spec Delta

## Purpose

Defines how the app runs the assassin's Merlin guess after good's third successful quest: who
may guess, which players can be guessed, and that a guess is only sent after an explicit confirm.

## ADDED Requirements

### Requirement: The app recognises the assassin phase
The app SHALL treat a game as being in the assassin phase when it has no winner, good has at
least three successful quests, and the assassin has not guessed yet. The winner check SHALL take
precedence, so a game good wins outright (no assassin in play) goes straight to the end screen.

#### Scenario: Third success with an assassin in play
- **WHEN** the polled game has three GOOD scores, `assassinHasGuessed` false and no winner
- **THEN** the game screen shows the assassin phase

#### Scenario: Good wins with no assassin in play
- **WHEN** the polled game has three GOOD scores and the winner is GOOD
- **THEN** the game screen shows the end of the game, not the assassin phase

### Requirement: Only the assassin is offered the guess
During the assassin phase the player whose role is Assassin SHALL see the guess controls. Every
other player SHALL see a waiting message saying the assassin is choosing, and no guess controls.

#### Scenario: A non-assassin during the assassin phase
- **WHEN** a player whose role is not Assassin is in the assassin phase
- **THEN** they see "The assassin is choosing…" and cannot send a guess

### Requirement: Guess candidates exclude the assassin and the evil they can see
The assassin's candidate list SHALL contain every player in the game except the assassin and
the players the assassin's role lets them see.

#### Scenario: Assassin with a visible teammate
- **WHEN** the players are arthur, merlin, morgana and percival, the caller arthur is the Assassin and sees morgana
- **THEN** the candidates are merlin and percival

### Requirement: A guess is sent only after the assassin confirms it
Picking a candidate SHALL only select them; the guess SHALL be sent when the assassin confirms
the selection. Picking another candidate before confirming SHALL replace the selection. Confirming
with nothing selected SHALL send nothing. A guess SHALL be sent at most once.

#### Scenario: Pick then confirm
- **WHEN** the assassin picks percival and then confirms
- **THEN** exactly one guess naming percival is sent

#### Scenario: Change of mind before confirming
- **WHEN** the assassin picks percival, then picks merlin, then confirms
- **THEN** the guess names merlin

#### Scenario: Picking alone sends nothing
- **WHEN** the assassin picks a candidate and does not confirm
- **THEN** no guess is sent

### Requirement: A rejected guess can be retried
If the server rejects the guess or the request fails, the app SHALL show the error and keep the
selection, so the assassin can confirm again.

#### Scenario: Guess request fails
- **WHEN** the confirmed guess fails with a conflict
- **THEN** the error is shown, the guess is not marked as sent, and confirming again sends it again
