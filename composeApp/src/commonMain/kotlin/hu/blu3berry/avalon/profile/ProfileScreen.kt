package hu.blu3berry.avalon.profile

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hu.blu3berry.avalon.designsystem.atoms.AvalonButton
import hu.blu3berry.avalon.designsystem.atoms.AvalonOutlinedButton
import hu.blu3berry.avalon.designsystem.atoms.AvalonProgress
import hu.blu3berry.avalon.designsystem.atoms.AvalonTextButton
import hu.blu3berry.avalon.designsystem.atoms.AvalonTextField
import hu.blu3berry.avalon.designsystem.atoms.contentWidth
import hu.blu3berry.avalon.designsystem.molecules.AvalonScreenScaffold
import hu.blu3berry.avalon.designsystem.molecules.ConfirmDialog
import hu.blu3berry.avalon.designsystem.molecules.ScreenContent
import hu.blu3berry.avalon.ui.toUserMessage
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    viewModel: ProfileViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var confirmDelete by remember { mutableStateOf(false) }

    AvalonScreenScaffold(
        errorMessage = state.error?.toUserMessage(),
        onDismissError = { viewModel.onAction(ProfileAction.DismissError) },
        onRetry = if (state.loadFailed) ({ viewModel.onAction(ProfileAction.Retry) }) else null,
    ) { padding ->
        ScreenContent(contentPadding = padding) {
            Text("Profile", style = MaterialTheme.typography.headlineLarge)

            if (state.isLoading) {
                AvalonProgress()
            } else if (state.loadFailed) {
                // The snackbar's Retry expires; this one stays until the profile loads.
                AvalonOutlinedButton(
                    text = "Retry",
                    onClick = { viewModel.onAction(ProfileAction.Retry) },
                    modifier = Modifier.contentWidth(),
                )
            } else {
                state.user?.let { user ->
                    Text(user.username, style = MaterialTheme.typography.headlineSmall)

                    AvalonTextField(
                        value = state.email,
                        onValueChange = { viewModel.onAction(ProfileAction.EmailChanged(it)) },
                        label = "Email",
                        modifier = Modifier.contentWidth(),
                    )
                    AvalonTextField(
                        value = state.newPassword,
                        onValueChange = { viewModel.onAction(ProfileAction.NewPasswordChanged(it)) },
                        label = "New password (leave blank to keep)",
                        password = true,
                        modifier = Modifier.contentWidth(),
                    )
                    AvalonButton(
                        text = "Save changes",
                        onClick = { viewModel.onAction(ProfileAction.Save) },
                        loading = state.isSaving,
                        modifier = Modifier.contentWidth(),
                    )
                    if (state.saved) {
                        Text("Saved ✓", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            AvalonTextButton(text = "Log out", onClick = { viewModel.onAction(ProfileAction.Logout) })
            AvalonTextButton(text = "Delete account", onClick = { confirmDelete = true }, destructive = true)
            AvalonTextButton(text = "Back", onClick = onBack)
        }
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "Delete account?",
            text = "This permanently removes your account. There is no undo.",
            confirmLabel = "Delete",
            destructive = true,
            onConfirm = {
                confirmDelete = false
                viewModel.onAction(ProfileAction.DeleteAccount)
            },
            onDismiss = { confirmDelete = false },
        )
    }
}
