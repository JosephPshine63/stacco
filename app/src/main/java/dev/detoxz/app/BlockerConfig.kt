package dev.detoxz.app

/**
 * Unico punto in cui stanno package e resource-id delle app controllate.
 * Gli id cambiano con gli aggiornamenti: indicare sempre la versione verificata.
 */
object BlockerConfig {

    data class Target(
        val packageName: String,
        /** Prefisso delle scelte salvate per questa app: non cambiarlo, o si perdono. */
        val settingsKey: String,
        /** Nomi esatti, senza il prefisso "package:id/". Il primo è il principale. */
        val markers: List<String>,
        /** Contenitore di un singolo elemento della lista: serve a contarli. */
        val pageId: String? = null,
        /** Barra delle schede e nome della scheda dedicata, per distinguerla dagli altri ingressi. */
        val tabBarId: String? = null,
        val sectionTab: String? = null,
        /** Barra in alto: contiene la freccia "indietro" se si arriva da un link, non dalla scheda. */
        val toolbarId: String? = null,
        /** Lista che dà l'indice negli eventi di scorrimento. È anche il marcatore. */
        val pagerId: String? = null,
        /** Scheda dedicata, quando ha un id proprio: non dipende dalla lingua dell'app. */
        val sectionTabId: String? = null,
        /** Presente solo sull'elemento aperto da una chat, finché non si scorre. */
        val linkMarkerId: String? = null,
        /** Nel browser: sito, prima parte del percorso dei video e seconda parte, dopo un nome utente. */
        val webHost: String? = null,
        val webSections: Set<String> = emptySet(),
        val webNested: Set<String> = emptySet(),
    ) {
        val fullMarkerIds: List<String> = markers.map { "$packageName:id/$it" }
        val fullPageId: String? = pageId?.let { "$packageName:id/$it" }
        val fullTabBarId: String? = tabBarId?.let { "$packageName:id/$it" }
        val fullToolbarId: String? = toolbarId?.let { "$packageName:id/$it" }
        val fullPagerId: String? = pagerId?.let { "$packageName:id/$it" }
        val fullSectionTabId: String? = sectionTabId?.let { "$packageName:id/$it" }
        val fullLinkMarkerId: String? = linkMarkerId?.let { "$packageName:id/$it" }
    }

    // Verificato su YouTube 21.51.370.
    // Non usare "reel_time_bar": è presente anche in home e nei video normali.
    val youtube = Target(
        packageName = "com.google.android.youtube",
        settingsKey = "shorts",
        markers = listOf("reel_watch_fragment_root", "reel_recycler", "reel_watch_player"),
        pageId = "reel_player_page_container",
        tabBarId = "pivot_bar",
        sectionTab = "Shorts",
        toolbarId = "toolbar",
        webHost = "youtube.com",
        webSections = setOf("shorts"),
    )

    // Verificato su Instagram 461.
    // La lista dei Reels resta nell'albero anche dalle altre schede: vale solo se occupa lo schermo.
    val instagram = Target(
        packageName = "com.instagram.android",
        settingsKey = "reels",
        markers = listOf("clips_viewer_view_pager"),
        pagerId = "clips_viewer_view_pager",
        sectionTabId = "clips_tab",
        linkMarkerId = "reply_bar_container",
        webHost = "instagram.com",
        webSections = setOf("reel", "reels"),
        webNested = setOf("reel"),
    )

    // Marcatori ancora da rilevare con la sonda: finché mancano, l'app viene osservata e mai bloccata.
    val tiktok = Target(
        packageName = "com.zhiliaoapp.musically",
        settingsKey = "tiktok",
        markers = emptyList(),
    )
    val facebook = Target(
        packageName = "com.facebook.katana",
        settingsKey = "facebook_reels",
        markers = emptyList(),
    )

    data class Browser(val packageName: String, val addressBarId: String) {
        val fullAddressBarId: String = "$packageName:id/$addressBarId"
    }

    // Da verificare sul telefono: finché non lo è, la barra viene letta solo dalla sonda.
    val chrome = Browser(packageName = "com.android.chrome", addressBarId = "url_bar")

    val targets: List<Target> = listOf(youtube, instagram, tiktok, facebook)

    /** App da bloccare: solo quelle con marcatori già validati. */
    val blockedTargets: List<Target> = targets.filter { it.markers.isNotEmpty() }

    /** App che il Focus non propone mai: servono per uscirne. Launcher e telefono si ricavano dal sistema. */
    val neverInFocus: Set<String> = setOf("com.android.settings")

    /** Attesa tra un evento e il controllo dello schermo: raggruppa gli eventi ravvicinati. */
    const val CHECK_DELAY_MS = 100L

    /** Seconda lettura prima di decidere: la freccia di un link può comparire in ritardo. */
    const val ENTRY_CONFIRM_MS = 300L

    /** Fuori dalla scheda dedicata si aspetta di più: all'inizio un link sembra aperto dalla home. */
    const val OTHER_CONFIRM_MS = 1000L

    /** Pausa dopo un "Indietro", per lasciare chiudere la schermata prima di ricontrollare. */
    const val BACK_DEBOUNCE_MS = 1000L

    /** Dopo la pausa: attesa tra una verifica e l'altra che l'app sia tornata davanti, e tentativi. */
    const val PAUSE_RETURN_MS = 200L
    const val PAUSE_RETURN_TRIES = 10

    /** Tempo lasciato alla pagina del Focus per coprire l'app, prima di riprovare. */
    const val FOCUS_RETRY_MS = 1000L

    fun forPackage(packageName: CharSequence?): Target? =
        targets.firstOrNull { it.packageName == packageName?.toString() }
}
