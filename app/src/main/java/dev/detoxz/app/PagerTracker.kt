package dev.detoxz.app

/**
 * Posizione in una lista che fornisce l'indice negli eventi di scorrimento (Instagram).
 * La scheda Reels riprende da dove era rimasta: si contano solo i passaggi dopo l'ingresso.
 */
class PagerTracker {

    private var pager: Int? = null
    private var lastIndex = 0
    private var position = 0
    private var highest = 0
    private var origin = 0

    /** Va chiamato a ogni scorrimento, anche prima che l'ingresso sia deciso. */
    fun onScrolled(pagerId: Int, index: Int) {
        if (index < 0) return
        select(pagerId)
        val step = index - lastIndex
        // Un salto all'indietro è una lista ricaricata: quello che mostra è un elemento nuovo.
        position = if (step < -1) highest + 1 else position + step
        highest = maxOf(highest, position)
        lastIndex = index
    }

    /** L'elemento mostrato adesso diventa la posizione zero. */
    fun start(pagerId: Int) {
        select(pagerId)
        origin = position
    }

    /** Elementi dopo quello dell'ingresso; negativo se si è tornati prima. */
    val sinceStart: Int get() = position - origin

    private fun select(pagerId: Int) {
        if (pagerId == pager) return
        pager = pagerId
        lastIndex = 0
        position = 0
        highest = 0
        origin = 0
    }
}
