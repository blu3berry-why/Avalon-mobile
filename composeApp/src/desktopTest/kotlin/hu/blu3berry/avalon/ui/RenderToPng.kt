package hu.blu3berry.avalon.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import hu.blu3berry.avalon.designsystem.foundation.theme.AvalonTheme
import org.jetbrains.skia.EncodedImageFormat
import java.io.File

/** Where screen render tests write their PNGs, for before/after review of layout changes. */
val screensDir: File get() = File("build/screens").apply { mkdirs() }

/**
 * Renders [content] in the app theme and writes it to [file]. The default is a 360 x 800 dp phone
 * at 2x; store screenshots use 1080 x 2160 (360 x 720 dp at 3x, the 2:1 limit Play accepts).
 */
fun renderToPng(
    file: File,
    dark: Boolean,
    widthPx: Int = 720,
    heightPx: Int = 1600,
    density: Float = 2f,
    content: @Composable () -> Unit,
) {
    ImageComposeScene(width = widthPx, height = heightPx, density = Density(density)) {
        AvalonTheme(darkTheme = dark) { content() }
    }.use { scene ->
        scene.render() // first frame lays out; the second draws settled content
        val image = scene.render(500_000_000L)
        file.writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.bytes)
    }
}
