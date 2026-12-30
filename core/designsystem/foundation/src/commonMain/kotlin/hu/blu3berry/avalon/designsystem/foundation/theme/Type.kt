package hu.blu3berry.avalon.designsystem.foundation.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import hu.blu3berry.avalon.designsystem.foundation.resources.Res
import hu.blu3berry.avalon.designsystem.foundation.resources.cinzel_medium
import org.jetbrains.compose.resources.Font

/**
 * Material type scale with Cinzel (Medium, the one weight the pre-migration app shipped) on the
 * display, headline and title styles. Body and label text keep the platform font. The font file
 * is a resource of this module; nothing else names it.
 */
@Composable
internal fun avalonTypography(): Typography {
    val cinzel = FontFamily(Font(Res.font.cinzel_medium, FontWeight.Medium))
    return remember(cinzel) {
        val base = Typography()
        fun TextStyle.display() = copy(fontFamily = cinzel)
        base.copy(
            displayLarge = base.displayLarge.display(),
            displayMedium = base.displayMedium.display(),
            displaySmall = base.displaySmall.display(),
            headlineLarge = base.headlineLarge.display(),
            headlineMedium = base.headlineMedium.display(),
            headlineSmall = base.headlineSmall.display(),
            titleLarge = base.titleLarge.display(),
            titleMedium = base.titleMedium.display(),
            titleSmall = base.titleSmall.display(),
        )
    }
}
