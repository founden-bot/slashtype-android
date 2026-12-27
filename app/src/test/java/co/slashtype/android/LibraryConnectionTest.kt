package co.slashtype.android

import org.junit.Assert.*
import org.junit.Test

class LibraryConnectionTest {
    @Test fun changingLibraryRetiresPendingDownloads() {
        val c = LibraryConnection("first")
        val pending = c.startRead()!!
        c.change(null)
        assertFalse(c.current(pending))
        assertNull(c.startRead())
        c.change("second")
        val fresh = c.startRead()!!
        assertFalse(c.current(pending))
        assertEquals("first", pending.key)
        assertEquals("second", fresh.key)
        assertTrue(c.current(fresh))
    }

    @Test fun returningFromCheckoutSupersedesAnEarlierFreePlan() {
        val c = LibraryConnection("same")
        val before = c.startRead()!!
        val after = c.startRead()!!
        assertTrue(c.current(after))
        assertFalse(c.current(before))
        c.change("same")
        assertFalse(c.current(after))
    }
}
