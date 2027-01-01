package dev.detoxz.app

/** Un periodo in cui le app scelte restano chiuse. I tempi arrivano da fuori, così si può testare. */
data class FocusSession(val apps: Set<String> = emptySet(), val endsAt: Long = 0) {

    /** Oltre la durata massima è cambiato l'orologio: meglio finire che bloccare per giorni. */
    fun isActive(now: Long): Boolean = now < endsAt && endsAt - now <= MAX_MINUTES * MINUTE_MS

    fun blocks(packageName: String?, now: Long): Boolean = isActive(now) && packageName in apps

    companion object {
        const val MINUTE_MS = 60_000L

        /** La durata si regola a passi di un quarto d'ora. */
        const val STEP_MINUTES = 15
        val STEPS = 1..16
        val MAX_MINUTES = STEPS.last * STEP_MINUTES
    }
}
