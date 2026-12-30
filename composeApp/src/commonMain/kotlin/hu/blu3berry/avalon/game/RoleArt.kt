package hu.blu3berry.avalon.game

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import hu.blu3berry.avalon.core.domain.model.Role
import hu.blu3berry.avalon.designsystem.foundation.theme.sizes
import hu.blu3berry.avalon.resources.Res
import hu.blu3berry.avalon.resources.role_arnold
import hu.blu3berry.avalon.resources.role_assassin
import hu.blu3berry.avalon.resources.role_merlin
import hu.blu3berry.avalon.resources.role_minion_of_mordred
import hu.blu3berry.avalon.resources.role_mordred
import hu.blu3berry.avalon.resources.role_morgana
import hu.blu3berry.avalon.resources.role_oberon
import hu.blu3berry.avalon.resources.role_percival
import hu.blu3berry.avalon.resources.role_servant_of_arthur
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/** The picture for a role. Exhaustive: a new [Role] does not compile until it has art. */
fun Role.artRes(): DrawableResource = when (this) {
    Role.PERCIVAL -> Res.drawable.role_percival
    Role.MERLIN -> Res.drawable.role_merlin
    Role.SERVANT_OF_ARTHUR -> Res.drawable.role_servant_of_arthur
    Role.ARNOLD -> Res.drawable.role_arnold
    Role.ASSASSIN -> Res.drawable.role_assassin
    Role.MORGANA -> Res.drawable.role_morgana
    Role.MORDRED -> Res.drawable.role_mordred
    Role.OBERON -> Res.drawable.role_oberon
    Role.MINION_OF_MORDRED -> Res.drawable.role_minion_of_mordred
}

/** A role's picture at the design-system art size. */
@Composable
fun RoleArt(role: Role, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(role.artRes()),
        contentDescription = role.displayName,
        modifier = modifier.size(MaterialTheme.sizes.roleArt),
    )
}
