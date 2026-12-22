package hu.blu3berry.avalon.lobby

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hu.blu3berry.avalon.core.domain.model.LobbySettings
import hu.blu3berry.avalon.designsystem.atoms.AvalonButton
import hu.blu3berry.avalon.designsystem.atoms.AvalonOutlinedButton
import hu.blu3berry.avalon.designsystem.atoms.AvalonProgress
import hu.blu3berry.avalon.designsystem.atoms.contentWidth
import hu.blu3berry.avalon.designsystem.molecules.AvalonScreenScaffold
import hu.blu3berry.avalon.designsystem.molecules.AvalonTopBar
import hu.blu3berry.avalon.designsystem.molecules.BottomActionBar
import hu.blu3berry.avalon.designsystem.molecules.LabeledSwitchRow
import hu.blu3berry.avalon.designsystem.molecules.PhaseCard
import hu.blu3berry.avalon.designsystem.molecules.PlayerChoice
import hu.blu3berry.avalon.designsystem.molecules.PlayerChoiceGrid
import hu.blu3berry.avalon.designsystem.molecules.ScreenContent
import hu.blu3berry.avalon.ui.toUserMessage
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun LobbyScreen(
    lobbyCode: String,
    onGameStarted: () -> Unit,
    onLeft: () -> Unit,
    viewModel: LobbyViewModel = koinViewModel { parametersOf(lobbyCode) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                LobbyEvent.GameStarted -> onGameStarted()
                LobbyEvent.Left -> onLeft()
            }
        }
    }

    LobbyContent(state = state, onAction = viewModel::onAction)
}

/** The lobby for one [state]; stateless, so it can be rendered without a view model. */
@Composable
internal fun LobbyContent(state: LobbyState, onAction: (LobbyAction) -> Unit) {
    AvalonScreenScaffold(
        errorMessage = state.error?.toUserMessage(),
        onDismissError = { onAction(LobbyAction.DismissError) },
        onRetry = if (state.canRetry) ({ onAction(LobbyAction.Retry) }) else null,
        topBar = {
            AvalonTopBar(
                title = "Lobby",
                subtitle = "Waiting for players",
                actionLabel = "Leave",
                onAction = { onAction(LobbyAction.Leave) },
                destructiveAction = true,
            )
        },
        bottomBar = {
            BottomActionBar(status = state.startBlockedReason) {
                AvalonButton(
                    text = "Start game",
                    onClick = { onAction(LobbyAction.Start) },
                    enabled = state.canStart,
                    loading = state.isStarting,
                    modifier = Modifier.weight(1f),
                )
            }
        },
    ) { padding ->
        ScreenContent(contentPadding = padding) {
            PhaseCard(title = "Lobby code", hint = "Share this code with the other players.") {
                Text(
                    state.lobbyCode,
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            if (state.playersLoaded) {
                PhaseCard(
                    title = "Players (${state.players.size})",
                    hint = "${LobbyState.MIN_PLAYERS}–${LobbyState.MAX_PLAYERS} players can play.",
                ) {
                    PlayerChoiceGrid(players = state.players.map { PlayerChoice(it) }, selected = emptySet())
                }
            } else {
                PhaseCard(title = "Players") { AvalonProgress() }
            }

            state.settings?.let { settings ->
                PhaseCard(title = "Optional roles") {
                    SettingsToggles(settings = settings, onChanged = { onAction(LobbyAction.SettingsChanged(it)) })
                    AvalonOutlinedButton(
                        text = if (state.isSavingSettings) "Saving…" else "Save settings",
                        onClick = { onAction(LobbyAction.SaveSettings) },
                        enabled = !state.isSavingSettings,
                        modifier = Modifier.contentWidth(),
                    )
                }
            }

            if (state.settings == null && state.settingsLoadFailed) {
                // The snackbar's Retry expires; this one stays until settings load.
                AvalonOutlinedButton(
                    text = "Retry loading settings",
                    onClick = { onAction(LobbyAction.Retry) },
                    modifier = Modifier.contentWidth(),
                )
            }
        }
    }
}

@Composable
private fun SettingsToggles(
    settings: LobbySettings,
    onChanged: (LobbySettings) -> Unit,
) {
    LabeledSwitchRow("Assassin", settings.assassin, { onChanged(settings.copy(assassin = it)) })
    LabeledSwitchRow("Mordred", settings.mordred, { onChanged(settings.copy(mordred = it)) })
    LabeledSwitchRow("Morgana", settings.morgana, { onChanged(settings.copy(morgana = it)) })
    LabeledSwitchRow("Oberon", settings.oberon, { onChanged(settings.copy(oberon = it)) })
    LabeledSwitchRow("Percival", settings.percival, { onChanged(settings.copy(percival = it)) })
    LabeledSwitchRow("Arnold", settings.arnold, { onChanged(settings.copy(arnold = it)) })
}
