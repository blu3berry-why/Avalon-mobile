package hu.blu3berry.avalon.designsystem.molecules

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import hu.blu3berry.avalon.designsystem.foundation.theme.sizes
import hu.blu3berry.avalon.designsystem.foundation.theme.spacing

/**
 * Two equal panes side by side for wide windows, centred under the wide content max width.
 * Each pane scrolls on its own, so a long [end] never moves [start]. Use it only when
 * `MaterialTheme.widthClass` is expanded; on narrower widths stack the same content in
 * [ScreenContent].
 */
@Composable
fun TwoPaneContent(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    start: @Composable ColumnScope.() -> Unit,
    end: @Composable ColumnScope.() -> Unit,
) {
    val spacing = MaterialTheme.spacing
    Box(
        modifier = modifier.fillMaxSize().padding(contentPadding),
        contentAlignment = Alignment.TopCenter,
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = MaterialTheme.sizes.wideContentMaxWidth)
                .fillMaxSize()
                .padding(spacing.pagePadding),
            horizontalArrangement = Arrangement.spacedBy(spacing.lg),
        ) {
            Pane(start)
            Pane(end)
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.Pane(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.md),
        content = content,
    )
}
