package hu.blu3berry.avalon.auth

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Mirrors the server's ForwardAuth nickname cases, so the two rules stay in step. */
class GuestNicknameTest {

    @Test
    fun `accepts letters, digits, spaces, underscore and dash`() {
        for (nickname in listOf("Merlin", "Sir Lancelot", "under_score-dash 42", "Árvíztűrő", "Мерлин", "a", "a".repeat(20))) {
            assertTrue(GuestNickname.isValid(nickname), nickname)
        }
    }

    @Test
    fun `trims before checking the length`() {
        assertTrue(GuestNickname.isValid("  ${"a".repeat(20)}  "))
    }

    @Test
    fun `rejects empty, blank and too long`() {
        for (nickname in listOf("", "   ", "a".repeat(21))) {
            assertFalse(GuestNickname.isValid(nickname), "'$nickname'")
        }
    }

    @Test
    fun `rejects other characters`() {
        // # would forge a guest suffix; tab/newline are not "a space"; ² is not a decimal digit.
        for (nickname in listOf("Merlin#1234", "a.b", "a@b", "a\tb", "a\nb", "wizard!", "x²", "\uD83D\uDE00")) {
            assertFalse(GuestNickname.isValid(nickname), nickname)
        }
    }
}
