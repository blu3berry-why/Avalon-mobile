package hu.blu3berry.avalon.game

import hu.blu3berry.avalon.core.domain.model.Role
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RoleTextTest {

    @Test
    fun `Arnold is a good role whose hint explains the first-king ability`() {
        assertEquals("Arnold", Role.ARNOLD.displayName)
        assertFalse(Role.ARNOLD.isEvil)
        val hint = assertNotNull(Role.ARNOLD.abilityHint)
        assertTrue("first king" in hint)
    }

    @Test
    fun `only Arnold carries an ability hint`() {
        Role.entries.filter { it != Role.ARNOLD }.forEach { assertNull(it.abilityHint, it.name) }
    }
}
