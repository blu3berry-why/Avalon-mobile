package hu.blu3berry.avalon.designsystem.atoms

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import hu.blu3berry.avalon.designsystem.foundation.theme.extended
import hu.blu3berry.avalon.designsystem.foundation.theme.sizes
import hu.blu3berry.avalon.designsystem.foundation.theme.spacing

/** A tonal panel that groups one part of a screen (the quest track, your role, the phase). */
@Composable
fun AvalonCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.contentWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(MaterialTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.md),
            content = content,
        )
    }
}

/** Which side a quest went to, or not played yet. */
enum class QuestMark { PENDING, GOOD, EVIL }

/** One quest on the track: its number, filled with the winning side's colour once played. */
@Composable
fun QuestPip(number: Int, mark: QuestMark, current: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val fill = when (mark) {
        QuestMark.GOOD -> colors.extended.good
        QuestMark.EVIL -> colors.extended.evil
        QuestMark.PENDING -> Color.Transparent
    }
    val content = if (mark == QuestMark.PENDING) colors.onSurfaceVariant else colors.surface
    Surface(
        modifier = modifier.size(MaterialTheme.sizes.questPip),
        shape = CircleShape,
        color = fill,
        border = if (mark == QuestMark.PENDING) {
            BorderStroke(
                if (current) MaterialTheme.sizes.inlineProgressStroke else MaterialTheme.sizes.hairline,
                if (current) colors.primary else colors.outlineVariant,
            )
        } else {
            null
        },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text("$number", style = MaterialTheme.typography.titleMedium, color = content)
        }
    }
}

/** A small dot that is filled once [filled]; used to count rejected teams. */
@Composable
fun AvalonPip(filled: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.size(MaterialTheme.sizes.proposalPip),
        shape = CircleShape,
        color = if (filled) colors.extended.evil else colors.surfaceVariant,
    ) {}
}

/** A round badge with the first letter of [name]. */
@Composable
fun PlayerAvatar(name: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.size(MaterialTheme.sizes.playerAvatar),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                name.firstOrNull()?.uppercase() ?: "?",
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** A selectable token: a player in a team pick, or a suspect in the Merlin guess. */
@Composable
fun AvalonChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    supportingText: String? = null,
    leading: (@Composable () -> Unit)? = null,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Column {
                Text(label, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                supportingText?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        },
        modifier = modifier.heightIn(min = MaterialTheme.sizes.decisionButtonHeight),
        enabled = enabled,
        leadingIcon = leading,
        shape = MaterialTheme.shapes.medium,
    )
}

/** How a decision button is coloured: by side, or neutral for choices that aren't about sides. */
enum class DecisionTone { NEUTRAL, GOOD, EVIL }

/**
 * A big game decision (Approve/Reject, Succeed/Fail). Every option of one decision gets the
 * same size and weight, so the layout never nudges a player towards one answer.
 */
@Composable
fun AvalonDecisionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tone: DecisionTone = DecisionTone.NEUTRAL,
) {
    val colors = MaterialTheme.colorScheme
    val (container, content) = when (tone) {
        DecisionTone.NEUTRAL -> colors.secondaryContainer to colors.onSecondaryContainer
        DecisionTone.GOOD -> colors.extended.good to colors.surface
        DecisionTone.EVIL -> colors.extended.evil to colors.surface
    }
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = MaterialTheme.sizes.decisionButtonHeight),
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = content),
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium)
    }
}
