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
    /** Thinnest outline, e.g. an unplayed quest. */
    val hairline: Dp = 1.dp,
    /** One quest on the game's quest track. */
    val questPip: Dp = 44.dp,
    /** One rejected-team marker under the quest track. */
    val proposalPip: Dp = 10.dp,
    /** Initial badge next to a player's name. */
    val playerAvatar: Dp = 28.dp,
    /** Height of the big game-decision buttons (vote, play a card). */
    val decisionButtonHeight: Dp = 56.dp,
    /** Width from which the layout is [AvalonWidthClass.MEDIUM] (tablet portrait). */
    val mediumBreakpoint: Dp = 600.dp,
    /** Width from which the layout is [AvalonWidthClass.EXPANDED] (tablet landscape, desktop, browser). */
    val expandedBreakpoint: Dp = 840.dp,
    /** Max width of a two-pane layout, so a very wide window keeps its panes together. */
    val wideContentMaxWidth: Dp = 1040.dp,
)

val LocalAvalonSizes = staticCompositionLocalOf { AvalonSizes() }

val MaterialTheme.sizes: AvalonSizes
    @ReadOnlyComposable
    @Composable
    get() = LocalAvalonSizes.current
