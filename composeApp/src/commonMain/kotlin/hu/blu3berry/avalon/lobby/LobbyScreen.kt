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
import hu.blu3berry.avalon.designsystem.atoms.AvalonTextButton
import hu.blu3berry.avalon.designsystem.atoms.contentWidth
import hu.blu3berry.avalon.designsystem.molecules.AvalonScreenScaffold
import hu.blu3berry.avalon.designsystem.molecules.LabeledSwitchRow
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

    AvalonScreenScaffold(
        errorMessage = state.error?.toUserMessage(),
        onDismissError = { viewModel.onAction(LobbyAction.DismissError) },
        onRetry = if (state.canRetry) ({ viewModel.onAction(LobbyAction.Retry) }) else null,
    ) { padding ->
        ScreenContent(contentPadding = padding) {
            Text("Lobby", style = MaterialTheme.typography.headlineMedium)
            Text(
                state.lobbyCode,
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Text("Share this code with the other players", style = MaterialTheme.typography.bodySmall)

            if (state.playersLoaded) {
                Text("Players (${state.players.size})", style = MaterialTheme.typography.titleMedium)
                state.players.forEach { Text(it, style = MaterialTheme.typography.bodyLarge) }
            } else {
                Text("Players", style = MaterialTheme.typography.titleMedium)
                AvalonProgress()
            }

            state.settings?.let { settings ->
                Text("Optional roles", style = MaterialTheme.typography.titleMedium)
                SettingsToggles(
                    settings = settings,
                    onChanged = { viewModel.onAction(LobbyAction.SettingsChanged(it)) },
                )
                AvalonOutlinedButton(
                    text = if (state.isSavingSettings) "Saving…" else "Save settings",
                    onClick = { viewModel.onAction(LobbyAction.SaveSettings) },
                    enabled = !state.isSavingSettings,
                    modifier = Modifier.contentWidth(),
                )
            }

            if (state.settings == null && state.settingsLoadFailed) {
                // The snackbar's Retry expires; this one stays until settings load.
                AvalonOutlinedButton(
                    text = "Retry loading settings",
                    onClick = { viewModel.onAction(LobbyAction.Retry) },
                    modifier = Modifier.contentWidth(),
                )
            }

            AvalonButton(
                text = "Start game",
                onClick = { viewModel.onAction(LobbyAction.Start) },
                enabled = state.canStart,
                loading = state.isStarting,
                modifier = Modifier.contentWidth(),
            )
            state.startBlockedReason?.let {
                Text(it, style = MaterialTheme.typography.bodySmall)
            }

            AvalonTextButton(text = "Leave lobby", onClick = { viewModel.onAction(LobbyAction.Leave) })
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
