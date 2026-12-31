package dev.detoxz.app

/**
 * Unico punto in cui stanno package e resource-id delle app controllate.
 * Gli id cambiano con gli aggiornamenti: indicare sempre la versione verificata.
 */
object BlockerConfig {

    data class Target(
        val packageName: String,
        /** Nomi esatti, senza il prefisso "package:id/". Il primo è il principale. */
        val markers: List<String>,
        /** Contenitore di un singolo elemento della lista: serve a contarli. */
        val pageId: String? = null,
        /** Barra delle schede e nome della scheda dedicata, per distinguerla dagli altri ingressi. */
        val tabBarId: String? = null,
        val sectionTab: String? = null,
        /** Barra in alto: contiene la freccia "indietro" se si arriva da un link, non dalla scheda. */
        val toolbarId: String? = null,
    ) {
        val fullMarkerIds: List<String> = markers.map { "$packageName:id/$it" }
        val fullPageId: String? = pageId?.let { "$packageName:id/$it" }
        val fullTabBarId: String? = tabBarId?.let { "$packageName:id/$it" }
        val fullToolbarId: String? = toolbarId?.let { "$packageName:id/$it" }
    }

    // Verificato su YouTube 21.51.370.
    // Non usare "reel_time_bar": è presente anche in home e nei video normali.
    private val youtube = Target(
        packageName = "com.google.android.youtube",
        markers = listOf("reel_watch_fragment_root", "reel_recycler", "reel_watch_player"),
        pageId = "reel_player_page_container",
        tabBarId = "pivot_bar",
        sectionTab = "Shorts",
        toolbarId = "toolbar",
    )

    // Marcatori ancora da individuare.
    private val instagram = Target(
        packageName = "com.instagram.android",
        markers = emptyList(),
    )

    val targets: List<Target> = listOf(youtube, instagram)

    /** App da bloccare: solo quelle con marcatori già validati. */
    val blockedTargets: List<Target> = targets.filter { it.markers.isNotEmpty() }

    /** Attesa tra un evento e il controllo dello schermo: raggruppa gli eventi ravvicinati. */
    const val CHECK_DELAY_MS = 100L

    /** Seconda lettura prima di chiudere la sezione: la freccia può comparire in ritardo. */
    const val SECTION_CONFIRM_MS = 300L

    /** Pausa dopo un "Indietro", per lasciare chiudere la schermata prima di ricontrollare. */
    const val BACK_DEBOUNCE_MS = 1000L

    fun forPackage(packageName: CharSequence?): Target? =
        targets.firstOrNull { it.packageName == packageName?.toString() }
}
