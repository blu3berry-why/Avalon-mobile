package hu.blu3berry.avalon.auth

/**
 * The auth service's guest-nickname rule, checked on the device so an invalid nickname never
 * makes a request: trimmed, 1–20 characters, each a Unicode letter, a decimal digit, a space,
 * `_` or `-`.
 *
 * `isLetter()` (Lu/Ll/Lt/Lm/Lo) and `isDigit()` (Nd) match the server's Python `isalpha()` and
 * `isdecimal()`. The server also NFC-normalises first; this does not, so a decomposed accent or a
 * letter outside the BMP is refused here although the server would take it. The client is only
 * ever stricter, never looser.
 */
object GuestNickname {
    const val MAX_LENGTH = 20

    /** Same sentence the server sends with its 400, so both paths read the same. */
    const val RULE_MESSAGE = "nickname must be 1-20 letters, digits, spaces, _ or -"

    fun isValid(raw: String): Boolean {
        val nickname = raw.trim()
        return nickname.length in 1..MAX_LENGTH && nickname.all(::isAllowed)
    }

    private fun isAllowed(c: Char): Boolean =
        c.isLetter() || c.isDigit() || c == ' ' || c == '_' || c == '-'
}
