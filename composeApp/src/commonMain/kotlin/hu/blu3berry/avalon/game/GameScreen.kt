package hu.blu3berry.avalon.game

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hu.blu3berry.avalon.core.domain.model.Role
import hu.blu3berry.avalon.core.domain.model.Score
import hu.blu3berry.avalon.core.domain.model.Winner
import hu.blu3berry.avalon.designsystem.atoms.AvalonButton
import hu.blu3berry.avalon.designsystem.atoms.AvalonOutlinedButton
import hu.blu3berry.avalon.designsystem.atoms.AvalonProgress
import hu.blu3berry.avalon.designsystem.atoms.AvalonTextButton
import hu.blu3berry.avalon.designsystem.atoms.contentWidth
import hu.blu3berry.avalon.designsystem.foundation.theme.extended
import hu.blu3berry.avalon.designsystem.molecules.AvalonButtonRow
import hu.blu3berry.avalon.designsystem.molecules.AvalonScreenScaffold
import hu.blu3berry.avalon.designsystem.molecules.ConfirmDialog
import hu.blu3berry.avalon.designsystem.molecules.LabeledCheckboxRow
import hu.blu3berry.avalon.designsystem.molecules.ScreenContent
import hu.blu3berry.avalon.ui.toUserMessage
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun GameScreen(
    lobbyCode: String,
    onExit: () -> Unit,
    viewModel: GameViewModel = koinViewModel { parametersOf(lobbyCode) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                GameEvent.Left -> onExit()
            }
        }
    }

    // No retry here: a dropped poll retries on the next tick, and a failed vote is re-sent
    // with the same button.
    AvalonScreenScaffold(
        errorMessage = state.error?.toUserMessage(),
        onDismissError = { viewModel.onAction(GameAction.DismissError) },
    ) { padding ->
        ScreenContent(contentPadding = padding) {
            Text("Round ${state.info?.currentRound ?: "–"}", style = MaterialTheme.typography.titleMedium)
            state.info?.let { ScoreRow(it.scores) }

            // The end screen reveals the role itself; no toggle there.
            if (state.phase != GamePhase.OUTCOME) {
                RoleSection(state, onToggle = { viewModel.onAction(GameAction.ToggleRoleVisible) })
            }

            when (state.phase) {
                GamePhase.LOADING -> AvalonProgress()
                GamePhase.TEAM_SELECTION -> TeamSelection(state, viewModel::onAction)
                GamePhase.TEAM_VOTE -> TeamVote(state, viewModel::onAction)
                GamePhase.ADVENTURE_VOTE -> AdventureVote(state, viewModel::onAction)
                GamePhase.ASSASSIN_GUESS -> AssassinGuess(state, viewModel::onAction)
                GamePhase.OUTCOME -> Outcome(state, viewModel::onAction, onExit)
            }

            // The end screen has its own exit.
            if (state.phase != GamePhase.OUTCOME) {
                AvalonTextButton(
                    text = "Leave game",
                    onClick = { viewModel.onAction(GameAction.RequestLeave) },
                    destructive = true,
                )
            }
        }
    }

    if (state.confirmingLeave) {
        ConfirmDialog(
            title = "Leave the game?",
            text = "You will go back to the lobby list. The others keep playing without you, " +
                "and you cannot rejoin this game from the app afterwards.",
            confirmLabel = "Leave",
            destructive = true,
            onConfirm = { viewModel.onAction(GameAction.ConfirmLeave) },
            onDismiss = { viewModel.onAction(GameAction.CancelLeave) },
        )
    }
}

@Composable
private fun ScoreRow(scores: List<Score>) {
    AvalonButtonRow {
        scores.forEach { score ->
            Text(
                when (score) {
                    Score.GOOD -> "🔵"
                    Score.EVIL -> "🔴"
                    Score.UNDECIDED -> "⚪"
                },
            )
        }
    }
}

