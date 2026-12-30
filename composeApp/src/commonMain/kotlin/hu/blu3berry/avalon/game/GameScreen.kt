package hu.blu3berry.avalon.game

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hu.blu3berry.avalon.core.domain.model.GameInfo
import hu.blu3berry.avalon.core.domain.model.Role
import hu.blu3berry.avalon.core.domain.model.Score
import hu.blu3berry.avalon.core.domain.model.Winner
import hu.blu3berry.avalon.designsystem.atoms.AvalonButton
import hu.blu3berry.avalon.designsystem.atoms.AvalonDecisionButton
import hu.blu3berry.avalon.designsystem.atoms.AvalonOutlinedButton
import hu.blu3berry.avalon.designsystem.atoms.AvalonProgress
import hu.blu3berry.avalon.designsystem.atoms.DecisionTone
import hu.blu3berry.avalon.designsystem.atoms.QuestMark
import hu.blu3berry.avalon.designsystem.foundation.theme.AvalonWidthClass
import hu.blu3berry.avalon.designsystem.foundation.theme.extended
import hu.blu3berry.avalon.designsystem.foundation.theme.widthClass
import hu.blu3berry.avalon.designsystem.molecules.AvalonScreenScaffold
import hu.blu3berry.avalon.designsystem.molecules.AvalonTopBar
import hu.blu3berry.avalon.designsystem.molecules.BottomActionBar
import hu.blu3berry.avalon.designsystem.molecules.ConfirmDialog
import hu.blu3berry.avalon.designsystem.molecules.PhaseCard
import hu.blu3berry.avalon.designsystem.molecules.PlayerChoice
import hu.blu3berry.avalon.designsystem.molecules.PlayerChoiceGrid
import hu.blu3berry.avalon.designsystem.molecules.QuestTrack
import hu.blu3berry.avalon.designsystem.molecules.RoleCard
import hu.blu3berry.avalon.designsystem.molecules.ScreenContent
import hu.blu3berry.avalon.designsystem.molecules.TwoPaneContent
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

    GameContent(state = state, onAction = viewModel::onAction, onExit = onExit)
}

