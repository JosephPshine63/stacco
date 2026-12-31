package dev.detoxz.app

import org.junit.Assert.assertEquals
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

    @Test
    fun `da un link aspetta che l'app abbia finito di aprirsi`() {
        gate.onRequested(start, fromLink = true)
        assertEquals(PauseGate.SETTLE_MS, gate.waitBeforeShow(start))
        gate.onWindowChanged(start + 300)
        assertEquals(300L, gate.waitBeforeShow(start + 500))
        assertEquals(0L, gate.waitBeforeShow(start + 800))
    }

    @Test
    fun `l'attesa ha un massimo e fuori dai link non c'e`() {
        gate.onRequested(start, fromLink = true)
        gate.onWindowChanged(start + PauseGate.SETTLE_MAX_MS - 1)
        assertEquals(0L, gate.waitBeforeShow(start + PauseGate.SETTLE_MAX_MS))
        gate.onRequested(start, fromLink = false)
        assertEquals(0L, gate.waitBeforeShow(start))
    }

    @Test
    fun `coperta appena comparsa riprende una volta sola`() {
        gate.onRequested(start, fromLink = true)
        gate.onShown(start)
        assertTrue(gate.canResume(start + 376))
        assertFalse(gate.canResume(start + PauseGate.COVERED_MS))
        gate.onResumed()
        gate.onShown(start + 600)
        assertFalse(gate.canResume(start + 700))
        gate.onRequested(start + 5_000, fromLink = true)
        gate.onShown(start + 5_500)
        assertTrue(gate.canResume(start + 5_600))
    }
}
