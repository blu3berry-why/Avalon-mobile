package hu.blu3berry.avalon.designsystem.molecules

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier

/**
 * Screen frame that surfaces [errorMessage] as a dismissible, auto-expiring snackbar.
 *
 * When the snackbar closes for any reason (dismissed, expired, Retry tapped) [onDismissError]
 * runs, so the caller clears the error from its state and the same failure can show again
 * later. If [onRetry] is non-null the snackbar offers [retryLabel]; tapping it clears the
 * error first and then calls [onRetry].
 *
 * Window insets are left to the app root, which already pads for safe drawing.
 */
@Composable
fun AvalonScreenScaffold(
    errorMessage: String?,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
    retryLabel: String = "Retry",
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val dismiss by rememberUpdatedState(onDismissError)
    val retry by rememberUpdatedState(onRetry)

    // Keyed on the message: a new error cancels the snackbar showing the old one; the error
    // clearing (null) cancels it too.
    LaunchedEffect(errorMessage) {
        val message = errorMessage ?: return@LaunchedEffect
        val retryAction = retry
        val result = snackbarHostState.showSnackbar(
            message = message,
            actionLabel = if (retryAction != null) retryLabel else null,
            withDismissAction = true,
            duration = SnackbarDuration.Long,
        )
        dismiss()
        if (result == SnackbarResult.ActionPerformed) retryAction?.invoke()
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = topBar,
        bottomBar = bottomBar,
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0),
        content = content,
    )
}
