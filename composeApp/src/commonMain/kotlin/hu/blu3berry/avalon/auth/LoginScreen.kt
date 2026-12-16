package hu.blu3berry.avalon.auth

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
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun LoginScreen(
    sessionExpired: Boolean,
    onLoggedIn: () -> Unit,
    onRegisterClick: () -> Unit,
    viewModel: LoginViewModel = koinViewModel { parametersOf(sessionExpired) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                LoginEvent.LoggedIn -> onLoggedIn()
            }
        }
    }

    // Auth wording on purpose: a 401 on login means "wrong password", not "session expired".
    AvalonScreenScaffold(
        errorMessage = state.error?.toAuthMessage() ?: state.guestError?.toGuestMessage(),
        onDismissError = { viewModel.onAction(LoginAction.DismissError) },
    ) { padding ->
        ScreenContent(contentPadding = padding, scrollable = false, centerVertically = true) {
            Text("Avalon", style = MaterialTheme.typography.headlineLarge)

            if (state.sessionExpired) {
                Text(
                    "Your session expired — please log in again.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            AvalonTextField(
                value = state.username,
                onValueChange = { viewModel.onAction(LoginAction.UsernameChanged(it)) },
                label = "Username",
                modifier = Modifier.contentWidth(),
            )
            AvalonTextField(
                value = state.password,
                onValueChange = { viewModel.onAction(LoginAction.PasswordChanged(it)) },
                label = "Password",
                password = true,
                modifier = Modifier.contentWidth(),
            )

            AvalonButton(
                text = "Log in",
                onClick = { viewModel.onAction(LoginAction.Submit) },
                enabled = state.canSubmit,
                loading = state.isLoading,
                modifier = Modifier.contentWidth(),
            )

            AvalonTextButton(text = "No account? Register", onClick = onRegisterClick)

            AvalonDivider(modifier = Modifier.contentWidth())

            AvalonTextField(
                value = state.nickname,
                onValueChange = { viewModel.onAction(LoginAction.NicknameChanged(it)) },
                label = "Nickname",
                modifier = Modifier.contentWidth(),
            )
            if (state.showNicknameHint) {
                Text(
                    "Use 1-20 letters, digits, spaces, _ or -",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            AvalonOutlinedButton(
                text = "Play as guest",
                onClick = { viewModel.onAction(LoginAction.PlayAsGuest) },
                enabled = state.canPlayAsGuest,
                modifier = Modifier.contentWidth(),
            )
        }
    }
}
