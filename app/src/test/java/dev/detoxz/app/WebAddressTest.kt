package dev.detoxz.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WebAddressTest {

    private fun target(text: String) = WebAddress.parse(text).videoTarget()
    private fun site(text: String, rule: String) = WebAddress.parse(text).matchesSite(rule)
    private fun search(text: String, words: String) = WebAddress.parse(text).searchesFor(words)

    @Test
    fun `riconosce Shorts e Reels con e senza https`() {
        assertEquals(BlockerConfig.youtube, target("https://www.youtube.com/shorts/abc?si=1"))
        assertEquals(BlockerConfig.youtube, target("m.youtube.com/shorts/abc"))
        assertEquals(BlockerConfig.instagram, target("instagram.com/reel/abc/"))
        assertEquals(BlockerConfig.instagram, target("www.instagram.com/reels/abc"))
        assertEquals(BlockerConfig.instagram, target("instagram.com/nome/reel/abc"))
    }

    @Test
    fun `ignora video normali profili e siti simili`() {
        assertNull(target("youtube.com/watch?v=shorts"))
        assertNull(target("youtube.com/@shorts"))
        assertNull(target("instagram.com/nome/reels/"))
        assertNull(target("notyoutube.com/shorts/abc"))
        assertNull(target("youtube.com.example.org/shorts/abc"))
        assertNull(target("youtube.com@example.org/shorts/abc"))
        assertNull(target("cerca youtube.com/shorts/abc"))
    }

    @Test
    fun `un sito vale per i sottodomini ma non per i nomi simili`() {
        assertTrue(site("https://news.example.com/a", "example.com"))
        assertTrue(site("EXAMPLE.com:8080", "https://www.example.com/"))
        assertFalse(site("myexample.com", "example.com"))
        assertFalse(site("example.com", "news.example.com"))
        assertFalse(site("example.com", "example"))
    }

    @Test
    fun `un sito con percorso blocca solo quella parte`() {
        assertTrue(site("reddit.com/r/Gioco/post", "reddit.com/r/gioco"))
        assertFalse(site("reddit.com/r/giochi", "reddit.com/r/gioco"))
        assertFalse(site("reddit.com", "reddit.com/r/gioco"))
    }

    @Test
    fun `trova le parole cercate solo se intere`() {
        assertTrue(search("google.com/search?client=x&q=Scommesse+online", "scommesse"))
        assertTrue(search("google.com/search?q=casin%C3%B2%20online", "casino online"))
        assertTrue(search("scommesse online", "scommesse"))
        assertFalse(search("google.com/search?q=scommessella", "scommesse"))
        assertFalse(search("google.com/search?q=online+casino", "casino online"))
        assertFalse(search("example.com/scommesse", "scommesse"))
        assertFalse(search("google.com/search?q=meteo", "  "))
    }

    @Test
    fun `un testo malformato non fa errori`() {
        assertTrue(search("google.com/search?q=100%+scommesse", "scommesse"))
        assertNull(WebAddress.parse("").host)
        assertFalse(search("", "scommesse"))
    }
}
