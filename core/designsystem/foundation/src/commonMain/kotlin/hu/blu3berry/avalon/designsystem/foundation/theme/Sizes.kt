package hu.blu3berry.avalon.designsystem.foundation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class AvalonSizes(
    /** Max width of form controls and content columns, so tablets/desktop don't stretch them. */
    val contentMaxWidth: Dp = 360.dp,
    /** Progress indicator shown inside a button while its action runs. */
    val inlineProgress: Dp = 20.dp,
    val inlineProgressStroke: Dp = 2.dp,
)

val LocalAvalonSizes = staticCompositionLocalOf { AvalonSizes() }

val MaterialTheme.sizes: AvalonSizes
    @ReadOnlyComposable
    @Composable
    get() = LocalAvalonSizes.current
