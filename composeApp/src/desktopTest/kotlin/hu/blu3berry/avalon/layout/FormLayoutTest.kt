package hu.blu3berry.avalon.layout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.use
import hu.blu3berry.avalon.designsystem.atoms.contentWidth
import hu.blu3berry.avalon.designsystem.foundation.theme.AvalonTheme
import hu.blu3berry.avalon.designsystem.molecules.ScreenContent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Login, Home, Lobby and Profile share one composition: [ScreenContent] with [contentWidth] controls.
 * Those screens need Koin view models, so the shared composition is rendered instead.
 */
class FormLayoutTest {
    private fun control(widthDp: Int): Rect {
        var bounds = Rect.Zero
        ImageComposeScene(width = widthDp, height = 600, density = Density(1f)) {
            AvalonTheme {
                ScreenContent(centerVertically = true) {
                    Box(Modifier.contentWidth().height(40.dp).onGloballyPositioned { bounds = it.boundsInRoot() })
                }
            }
        }.use { scene ->
            scene.render()
            scene.render(500_000_000L)
        }
        return bounds
    }

    @Test
    fun forms_stay_centred_and_no_wider_than_the_content_max_width() {
        listOf(840, 1024, 1920).forEach { width ->
            val b = control(width)
            assertTrue(b.width > 0f, "control is laid out at $width dp")
            assertEquals(b.left, width - b.right, 1f, "centred at $width dp: $b")
            assertTrue(b.width <= 360f, "no wider than the content max width at $width dp: $b")
        }
    }
}
