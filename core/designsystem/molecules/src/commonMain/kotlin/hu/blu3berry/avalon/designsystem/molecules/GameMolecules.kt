package hu.blu3berry.avalon.designsystem.molecules

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import hu.blu3berry.avalon.designsystem.atoms.AvalonCard
import hu.blu3berry.avalon.designsystem.atoms.AvalonChoiceChip
import hu.blu3berry.avalon.designsystem.atoms.AvalonPip
import hu.blu3berry.avalon.designsystem.atoms.AvalonTextButton
import hu.blu3berry.avalon.designsystem.atoms.PlayerAvatar
import hu.blu3berry.avalon.designsystem.atoms.QuestMark
import hu.blu3berry.avalon.designsystem.atoms.QuestPip
import hu.blu3berry.avalon.designsystem.atoms.contentWidth
import hu.blu3berry.avalon.designsystem.foundation.theme.spacing

/** Screen title row: [title] and [subtitle] on the left, one low-emphasis action on the right. */
@Composable
fun AvalonTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
    destructiveAction: Boolean = false,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = MaterialTheme.spacing.lg, vertical = MaterialTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            subtitle?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        actionLabel?.let { AvalonTextButton(text = it, onClick = onAction, destructive = destructiveAction) }
    }
}

/**
 * The five quests and, under them, how many teams were rejected this round. [current] is the
 * 1-based quest being played now, outlined in the primary colour.
 */
@Composable
fun QuestTrack(
    marks: List<QuestMark>,
    current: Int?,
    rejectedTeams: Int,
    modifier: Modifier = Modifier,
    maxRejections: Int = 5,
) {
    AvalonCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            marks.forEachIndexed { index, mark ->
                QuestPip(number = index + 1, mark = mark, current = current == index + 1)
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.xs),
        ) {
            Text(
                "Rejected teams",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = MaterialTheme.spacing.xs),
            )
            repeat(maxRejections) { AvalonPip(filled = it < rejectedTeams) }
        }
    }
}

/**
 * The player's secret role. Hidden by default (others may glance at the phone); [onToggle]
 * reveals it in place, so the rest of the screen does not move. [art] is the role's picture; it is
 * composed only while the role is revealed, so a hidden card leaks nothing.
 */
@Composable
fun RoleCard(
    visible: Boolean,
    roleName: String,
    roleColor: Color,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    details: List<String> = emptyList(),
    art: (@Composable () -> Unit)? = null,
) {
    AvalonCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (visible && art != null) {
                art()
                Spacer(Modifier.width(MaterialTheme.spacing.md))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Your role",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (visible) {
                    Text(roleName, style = MaterialTheme.typography.headlineSmall, color = roleColor)
                } else {
                    Text("Hidden", style = MaterialTheme.typography.headlineSmall)
                }
            }
            AvalonTextButton(text = if (visible) "Hide" else "Show", onClick = onToggle)
        }
        if (visible) {
            details.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
        }
    }
}

/** What is happening now: a [title], an optional [hint], then the phase's own [content]. */
@Composable
fun PhaseCard(
    title: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    content: @Composable () -> Unit = {},
) {
    AvalonCard(modifier = modifier) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        hint?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        content()
    }
}

/** One player as shown in a team or a player list. */
data class PlayerChoice(val name: String, val tag: String? = null)

/**
 * Players as selectable chips, two per row on a phone. With [onToggle] null they are shown
 * read-only (e.g. the proposed team): same look, no action.
 */
@Composable
fun PlayerChoiceGrid(
    players: List<PlayerChoice>,
    selected: Set<String>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onToggle: ((String) -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.sm),
    ) {
        players.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.sm)) {
                pair.forEach { player ->
                    AvalonChoiceChip(
                        label = player.name,
                        supportingText = player.tag,
                        selected = player.name in selected,
                        onClick = { onToggle?.invoke(player.name) },
                        enabled = enabled,
                        leading = { PlayerAvatar(player.name) },
                        modifier = Modifier.weight(1f),
                    )
                }
                // An odd last player keeps half the width, like the others.
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/**
 * The action area pinned to the bottom of a screen, so the main decision always sits under
 * the thumb in the same place. Holds either actions ([content]) or a waiting [status] line.
 */
@Composable
fun BottomActionBar(
    modifier: Modifier = Modifier,
    status: String? = null,
    content: @Composable RowScope.() -> Unit = {},
) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(MaterialTheme.spacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.sm),
        ) {
            status?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                modifier = Modifier.contentWidth(),
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.md),
                content = content,
            )
        }
    }
}
