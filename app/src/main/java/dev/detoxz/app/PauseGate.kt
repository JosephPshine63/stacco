package dev.detoxz.app

/** Decide quando mostrare la pausa di riflessione. I tempi arrivano da fuori, così si può testare. */
class PauseGate {

    private var lastOnScreen: Long? = null
    private var lastContinued: Long? = null

    /**
     * Va chiamato ogni volta che gli Shorts o i Reels sono a schermo.
     * [returned]: si è tornati su una schermata già aperta, dai commenti o da un'altra app.
     */
    fun shouldPause(now: Long, newEntry: Boolean, returned: Boolean): Boolean {
        val last = lastOnScreen
        lastOnScreen = now
        // Alla fine della pausa l'app può ricreare la schermata: non è una nuova apertura.
        if (lastContinued?.let { now - it < GRACE_MS } == true) return false
        return newEntry || (returned && last != null && now - last > AWAY_MS)
    }

    fun onContinued(now: Long) {
        lastContinued = now
        lastOnScreen = now
    }

    companion object {
        const val GRACE_MS = 3_000L

        /** Chi torna prima di un minuto sta continuando, per esempio dopo aver letto i commenti. */
        const val AWAY_MS = 60_000L
    }
}
