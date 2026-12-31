package dev.detoxz.app

/** Decide quando mostrare la pausa di riflessione. I tempi arrivano da fuori, così si può testare. */
class PauseGate {

    private var lastOnScreen: Long? = null
    private var lastContinued: Long? = null
    private var lastWindowChange: Long? = null
    private var requestedAt = 0L
    private var settling = false
    private var shownAt = 0L
    private var resumed = false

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

    fun onWindowChanged(now: Long) {
        lastWindowChange = now
    }

    /**
     * La pausa serve, ma non è ancora a schermo. [fromLink]: l'app si sta ancora aprendo
     * e le sue finestre coprirebbero la pagina, quindi si aspetta che abbia finito.
     */
    fun onRequested(now: Long, fromLink: Boolean) {
        requestedAt = now
        settling = fromLink
        resumed = false
    }

    /** Quanto manca prima di poter mostrare la pagina; zero se si può subito. */
    fun waitBeforeShow(now: Long): Long {
        if (!settling) return 0
        val quietFrom = maxOf(requestedAt, lastWindowChange ?: requestedAt)
        val showAt = minOf(quietFrom + SETTLE_MS, requestedAt + SETTLE_MAX_MS)
        return (showAt - now).coerceAtLeast(0)
    }

    fun onShown(now: Long) {
        shownAt = now
    }

    /** Pagina sparita appena comparsa: forse l'ha coperta l'app. Si riprende una volta sola. */
    fun canResume(now: Long): Boolean = !resumed && now - shownAt < COVERED_MS

    fun onResumed() {
        resumed = true
    }

    fun onContinued(now: Long) {
        lastContinued = now
        lastOnScreen = now
    }

    companion object {
        const val GRACE_MS = 3_000L

        /** Dopo un link YouTube è tornato davanti alla pausa in 0,38 s: si aspetta un po' di più. */
        const val SETTLE_MS = 500L
        const val SETTLE_MAX_MS = 1_500L
        const val COVERED_MS = 1_000L

        /** Chi torna prima di un minuto sta continuando, per esempio dopo aver letto i commenti. */
        const val AWAY_MS = 60_000L
    }
}
