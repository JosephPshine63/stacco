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
    ) {
        val fullMarkerIds: List<String> = markers.map { "$packageName:id/$it" }
    }

    // Verificato su YouTube 21.51.370.
    // Non usare "reel_time_bar": è presente anche in home e nei video normali.
    private val youtube = Target(
        packageName = "com.google.android.youtube",
        markers = listOf("reel_watch_fragment_root", "reel_recycler", "reel_watch_player"),
    )

    // Marcatori ancora da individuare.
    private val instagram = Target(
        packageName = "com.instagram.android",
        markers = emptyList(),
    )

    val targets: List<Target> = listOf(youtube, instagram)

    fun forPackage(packageName: CharSequence?): Target? =
        targets.firstOrNull { it.packageName == packageName?.toString() }
}
