package dev.detoxz.app

import org.junit.Assert.assertEquals
import org.junit.Test

class PagerTrackerTest {

    private val tracker = PagerTracker()

    private fun scroll(pager: Int, vararg indexes: Int) = indexes.forEach { tracker.onScrolled(pager, it) }

    @Test
    fun `sequenza registrata da una chat`() {
        scroll(1, 0)
        tracker.start(1)
        scroll(1, 0, 1, 1, 1, 1, 2, 2, 2)
        assertEquals(2, tracker.sinceStart)
    }

    @Test
    fun `la scheda che riprende da dove era rimasta riparte da zero`() {
        tracker.start(1)
        scroll(1, 1, 2, 3)
        tracker.start(1)
        assertEquals(0, tracker.sinceStart)
        scroll(1, 3, 4)
        assertEquals(1, tracker.sinceStart)
    }

    @Test
    fun `tornare indietro non fa avanzare`() {
        tracker.start(1)
        scroll(1, 1, 2, 1)
        assertEquals(1, tracker.sinceStart)
        scroll(1, 2)
        assertEquals(2, tracker.sinceStart)
    }

    @Test
    fun `una lista ricaricata mostra elementi nuovi`() {
        tracker.start(1)
        scroll(1, 1, 2, 3, 0)
        assertEquals(4, tracker.sinceStart)
        scroll(1, 1)
        assertEquals(5, tracker.sinceStart)
    }

    @Test
    fun `una lista diversa non eredita la posizione`() {
        tracker.start(1)
        scroll(1, 1, 2)
        scroll(2, 0)
        tracker.start(2)
        scroll(2, 1)
        assertEquals(1, tracker.sinceStart)
    }
}