@Composable
private fun RoleSection(state: GameState, onToggle: () -> Unit) {
    val character = state.character ?: return
    AvalonTextButton(text = if (state.roleVisible) "Hide role" else "Show role", onClick = onToggle)
    if (state.roleVisible) {
        RoleName(character.role)
        character.role.abilityHint?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        if (character.sees.isNotEmpty()) {
            Text("You see: ${character.sees.joinToString()}", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun RoleName(role: Role) {
    Text(
        role.displayName,
        style = MaterialTheme.typography.headlineSmall,
        color = if (role.isEvil) {
            MaterialTheme.colorScheme.extended.evil
        } else {
            MaterialTheme.colorScheme.extended.good
        },
    )
}

@Composable
private fun TeamSelection(state: GameState, onAction: (GameAction) -> Unit) {
    val info = state.info ?: return
    if (state.isKing) {
        Text(
            "You are the king — pick ${info.playerSelectNum} players",
            style = MaterialTheme.typography.titleMedium,
        )
        info.players.forEach { player ->
            LabeledCheckboxRow(
                label = player,
                checked = player in state.selectedTeam,
                onCheckedChange = { onAction(GameAction.ToggleTeamMember(player)) },
            )
        }
        AvalonButton(
            text = "Propose team (${state.selectedTeam.size}/${info.playerSelectNum})",
            onClick = { onAction(GameAction.SubmitTeam) },
            enabled = state.selectedTeam.size == info.playerSelectNum && !state.isSubmitting,
            modifier = Modifier.contentWidth(),
        )
    } else {
        Text(
            "King ${info.king ?: "?"} is picking the team…",
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

@Composable
private fun TeamVote(state: GameState, onAction: (GameAction) -> Unit) {
    val info = state.info ?: return
    Text("Proposed team", style = MaterialTheme.typography.titleMedium)
    info.selectedForAdventure.forEach { Text(it, style = MaterialTheme.typography.bodyLarge) }
    if (state.teamVoteCast) {
        Text("Vote cast — waiting for the others…", style = MaterialTheme.typography.bodyMedium)
    } else {
        VoteButtons(
            first = "Approve",
            second = "Reject",
            enabled = !state.isSubmitting,
            onFirst = { onAction(GameAction.VoteOnTeam(approve = true)) },
            onSecond = { onAction(GameAction.VoteOnTeam(approve = false)) },
        )
    }
    Text("Failed proposals this round: ${info.failCounter}", style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun AdventureVote(state: GameState, onAction: (GameAction) -> Unit) {
    if (!state.isOnAdventure) {
        Text("The adventure is underway…", style = MaterialTheme.typography.titleMedium)
        return
    }
    if (state.adventureVoteCast) {
        Text("Card played — waiting for the others…", style = MaterialTheme.typography.bodyMedium)
        return
    }
    Text("Play your card", style = MaterialTheme.typography.titleMedium)
    VoteButtons(
        first = "Succeed",
        second = "Fail",
        enabled = !state.isSubmitting,
        // Good must play success — the classic rule; the server rejects it anyway.
        secondEnabled = state.character?.role?.isEvil == true,
        onFirst = { onAction(GameAction.VoteOnAdventure(succeed = true)) },
        onSecond = { onAction(GameAction.VoteOnAdventure(succeed = false)) },
    )
}

@Composable
private fun AssassinGuess(state: GameState, onAction: (GameAction) -> Unit) {
    Text("Good completed three quests.", style = MaterialTheme.typography.titleMedium)
    if (!state.isAssassin) {
        Text("The assassin is choosing…", style = MaterialTheme.typography.bodyLarge)
        return
    }
    if (state.merlinGuessCast) {
        Text("Guess sent — waiting for the result…", style = MaterialTheme.typography.bodyMedium)
        return
    }
    Text("You are the assassin. Who is Merlin?", style = MaterialTheme.typography.bodyLarge)
    state.guessCandidates.forEach { player ->
        LabeledCheckboxRow(
            label = player,
            checked = player == state.guessTarget,
            onCheckedChange = { onAction(GameAction.SelectGuessTarget(player)) },
            enabled = !state.isSubmitting,
        )
    }
    AvalonButton(
        text = state.guessTarget?.let { "Name $it as Merlin" } ?: "Pick a player",
        onClick = { onAction(GameAction.ConfirmGuess) },
        enabled = state.guessTarget != null && !state.isSubmitting,
        modifier = Modifier.contentWidth(),
    )
}

@Composable
private fun Outcome(state: GameState, onAction: (GameAction) -> Unit, onExit: () -> Unit) {
    val info = state.info ?: return
    Text(
        when (info.winner) {
            Winner.GOOD -> "Good triumphs! 🔵"
            Winner.EVIL -> "Evil prevails! 🔴"
            Winner.NOT_DECIDED -> ""
        },
        style = MaterialTheme.typography.headlineMedium,
    )
    state.endReason?.let { reason ->
        Text(
            when (reason) {
                EndReason.ASSASSIN_FOUND_MERLIN -> "The assassin found Merlin."
                EndReason.ASSASSIN_MISSED -> "The assassin missed Merlin."
                EndReason.QUESTS -> "Decided on the quests."
            },
            style = MaterialTheme.typography.titleMedium,
        )
    }
    state.character?.let { character ->
        Text("You were", style = MaterialTheme.typography.bodyMedium)
        RoleName(character.role)
    }
    Text("Players", style = MaterialTheme.typography.titleMedium)
    info.players.forEach { Text(it, style = MaterialTheme.typography.bodyLarge) }
    AvalonButton(
        text = "Play again",
        onClick = { onAction(GameAction.PlayAgain) },
        enabled = !state.isSubmitting,
        modifier = Modifier.contentWidth(),
    )
    AvalonOutlinedButton(text = "Back to home", onClick = onExit, modifier = Modifier.contentWidth())
}

@Composable
private fun VoteButtons(
    first: String,
    second: String,
    enabled: Boolean,
    onFirst: () -> Unit,
    onSecond: () -> Unit,
    secondEnabled: Boolean = true,
) {
    AvalonButtonRow {
        AvalonButton(text = first, onClick = onFirst, enabled = enabled)
        AvalonOutlinedButton(text = second, onClick = onSecond, enabled = enabled && secondEnabled)
    }
}
