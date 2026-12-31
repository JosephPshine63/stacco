package dev.detoxz.app

enum class ShortsMode { BLOCK, LIMIT, ALLOW }

/** Dove si leggono le scelte dell'utente e si tiene il conteggio di oggi. */
interface ShortsStore {
    val mode: ShortsMode
    val limit: Int
    val blockSection: Boolean
    var seenToday: Int
}

/** Decide se la schermata Shorts va chiusa. Non dipende da Android, quindi si può testare. */
class ShortsPolicy(private val store: ShortsStore) {

    private var inShorts = false
    private var denied = false
    private var lastIndex: Int? = null

    /** La scheda Shorts si chiude sempre, se l'utente lo ha scelto, senza consumare il limite. */
    val closesSection: Boolean get() = store.blockSection

    /** La schermata Shorts è visibile. Restituisce true se va chiusa. */
    fun onShortsVisible(): Boolean {
        if (!inShorts) {
            inShorts = true
            view()
        }
        return when (store.mode) {
            ShortsMode.BLOCK -> true
            ShortsMode.LIMIT -> denied
            ShortsMode.ALLOW -> false
        }
    }

    /** La lista mostra l'elemento [index]. Tornare a uno Short già visto non conta. */
    fun onPage(index: Int) {
        if (!inShorts || index < 0) return
        val last = lastIndex
        if (last == null) {
            lastIndex = index
            // Il primo elemento è già contato all'ingresso.
            if (index > 0) view()
        } else if (index > last) {
            lastIndex = index
            view()
        }
    }

    fun onShortsLeft() {
        inShorts = false
        denied = false
        lastIndex = null
    }

    private fun view() {
        if (store.mode != ShortsMode.LIMIT) return
        if (store.seenToday >= store.limit) denied = true else store.seenToday++
    }
}
