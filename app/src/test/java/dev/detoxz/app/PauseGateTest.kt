package dev.detoxz.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PauseGateTest {

    private val gate = PauseGate()
    private val start = 1_000_000L

    private fun ask(now: Long, newEntry: Boolean = false, returned: Boolean = false) =
        gate.shouldPause(now, newEntry, returned)

    @Test
    fun `compare in apertura e non mentre si scorre`() {
        assertTrue(ask(start, newEntry = true))
        gate.onContinued(start + 5_000)
        assertFalse(ask(start + 200_000))
    }

    @Test
    fun `la schermata ricreata dopo la pausa non la ripete`() {
        ask(start, newEntry = true)
        gate.onContinued(start + 5_000)
        assertFalse(ask(start + 5_500, newEntry = true))
        assertTrue(ask(start + 5_000 + PauseGate.GRACE_MS, newEntry = true))
    }

    @Test
    fun `tornare dai commenti non la ripete ma dopo un minuto altrove si`() {
        gate.onContinued(start)
        assertFalse(ask(start + 30_000, returned = true))
        assertTrue(ask(start + 30_000 + PauseGate.AWAY_MS + 1, returned = true))
    }
}
