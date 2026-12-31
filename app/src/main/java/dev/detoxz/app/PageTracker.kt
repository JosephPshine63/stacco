package dev.detoxz.app

/**
 * Ricava la posizione nella lista degli Shorts dai contenitori visibili.
 * YouTube non fornisce indici negli eventi di scorrimento, ma ogni elemento sta in una vista
 * diversa dal precedente. Le viste vengono riusate: conta il cambio, non l'identità in sé.
 */
class PageTracker {

    data class Page(val id: Int, val top: Int)

    private var current: Int? = null
    private var index = 0
    private val steps = mutableMapOf<Int, Int>()

    /** Restituisce la nuova posizione quando la lista si ferma su un altro elemento, altrimenti null. */
    fun onVisiblePages(pages: List<Page>): Int? {
        if (pages.size > 1) {
            // Passaggio in corso: la posizione rispetto all'elemento attuale dà la direzione.
            val from = pages.firstOrNull { it.id == current } ?: return null
            pages.filter { it.id != from.id }
                .forEach { steps[it.id] = if (it.top > from.top) 1 else -1 }
            return null
        }
        val page = pages.firstOrNull() ?: return null
        if (page.id == current) return null

        // Se il passaggio è stato troppo rapido per vederlo, si assume in avanti.
        if (current != null) index += steps[page.id] ?: 1
        current = page.id
        steps.clear()
        return index
    }

    fun reset() {
        current = null
        index = 0
        steps.clear()
    }
}
