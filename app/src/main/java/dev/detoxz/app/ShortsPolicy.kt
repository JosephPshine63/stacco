package dev.detoxz.app

enum class ShortsMode { BLOCK, LIMIT, ALLOW }

/** Dove si leggono le scelte dell'utente e si tiene il conteggio di oggi. */
interface ShortsStore {
    val mode: ShortsMode
    val limit: Int
    val blockSection: Boolean
    /** Gli Shorts aperti da un link si vedono, seguiti da altri [linkExtra] scorrendo. */
    val allowLinks: Boolean
    val linkExtra: Int
    var seenToday: Int
}

/** Decide se la schermata Shorts va chiusa. Non dipende da Android, quindi si può testare. */
class ShortsPolicy(private val store: ShortsStore) {

    private class Session(val fromLink: Boolean) {
        var lastIndex: Int? = null
        var extraSeen = 0
        var denied = false
        var counted = false
    }

    private var current: Session? = null

    /** La scheda Shorts si chiude sempre, se l'utente lo ha scelto, senza consumare il limite. */
    val closesSection: Boolean get() = store.blockSection

    /** Si apre una nuova schermata Shorts. Ogni link riparte da capo, anche sopra un altro. */
    fun onShortsEntered(fromLink: Boolean) {
        current = Session(fromLink && store.allowLinks).also { if (!it.fromLink) view(it) }
    }

    /** La lista mostra l'elemento [index]. Tornare a uno Short già visto non conta. */
    fun onPage(index: Int) {
        val session = current ?: return
        if (index < 0) return
        val last = session.lastIndex
        if (last != null && index <= last) return
        session.lastIndex = index
        // Il primo elemento è già contato all'ingresso.
        if (last != null || index > 0) view(session)
    }

    fun shouldClose(): Boolean {
        val session = current ?: return false
        return when (store.mode) {
            ShortsMode.ALLOW -> false
            ShortsMode.BLOCK -> !session.fromLink || session.extraSeen > store.linkExtra
            ShortsMode.LIMIT ->
                if (session.fromLink) session.extraSeen > store.linkExtra else session.denied
        }
    }

    /** Si torna sulla stessa schermata, per esempio dai commenti: si continua, salvo limite raggiunto. */
    val canResume: Boolean get() = current?.denied == false

    /** L'utente ha rinunciato durante la pausa: il video non è stato visto e non consuma il limite. */
    fun onEntryCancelled() {
        if (current?.counted == true) store.seenToday = (store.seenToday - 1).coerceAtLeast(0)
        current = null
    }

    fun onShortsLeft() {
        current = null
    }

    private fun view(session: Session) {
        if (session.fromLink) {
            session.extraSeen++
            return
        }
        if (store.mode != ShortsMode.LIMIT) return
        if (store.seenToday >= store.limit) {
            session.denied = true
        } else {
            session.counted = true
            store.seenToday++
        }
    }
}
