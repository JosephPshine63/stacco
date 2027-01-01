package dev.detoxz.app

import java.net.URLDecoder
import java.text.Normalizer

/** Testo della barra di un browser, diviso nelle parti che servono. Non va mai salvato né registrato. */
class WebAddress private constructor(
    /** Senza "www." e simili; null se il testo non è un indirizzo. */
    val host: String?,
    val path: List<String>,
    /** Parole cercate, da un motore di ricerca o scritte nella barra. */
    val search: String?,
) {

    /** Shorts e Reels aperti nel browser. */
    fun videoTarget(): BlockerConfig.Target? = BlockerConfig.targets.firstOrNull { target ->
        target.webHost != null && isOn(target.webHost) &&
            (path.firstOrNull() in target.webSections || path.getOrNull(1) in target.webNested)
    }

    /** [site] è un dominio, con i suoi sottodomini, oppure un dominio con l'inizio del percorso. */
    fun matchesSite(site: String): Boolean {
        val rule = parse(site)
        val ruleHost = rule.host ?: return false
        return isOn(ruleHost) && path.take(rule.path.size) == rule.path
    }

    /** Solo parole intere, anche più di una di seguito: "sesso" non blocca "sessola". */
    fun searchesFor(words: String): Boolean {
        val wanted = tokens(words)
        val searched = search?.let(::tokens) ?: return false
        return wanted.isNotEmpty() && searched.windowed(wanted.size).any { it == wanted }
    }

    private fun isOn(site: String): Boolean = host == site || host?.endsWith(".$site") == true

    companion object {
        private val SCHEME = Regex("^[a-z][a-z0-9+.-]*://")
        private val PREFIX = Regex("^(www|m|mobile)\\.(?=.+\\.)")
        private val HOST = Regex("[\\p{L}\\p{N}-]+(\\.[\\p{L}\\p{N}-]+)+")
        private val SEPARATORS = Regex("[^\\p{L}\\p{N}]+")
        private val ACCENTS = Regex("\\p{M}+")
        private val SEARCH_KEYS = setOf("q", "query", "search_query", "p", "text", "wd")

        fun parse(text: String): WebAddress {
            val clean = text.trim()
            val rest = clean.replace(Regex(SCHEME.pattern, RegexOption.IGNORE_CASE), "").substringBefore('#')
            val host = rest.substringBefore('/').substringBefore('?')
                .substringAfterLast('@').substringBefore(':').trimEnd('.').lowercase()
            if (!HOST.matches(host)) return WebAddress(null, emptyList(), clean.ifEmpty { null })
            val path = rest.substringBefore('?').substringAfter('/', "")
                .split('/').filter { it.isNotEmpty() }.map { decode(it).lowercase() }
            val search = rest.substringAfter('?', "").split('&')
                .filter { it.substringBefore('=').lowercase() in SEARCH_KEYS }
                .joinToString(" ") { decode(it.substringAfter('=', "")) }
            return WebAddress(host.replace(PREFIX, ""), path, search.ifBlank { null })
        }

        private fun decode(part: String): String =
            runCatching { URLDecoder.decode(part, "UTF-8") }.getOrDefault(part)

        private fun tokens(text: String): List<String> =
            Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD).replace(ACCENTS, "")
                .split(SEPARATORS).filter { it.isNotEmpty() }
    }
}
