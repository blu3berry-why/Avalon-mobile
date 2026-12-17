package hu.blu3berry.avalon.home

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hu.blu3berry.avalon.designsystem.atoms.AvalonButton
import hu.blu3berry.avalon.designsystem.atoms.AvalonDivider
import hu.blu3berry.avalon.designsystem.atoms.AvalonOutlinedButton
import hu.blu3berry.avalon.designsystem.atoms.AvalonTextButton
import hu.blu3berry.avalon.designsystem.atoms.AvalonTextField
import hu.blu3berry.avalon.designsystem.atoms.contentWidth
import hu.blu3berry.avalon.designsystem.molecules.AvalonScreenScaffold
import hu.blu3berry.avalon.designsystem.molecules.ScreenContent
import hu.blu3berry.avalon.ui.toUserMessage
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HomeScreen(
    onEnterLobby: (String) -> Unit,
    onProfileClick: () -> Unit,
    onLogout: () -> Unit,
    viewModel: HomeViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is HomeEvent.EnterLobby -> onEnterLobby(event.lobbyCode)
            }
        }
    }

    AvalonScreenScaffold(
        errorMessage = state.error?.toUserMessage(),
        onDismissError = { viewModel.onAction(HomeAction.DismissError) },
        onRetry = if (state.canRetry) ({ viewModel.onAction(HomeAction.Retry) }) else null,
    ) { padding ->
        ScreenContent(contentPadding = padding, centerVertically = true) {
            Text("Avalon", style = MaterialTheme.typography.headlineLarge)

            AvalonButton(
                text = "Create lobby",
                onClick = { viewModel.onAction(HomeAction.CreateLobby) },
                enabled = state.canCreate,
                modifier = Modifier.contentWidth(),
            )

            AvalonDivider(modifier = Modifier.contentWidth())

            AvalonTextField(
                value = state.joinCode,
                onValueChange = { viewModel.onAction(HomeAction.JoinCodeChanged(it)) },
                label = "Lobby code",
                modifier = Modifier.contentWidth(),
            )
            AvalonOutlinedButton(
                text = "Join lobby",
                onClick = { viewModel.onAction(HomeAction.JoinLobby) },
                enabled = state.canJoin,
                modifier = Modifier.contentWidth(),
            )

            if (state.showProfile) {
                AvalonTextButton(text = "Profile", onClick = onProfileClick)
            }
            AvalonTextButton(text = "Log out", onClick = onLogout)
        }
    }
}
