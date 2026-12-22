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

/** Renders [content] in the app theme on a 360 x 800 dp phone at 2x and writes it to [file]. */
fun renderToPng(file: File, dark: Boolean, content: @Composable () -> Unit) {
    ImageComposeScene(width = 720, height = 1600, density = Density(2f)) {
        AvalonTheme(darkTheme = dark) { content() }
    }.use { scene ->
        scene.render() // first frame lays out; the second draws settled content
        val image = scene.render(500_000_000L)
        file.writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.bytes)
    }
}
