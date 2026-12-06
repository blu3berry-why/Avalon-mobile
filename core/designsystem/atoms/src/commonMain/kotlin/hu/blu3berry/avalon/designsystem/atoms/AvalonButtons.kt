package hu.blu3berry.avalon.designsystem.atoms

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import hu.blu3berry.avalon.designsystem.foundation.theme.sizes

/** Width shared by every full-width control: fills the column up to the content max width. */
@Composable
fun Modifier.contentWidth(): Modifier =
    widthIn(max = MaterialTheme.sizes.contentMaxWidth).fillMaxWidth()

/** Primary action. While [loading], shows a small spinner instead of [text] and ignores clicks. */
@Composable
fun AvalonButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    Button(onClick = onClick, enabled = enabled && !loading, modifier = modifier) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(MaterialTheme.sizes.inlineProgress),
                strokeWidth = MaterialTheme.sizes.inlineProgressStroke,
                color = LocalContentColor.current,
            )
        } else {
            Text(text)
        }
    }
}

/** Secondary action. */
@Composable
fun AvalonOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    OutlinedButton(onClick = onClick, enabled = enabled, modifier = modifier) { Text(text) }
}

/** Low-emphasis action. [destructive] colours it as a dangerous action (delete, leave). */
@Composable
fun AvalonTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    destructive: Boolean = false,
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        colors = if (destructive) {
            ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
        } else {
            ButtonDefaults.textButtonColors()
        },
    ) {
        Text(text)
    }
}
