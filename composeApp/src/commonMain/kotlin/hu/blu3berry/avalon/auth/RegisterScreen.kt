package hu.blu3berry.avalon.auth

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hu.blu3berry.avalon.designsystem.atoms.AvalonButton
import hu.blu3berry.avalon.designsystem.atoms.AvalonTextButton
import hu.blu3berry.avalon.designsystem.atoms.AvalonTextField
import hu.blu3berry.avalon.designsystem.atoms.contentWidth
import hu.blu3berry.avalon.designsystem.molecules.AvalonScreenScaffold
import hu.blu3berry.avalon.designsystem.molecules.ScreenContent
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun RegisterScreen(
    onRegisteredAndLoggedIn: () -> Unit,
    onRegistered: () -> Unit,
    onBackToLogin: () -> Unit,
    viewModel: RegisterViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                RegisterEvent.RegisteredAndLoggedIn -> onRegisteredAndLoggedIn()
                RegisterEvent.Registered -> onRegistered()
            }
        }
    }

    AvalonScreenScaffold(
        errorMessage = state.error?.toAuthMessage(),
        onDismissError = { viewModel.onAction(RegisterAction.DismissError) },
    ) { padding ->
        ScreenContent(contentPadding = padding, centerVertically = true) {
            Text("Create account", style = MaterialTheme.typography.headlineLarge)

            AvalonTextField(
                value = state.username,
                onValueChange = { viewModel.onAction(RegisterAction.UsernameChanged(it)) },
                label = "Username",
                modifier = Modifier.contentWidth(),
            )
            AvalonTextField(
                value = state.password,
                onValueChange = { viewModel.onAction(RegisterAction.PasswordChanged(it)) },
                label = "Password",
                password = true,
                modifier = Modifier.contentWidth(),
            )
            AvalonTextField(
                value = state.email,
                onValueChange = { viewModel.onAction(RegisterAction.EmailChanged(it)) },
                label = "Email (optional)",
                modifier = Modifier.contentWidth(),
            )

            AvalonButton(
                text = "Register",
                onClick = { viewModel.onAction(RegisterAction.Submit) },
                enabled = state.canSubmit,
                loading = state.isLoading,
                modifier = Modifier.contentWidth(),
            )

            AvalonTextButton(text = "Back to login", onClick = onBackToLogin)
        }
    }
}
