package hu.blu3berry.avalon.layout

import androidx.compose.ui.unit.dp
import hu.blu3berry.avalon.designsystem.foundation.theme.AvalonWidthClass
import kotlin.test.Test
import kotlin.test.assertEquals

class WidthClassTest {
    private fun classOf(dp: Int) = AvalonWidthClass.fromWidth(dp.dp)

    @Test
    fun phone_widths_are_compact() {
        assertEquals(AvalonWidthClass.COMPACT, classOf(320))
        assertEquals(AvalonWidthClass.COMPACT, classOf(359))
        assertEquals(AvalonWidthClass.COMPACT, classOf(599))
    }

    @Test
    fun medium_starts_at_600() {
        assertEquals(AvalonWidthClass.MEDIUM, classOf(600))
        assertEquals(AvalonWidthClass.MEDIUM, classOf(839))
    }

    @Test
    fun expanded_starts_at_840() {
        assertEquals(AvalonWidthClass.EXPANDED, classOf(840))
        assertEquals(AvalonWidthClass.EXPANDED, classOf(1920))
    }
}
