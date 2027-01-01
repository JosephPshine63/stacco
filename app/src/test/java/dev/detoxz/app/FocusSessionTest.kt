package dev.detoxz.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusSessionTest {

    private val now = 1_000_000_000L
    private val chosen = "com.example.chosen"
    private fun session(minutes: Int) =
        FocusSession(setOf(chosen), now + minutes * FocusSession.MINUTE_MS)

    @Test
    fun `blocca solo le app scelte`() {
        assertTrue(session(30).blocks(chosen, now))
        assertFalse(session(30).blocks("com.example.other", now))
        assertFalse(session(30).blocks(null, now))
    }

    @Test
    fun `finisce da solo all'ora prevista`() {
        val end = now + 30 * FocusSession.MINUTE_MS
        assertTrue(session(30).blocks(chosen, end - 1))
        assertFalse(session(30).blocks(chosen, end))
    }

    @Test
    fun `senza una sessione non blocca nulla`() {
        assertFalse(FocusSession(setOf(chosen)).blocks(chosen, now))
    }

    @Test
    fun `l'orologio spostato indietro non prolunga il blocco`() {
        val longest = session(FocusSession.MAX_MINUTES)
        assertTrue(longest.isActive(now))
        assertFalse(longest.isActive(now - 1))
    }
}
