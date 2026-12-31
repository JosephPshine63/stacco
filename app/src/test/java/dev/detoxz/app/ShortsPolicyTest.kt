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
        override var allowLinks: Boolean = true,
        override var linkExtra: Int = 2,
    ) : ShortsStore

    private fun policy(store: ShortsStore, fromLink: Boolean = false) =
        ShortsPolicy(store).apply { onShortsEntered(fromLink) }

    @Test
    fun `blocca chiude subito e non conta`() {
        val store = FakeStore(ShortsMode.BLOCK)
        assertTrue(policy(store).shouldClose())
        assertEquals(0, store.seenToday)
    }

    @Test
    fun `consenti non chiude mai`() {
        listOf(true, false).forEach { fromLink ->
            val policy = policy(FakeStore(ShortsMode.ALLOW), fromLink)
            (0..20).forEach(policy::onPage)
            assertFalse(policy.shouldClose())
        }
    }

    @Test
    fun `limite lascia vedere N Shorts e chiude al successivo`() {
        val store = FakeStore(ShortsMode.LIMIT, limit = 3)
        val policy = policy(store)
        (0..2).forEach(policy::onPage)
        assertFalse(policy.shouldClose())
        policy.onPage(3)
        assertTrue(policy.shouldClose())
        assertEquals(3, store.seenToday)
    }

    @Test
    fun `eventi ripetuti e ritorno indietro non contano`() {
        val store = FakeStore(ShortsMode.LIMIT)
        val policy = policy(store)
        listOf(0, 0, 1, 1, 0, 1).forEach(policy::onPage)
        assertEquals(2, store.seenToday)
    }

    @Test
    fun `uscire e rientrare non azzera il limite`() {
        val policy = policy(FakeStore(ShortsMode.LIMIT, limit = 1))
        assertFalse(policy.shouldClose())
        policy.onShortsLeft()
        policy.onShortsEntered(fromLink = false)
        assertTrue(policy.shouldClose())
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
        val policy = policy(store)
        assertFalse(policy.shouldClose())
        assertEquals(1, store.seenToday)
    }

    @Test
    fun `da un link se ne vedono altri due e si chiude al terzo`() {
        listOf(ShortsMode.BLOCK, ShortsMode.LIMIT).forEach { mode ->
            val store = FakeStore(mode, limit = 1, seenToday = 1)
            val policy = policy(store, fromLink = true)
            (0..2).forEach(policy::onPage)
            assertFalse(policy.shouldClose())
            policy.onPage(3)
            assertTrue(policy.shouldClose())
            assertEquals(1, store.seenToday)
        }
    }

    @Test
    fun `soglia zero lascia vedere solo lo Short del link`() {
        val policy = policy(FakeStore(ShortsMode.BLOCK, linkExtra = 0), fromLink = true)
        policy.onPage(0)
        assertFalse(policy.shouldClose())
        policy.onPage(1)
        assertTrue(policy.shouldClose())
    }

    @Test
    fun `con i link non consentiti vale la scelta normale`() {
        assertTrue(policy(FakeStore(ShortsMode.BLOCK, allowLinks = false), fromLink = true).shouldClose())
    }

    @Test
    fun `ogni link riparte da capo anche sopra un altro`() {
        val policy = policy(FakeStore(ShortsMode.BLOCK), fromLink = true)
        (0..3).forEach(policy::onPage)
        assertTrue(policy.shouldClose())
        policy.onShortsEntered(fromLink = true)
        assertFalse(policy.shouldClose())
    }

    @Test
    fun `si riprende la schermata solo se il limite non era raggiunto`() {
        val policy = ShortsPolicy(FakeStore(ShortsMode.LIMIT, limit = 1))
        assertFalse(policy.canResume)
        policy.onShortsEntered(fromLink = false)
        assertTrue(policy.canResume)
        policy.onPage(1)
        assertFalse(policy.canResume)
    }

    @Test
    fun `rinunciare durante la pausa restituisce il video al limite`() {
        val store = FakeStore(ShortsMode.LIMIT, seenToday = 1)
        policy(store).onEntryCancelled()
        assertEquals(1, store.seenToday)
        policy(store, fromLink = true).onEntryCancelled()
        assertEquals(1, store.seenToday)
    }
}
