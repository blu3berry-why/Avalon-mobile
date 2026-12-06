package hu.blu3berry.avalon.designsystem.molecules

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import hu.blu3berry.avalon.designsystem.atoms.AvalonTextButton

/** Yes/no confirmation. [destructive] colours the confirm action as dangerous. */
@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissLabel: String = "Cancel",
    destructive: Boolean = false,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            AvalonTextButton(text = confirmLabel, onClick = onConfirm, destructive = destructive)
        },
        dismissButton = { AvalonTextButton(text = dismissLabel, onClick = onDismiss) },
    )
}
