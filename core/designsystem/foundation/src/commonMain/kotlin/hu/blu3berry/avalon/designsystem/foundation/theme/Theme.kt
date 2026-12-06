package hu.blu3berry.avalon.designsystem.foundation.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Semantic colours Material's scheme has no role for. */
@Immutable
data class ExtendedColors(
    /** Loyal servants of Arthur. */
    val good: Color,
    /** Minions of Mordred. */
    val evil: Color,
)

internal val LightExtendedColors = ExtendedColors(good = AvalonGoodLight, evil = AvalonEvilLight)
internal val DarkExtendedColors = ExtendedColors(good = AvalonGoodDark, evil = AvalonEvilDark)

val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }

val ColorScheme.extended: ExtendedColors
    @ReadOnlyComposable
    @Composable
    get() = LocalExtendedColors.current

internal val LightColorScheme = lightColorScheme(
    primary = AvalonPrimaryLight,
    secondary = AvalonSecondaryLight,
    tertiary = AvalonTertiaryLight,
)

internal val DarkColorScheme = darkColorScheme(
    primary = AvalonPrimaryDark,
    secondary = AvalonSecondaryDark,
    tertiary = AvalonTertiaryDark,
)