/** The game screen for one [state]; stateless, so it can be rendered without a view model. */
@Composable
internal fun GameContent(state: GameState, onAction: (GameAction) -> Unit, onExit: () -> Unit) {
    val info = state.info
    val outcome = state.phase == GamePhase.OUTCOME
    // No retry here: a dropped poll retries on the next tick, and a failed vote is re-sent
    // with the same button.
    AvalonScreenScaffold(
        errorMessage = state.error?.toUserMessage(),
        onDismissError = { onAction(GameAction.DismissError) },
        topBar = {
            AvalonTopBar(
                title = if (outcome) "Game over" else "Round ${info?.currentRound ?: "–"}",
                subtitle = "Lobby ${state.lobbyCode}",
                // The end screen has its own exit.
                actionLabel = if (outcome) null else "Leave",
                onAction = { onAction(GameAction.RequestLeave) },
                destructiveAction = true,
            )
        },
        bottomBar = { ActionBar(state, onAction, onExit) },
    ) { padding ->
        when {
            info == null -> ScreenContent(contentPadding = padding) { AvalonProgress() }
            MaterialTheme.widthClass == AvalonWidthClass.EXPANDED -> TwoPaneContent(
                contentPadding = padding,
                start = { GameStatus(state, info, outcome, onAction) },
                end = { GamePhaseContent(state, info, onAction) },
            )
            else -> ScreenContent(contentPadding = padding) {
                GameStatus(state, info, outcome, onAction)
                GamePhaseContent(state, info, onAction)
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
            onConfirm = { onAction(GameAction.ConfirmLeave) },
            onDismiss = { onAction(GameAction.CancelLeave) },
        )
    }
}

/** Quest track and role card: what stays the same while the phases change. */
@Composable
private fun ColumnScope.GameStatus(state: GameState, info: GameInfo, outcome: Boolean, onAction: (GameAction) -> Unit) {
    QuestTrack(
        marks = info.scores.map { it.toQuestMark() },
        current = info.scores.indexOfFirst { it == Score.UNDECIDED }.takeIf { it >= 0 && !outcome }?.plus(1),
        rejectedTeams = info.failCounter,
    )
    // The end screen reveals the role itself; no toggle there.
    if (!outcome) {
        state.character?.let { character ->
            RoleCard(
                visible = state.roleVisible,
                roleName = character.role.displayName,
                roleColor = character.role.sideColor(),
                onToggle = { onAction(GameAction.ToggleRoleVisible) },
                details = listOfNotNull(
                    character.role.abilityHint,
                    character.sees.takeIf { it.isNotEmpty() }?.let { "You see: ${it.joinToString()}" },
                ),
            )
        }
    }
}

/** The card for the current phase. */
@Composable
private fun ColumnScope.GamePhaseContent(state: GameState, info: GameInfo, onAction: (GameAction) -> Unit) {
    when (state.phase) {
        GamePhase.LOADING -> AvalonProgress()
        GamePhase.TEAM_SELECTION -> TeamSelection(state, info, onAction)
        GamePhase.TEAM_VOTE -> PhaseCard(
            title = "Vote on the team",
            hint = "King ${info.king ?: "?"} proposes these players for the quest.",
        ) { TeamList(state, info.selectedForAdventure, info) }
        GamePhase.ADVENTURE_VOTE -> PhaseCard(
            title = if (state.isOnAdventure) "You are on the quest" else "The quest is underway",
            hint = if (state.isOnAdventure) {
                "Play your card in secret. One Fail is enough to fail most quests."
            } else {
                "Waiting for the team to play their cards."
            },
        ) { TeamList(state, info.selectedForAdventure, info) }
        GamePhase.ASSASSIN_GUESS -> AssassinGuess(state, onAction)
        GamePhase.OUTCOME -> Outcome(state, info)
    }
}

private fun Score.toQuestMark(): QuestMark = when (this) {
    Score.GOOD -> QuestMark.GOOD
    Score.EVIL -> QuestMark.EVIL
    Score.UNDECIDED -> QuestMark.PENDING
}

@Composable
private fun Role.sideColor() =
    if (isEvil) MaterialTheme.colorScheme.extended.evil else MaterialTheme.colorScheme.extended.good

private fun tagFor(player: String, state: GameState, info: GameInfo): String? = listOfNotNull(
    "king".takeIf { player == info.king },
    "you".takeIf { player == state.username },
).joinToString(", ").ifEmpty { null }

@Composable
private fun TeamList(state: GameState, team: List<String>, info: GameInfo) {
    PlayerChoiceGrid(
        players = team.map { PlayerChoice(it, tagFor(it, state, info)) },
        selected = team.toSet(),
    )
}

@Composable
private fun TeamSelection(state: GameState, info: GameInfo, onAction: (GameAction) -> Unit) {
    if (state.isKing) {
        PhaseCard(
            title = "You are the king",
            hint = "Pick ${info.playerSelectNum} players for this quest. You may pick yourself.",
        ) {
            PlayerChoiceGrid(
                players = info.players.map { PlayerChoice(it, tagFor(it, state, info)) },
                selected = state.selectedTeam,
                enabled = !state.isSubmitting,
                onToggle = { onAction(GameAction.ToggleTeamMember(it)) },
            )
        }
    } else {
        PhaseCard(
            title = "King ${info.king ?: "?"} is picking the team",
            hint = "${info.playerSelectNum} players go on this quest. Talk it over at the table.",
        )
    }
}

@Composable
private fun AssassinGuess(state: GameState, onAction: (GameAction) -> Unit) {
    if (!state.isAssassin) {
        PhaseCard(
            title = "Good completed three quests",
            hint = "The assassin now names who they think Merlin is. If they are right, evil wins.",
        )
        return
    }
    PhaseCard(
        title = "Who is Merlin?",
        hint = "Good completed three quests. Name Merlin and evil wins anyway.",
    ) {
        PlayerChoiceGrid(
            players = state.guessCandidates.map { PlayerChoice(it) },
            selected = setOfNotNull(state.guessTarget),
            enabled = !state.isSubmitting && !state.merlinGuessCast,
            onToggle = { onAction(GameAction.SelectGuessTarget(it)) },
        )
    }
}

@Composable
private fun Outcome(state: GameState, info: GameInfo) {
    val evilWon = info.winner == Winner.EVIL
    PhaseCard(
        title = if (evilWon) "Evil prevails" else "Good triumphs",
        hint = when (state.endReason) {
            EndReason.ASSASSIN_FOUND_MERLIN -> "The assassin found Merlin."
            EndReason.ASSASSIN_MISSED -> "The assassin missed Merlin."
            EndReason.QUESTS, null -> "Decided on the quests."
        },
    ) {
        state.character?.let { character ->
            Text("You were", style = MaterialTheme.typography.labelMedium)
            Text(
                character.role.displayName,
                style = MaterialTheme.typography.headlineSmall,
                color = character.role.sideColor(),
            )
        }
    }
    PhaseCard(title = "Players") {
        PlayerChoiceGrid(players = info.players.map { PlayerChoice(it, tagFor(it, state, info)) }, selected = emptySet())
    }
}

/** The one place a player acts: pinned to the bottom, the same spot in every phase. */
@Composable
private fun ActionBar(state: GameState, onAction: (GameAction) -> Unit, onExit: () -> Unit) {
    val info = state.info ?: return
    val busy = state.isSubmitting
    when (state.phase) {
        GamePhase.LOADING -> Unit
        GamePhase.TEAM_SELECTION -> if (state.isKing) {
            BottomActionBar {
                AvalonButton(
                    text = "Propose team (${state.selectedTeam.size}/${info.playerSelectNum})",
                    onClick = { onAction(GameAction.SubmitTeam) },
                    enabled = state.selectedTeam.size == info.playerSelectNum,
                    loading = busy,
                    modifier = Modifier.weight(1f),
                )
            }
        } else {
            BottomActionBar(status = "Waiting for the king…")
        }
        GamePhase.TEAM_VOTE -> if (state.teamVoteCast) {
            BottomActionBar(status = "Vote cast — waiting for the others…")
        } else {
            BottomActionBar {
                AvalonDecisionButton("Approve", { onAction(GameAction.VoteOnTeam(approve = true)) }, Modifier.weight(1f), !busy)
                AvalonDecisionButton("Reject", { onAction(GameAction.VoteOnTeam(approve = false)) }, Modifier.weight(1f), !busy)
            }
        }
        GamePhase.ADVENTURE_VOTE -> when {
            !state.isOnAdventure -> BottomActionBar(status = "The team is playing their cards…")
            state.adventureVoteCast -> BottomActionBar(status = "Card played — waiting for the others…")
            else -> BottomActionBar {
                AvalonDecisionButton(
                    text = "Succeed",
                    onClick = { onAction(GameAction.VoteOnAdventure(succeed = true)) },
                    modifier = Modifier.weight(1f),
                    enabled = !busy,
                    tone = DecisionTone.GOOD,
                )
                // Good must play success — the classic rule; the server rejects it anyway.
                AvalonDecisionButton(
                    text = "Fail",
                    onClick = { onAction(GameAction.VoteOnAdventure(succeed = false)) },
                    modifier = Modifier.weight(1f),
                    enabled = !busy && state.character?.role?.isEvil == true,
                    tone = DecisionTone.EVIL,
                )
            }
        }
        GamePhase.ASSASSIN_GUESS -> when {
            !state.isAssassin -> BottomActionBar(status = "The assassin is choosing…")
            state.merlinGuessCast -> BottomActionBar(status = "Guess sent — waiting for the result…")
            else -> BottomActionBar {
                AvalonButton(
                    text = state.guessTarget?.let { "Name $it as Merlin" } ?: "Pick a player",
                    onClick = { onAction(GameAction.ConfirmGuess) },
                    enabled = state.guessTarget != null,
                    loading = busy,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        GamePhase.OUTCOME -> BottomActionBar {
            AvalonOutlinedButton(text = "Home", onClick = onExit, modifier = Modifier.weight(1f))
            AvalonButton(
                text = "Play again",
                onClick = { onAction(GameAction.PlayAgain) },
                loading = busy,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
