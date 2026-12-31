package dev.detoxz.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShortsPolicyTest {

    private class FakeStore(
        override var mode: ShortsMode,
        override var limit: Int = 3,
        override var seenToday: Int = 0,
        override var blockSection: Boolean = false,
    ) : ShortsStore

    @Test
    fun `blocca chiude subito e non conta`() {
        val store = FakeStore(ShortsMode.BLOCK)
        assertTrue(ShortsPolicy(store).onShortsVisible())
        assertEquals(0, store.seenToday)
    }

    @Test
    fun `consenti non chiude mai`() {
        val policy = ShortsPolicy(FakeStore(ShortsMode.ALLOW))
        policy.onShortsVisible()
        (0..20).forEach(policy::onPage)
        assertFalse(policy.onShortsVisible())
    }

    @Test
    fun `limite lascia vedere N Shorts e chiude al successivo`() {
        val store = FakeStore(ShortsMode.LIMIT, limit = 3)
        val policy = ShortsPolicy(store)
        assertFalse(policy.onShortsVisible())
        policy.onPage(0)
        policy.onPage(1)
        policy.onPage(2)
        assertFalse(policy.onShortsVisible())
        policy.onPage(3)
        assertTrue(policy.onShortsVisible())
        assertEquals(3, store.seenToday)
    }

    @Test
    fun `eventi ripetuti e ritorno indietro non contano`() {
        val store = FakeStore(ShortsMode.LIMIT)
        val policy = ShortsPolicy(store)
        repeat(5) { policy.onShortsVisible() }
        listOf(0, 0, 1, 1, 0, 1).forEach(policy::onPage)
        assertEquals(2, store.seenToday)
    }

    @Test
    fun `uscire e rientrare non azzera il limite`() {
        val policy = ShortsPolicy(FakeStore(ShortsMode.LIMIT, limit = 1))
        assertFalse(policy.onShortsVisible())
        policy.onShortsLeft()
        assertTrue(policy.onShortsVisible())
    }

    @Test
    fun `la sezione si chiude solo se scelto e in ogni modalita`() {
        ShortsMode.entries.forEach { mode ->
            val store = FakeStore(mode)
            val policy = ShortsPolicy(store)
            assertFalse(policy.closesSection)
            store.blockSection = true
            assertTrue(policy.closesSection)
        }
    }

    @Test
    fun `bloccare la sezione non cambia la scelta per gli altri Shorts`() {
        val store = FakeStore(ShortsMode.LIMIT, limit = 1, blockSection = true)
        val policy = ShortsPolicy(store)
        assertFalse(policy.onShortsVisible())
        assertEquals(1, store.seenToday)
        policy.onShortsLeft()
        assertTrue(policy.onShortsVisible())
    }
}
