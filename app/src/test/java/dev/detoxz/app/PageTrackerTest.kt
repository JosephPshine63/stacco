package dev.detoxz.app

import dev.detoxz.app.PageTracker.Page
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PageTrackerTest {

    private val tracker = PageTracker()

    private fun still(id: Int) = tracker.onVisiblePages(listOf(Page(id, 94)))
    private fun moving(above: Int, below: Int) =
        tracker.onVisiblePages(listOf(Page(above, 94), Page(below, 800)))

    @Test
    fun `avanti e poi indietro`() {
        assertEquals(0, still(1))
        assertNull(moving(1, 2))
        assertEquals(1, still(2))
        assertNull(moving(2, 3))
        assertEquals(2, still(3))
        assertNull(moving(2, 3))
        assertEquals(1, still(2))
    }

    @Test
    fun `scorrimento annullato e letture ripetute non cambiano posizione`() {
        still(1)
        moving(1, 2)
        assertNull(still(1))
        assertNull(still(1))
        assertNull(tracker.onVisiblePages(emptyList()))
    }

    @Test
    fun `una vista riusata vale come elemento nuovo`() {
        still(1)
        moving(1, 2)
        still(2)
        moving(2, 1)
        assertEquals(2, still(1))
    }

    @Test
    fun `passaggio non osservato vale come avanti`() {
        still(1)
        assertEquals(1, still(2))
    }

    @Test
    fun `dopo il reset si riparte da zero`() {
        still(1)
        still(2)
        tracker.reset()
        assertEquals(0, still(2))
    }
}
