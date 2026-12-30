package hu.blu3berry.avalon.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import hu.blu3berry.avalon.designsystem.foundation.theme.AvalonTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull

class TypographyTest {
    private fun families(): Map<String, FontFamily?> {
        val seen = mutableMapOf<String, FontFamily?>()
        ImageComposeScene(width = 200, height = 200, density = Density(1f)) {
            AvalonTheme {
                val t = MaterialTheme.typography
                seen["display"] = t.displaySmall.fontFamily
                seen["headline"] = t.headlineSmall.fontFamily
                seen["title"] = t.titleLarge.fontFamily
                seen["body"] = t.bodyMedium.fontFamily
                seen["label"] = t.labelMedium.fontFamily
            }
        }.use { scene ->
            scene.render()
            scene.render(500_000_000L)
        }
        return seen
    }

    @Test
    fun display_headline_and_title_use_one_bundled_family() {
        val f = families()
        assertNotNull(f["headline"], "headline has an explicit family")
        assertEquals(f["headline"], f["display"])
        assertEquals(f["headline"], f["title"])
    }

    @Test
    fun body_and_label_keep_the_platform_font() {
        val f = families()
        assertNotEquals(f["headline"], f["body"])
        assertEquals(f["body"], f["label"])
    }
}
