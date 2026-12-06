package hu.blu3berry.avalon.designsystem.foundation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class AvalonSpacing(
    val xs: Dp = 4.dp,
    val sm: Dp = 8.dp,
    val md: Dp = 12.dp,
    val lg: Dp = 24.dp,
    val xl: Dp = 32.dp,
    /** Outer padding of a screen's content. */
    val pagePadding: Dp = 24.dp,
)

val LocalAvalonSpacing = staticCompositionLocalOf { AvalonSpacing() }

val MaterialTheme.spacing: AvalonSpacing
    @ReadOnlyComposable
    @Composable
    get() = LocalAvalonSpacing.current
