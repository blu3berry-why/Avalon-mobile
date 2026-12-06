package hu.blu3berry.avalon.designsystem.molecules

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import hu.blu3berry.avalon.designsystem.atoms.AvalonProgress
import hu.blu3berry.avalon.designsystem.foundation.theme.spacing

/**
 * The standard screen body: page padding, horizontally centred, token spacing between items.
 * [centerVertically] is for short forms (login, home); long screens scroll from the top.
 */
@Composable
fun ScreenContent(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    scrollable: Boolean = true,
    centerVertically: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val spacing = MaterialTheme.spacing
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
            .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
            .padding(spacing.pagePadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = if (centerVertically) {
            Arrangement.spacedBy(spacing.md, Alignment.CenterVertically)
        } else {
            Arrangement.spacedBy(spacing.md)
        },
        content = content,
    )
}

/** Whole-screen loading state, e.g. while the app checks for a stored session. */
@Composable
fun FullScreenLoading(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        AvalonProgress()
    }
}
