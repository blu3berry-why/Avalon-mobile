package hu.blu3berry.avalon.game

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import hu.blu3berry.avalon.core.domain.model.Role
import hu.blu3berry.avalon.designsystem.foundation.theme.AvalonTheme
import hu.blu3berry.avalon.designsystem.molecules.RoleCard
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RoleArtTest {
    private fun render(content: @Composable () -> Unit) {
        ImageComposeScene(width = 400, height = 1200, density = Density(1f)) {
            AvalonTheme { content() }
        }.use { scene ->
            scene.render()
            scene.render(500_000_000L)
        }
    }

    @Test
    fun every_role_has_its_own_picture() {
        val sizes = mutableMapOf<Role, Float>()
        render {
            Column {
                Role.entries.forEach { role ->
                    RoleArt(role, Modifier.onGloballyPositioned { sizes[role] = it.boundsInRoot().width })
                }
            }
        }
        assertEquals(Role.entries.toSet(), sizes.keys, "every role composed its art")
        assertTrue(sizes.values.all { it > 0f })
        assertEquals(Role.entries.size, Role.entries.map { it.artRes() }.distinct().size, "one resource per role")
    }

    @Test
    fun a_revealed_card_shows_the_art() {
        var composed = false
        render { RoleCard(visible = true, roleName = "Merlin", roleColor = androidx.compose.ui.graphics.Color.Unspecified, onToggle = {}, art = { composed = true }) }
        assertTrue(composed)
    }

    @Test
    fun a_hidden_card_composes_no_art() {
        var composed = false
        render { RoleCard(visible = false, roleName = "Merlin", roleColor = androidx.compose.ui.graphics.Color.Unspecified, onToggle = {}, art = { composed = true }) }
        assertFalse(composed)
    }
}
