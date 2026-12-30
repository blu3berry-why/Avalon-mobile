package hu.blu3berry.avalon.designsystem.foundation.theme

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp

/** How much horizontal room the app has: phone, tablet portrait, or tablet landscape / desktop / browser. */
enum class AvalonWidthClass {
    COMPACT,
    MEDIUM,
    EXPANDED,
    ;

    companion object {
        /** The class for [width]; a width exactly on a breakpoint belongs to the larger class. */
        fun fromWidth(width: Dp, sizes: AvalonSizes = AvalonSizes()): AvalonWidthClass = when {
            width >= sizes.expandedBreakpoint -> EXPANDED
            width >= sizes.mediumBreakpoint -> MEDIUM
            else -> COMPACT
        }
    }
}

val LocalWidthClass = staticCompositionLocalOf { AvalonWidthClass.COMPACT }

val MaterialTheme.widthClass: AvalonWidthClass
    @ReadOnlyComposable
    @Composable
    get() = LocalWidthClass.current

/** Classifies the width this composable is given and provides it to [content]. Place it once, at the root. */
@Composable
fun ProvideWidthClass(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val sizes = MaterialTheme.sizes
    BoxWithConstraints(modifier = modifier) {
        CompositionLocalProvider(
            LocalWidthClass provides AvalonWidthClass.fromWidth(maxWidth, sizes),
            content = content,
        )
    }
}
