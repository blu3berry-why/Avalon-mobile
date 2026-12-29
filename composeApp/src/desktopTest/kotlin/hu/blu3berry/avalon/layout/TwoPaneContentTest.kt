package hu.blu3berry.avalon.layout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.use
import hu.blu3berry.avalon.designsystem.foundation.theme.AvalonTheme
import hu.blu3berry.avalon.designsystem.molecules.TwoPaneContent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TwoPaneContentTest {
    private class Bounds { var start = androidx.compose.ui.geometry.Rect.Zero; var end = androidx.compose.ui.geometry.Rect.Zero }

    private fun layout(widthDp: Int): Bounds {
        val bounds = Bounds()
        ImageComposeScene(width = widthDp, height = 600, density = Density(1f)) {
            AvalonTheme {
                TwoPaneContent(
                    start = { Marker { bounds.start = it } },
                    end = { Marker { bounds.end = it } },
                )
            }
        }.use { scene ->
            scene.render()
            scene.render(500_000_000L)
        }
        return bounds
    }

    @Composable
    private fun Marker(onBounds: (androidx.compose.ui.geometry.Rect) -> Unit) {
        Box(Modifier.fillMaxWidth().height(40.dp).onGloballyPositioned { onBounds(it.boundsInRoot()) })
    }

    @Test
    fun panes_sit_side_by_side_at_the_same_height() {
        val b = layout(1024)
        assertTrue(b.start.width > 0 && b.end.width > 0)
        assertTrue(b.end.left >= b.start.right, "end pane starts right of the start pane: $b")
        assertEquals(b.start.top, b.end.top)
        assertEquals(b.start.width, b.end.width, 1f)
    }

    @Test
    fun a_very_wide_window_keeps_the_panes_centred_under_the_max_width() {
        val b = layout(2400)
        val left = b.start.left
        val right = 2400 - b.end.right
        assertEquals(left, right, 1f)
        assertTrue(b.end.right - b.start.left <= 1040f, "panes stay within the wide max width: $b")
    }
}
