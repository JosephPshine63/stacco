package dev.detoxz.app.probe

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.core.content.ContextCompat
import dev.detoxz.app.BlockerConfig
import dev.detoxz.app.WebAddress

/**
 * Sonda di debug: registra i viewIdResourceName presenti a schermo.
 * Scrive solo le differenze rispetto alla lettura precedente e mai i testi.
 */
class ProbeService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var scanPending = false
    private var lastPackage: String? = null
    private var lastIds: Set<String> = emptySet()
    private var lastMarkers: String? = null
    private var lastPages: String? = null
    private val browserEvents = sortedMapOf<String, Int>()

    private val scan = Runnable {
        scanPending = false
        scanScreen()
    }

    /** Fotografia a comando: `adb shell am broadcast -a dev.detoxz.app.FOTO`. */
    private val snapshot = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = logSnapshot()
    }

    override fun onServiceConnected() {
        ContextCompat.registerReceiver(
            this,
            snapshot,
            IntentFilter(ACTION_SNAPSHOT),
            ContextCompat.RECEIVER_EXPORTED,
        )
        serviceInfo = serviceInfo.apply {
            flags = flags or AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
            packageNames = (BlockerConfig.targets.map { it.packageName } + BlockerConfig.chrome.packageName).toTypedArray()
        }
        Log.i(TAG, "SONDA attiva su ${serviceInfo.packageNames.toList()}")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.packageName == BlockerConfig.chrome.packageName) {
            browserEvents.merge(AccessibilityEvent.eventTypeToString(event.eventType), 1, Int::plus)
        }
        logSignals(event)
        if (scanPending) return
        scanPending = true
        handler.postDelayed(scan, SCAN_INTERVAL_MS)
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        handler.removeCallbacks(scan)
        runCatching { unregisterReceiver(snapshot) }
        super.onDestroy()
    }

    /** Segnali per contare gli elementi visti e capire da dove si arriva. Mai i testi. */
    private fun logSignals(event: AccessibilityEvent) {
        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ->
                Log.i(TAG, "FINESTRA ${event.className}")

            AccessibilityEvent.TYPE_VIEW_SCROLLED -> {
                val id = event.source?.viewIdResourceName?.substringAfterLast('/')
                Log.i(
                    TAG,
                    "SCROLL id=$id da=${event.fromIndex} a=${event.toIndex} " +
                        "totale=${event.itemCount} y=${event.scrollY}",
                )
                logPages()
            }
        }
    }

    /** Contenitori delle pagine Shorts: identita' della vista e posizione verticale. */
    private fun logPages() {
        val root = rootInActiveWindow ?: return
        val pageId = BlockerConfig.forPackage(root.packageName)?.fullPageId ?: return
        val pages = root.findAccessibilityNodeInfosByViewId(pageId)
        val line = pages.joinToString(" ") { page ->
            val bounds = Rect().also(page::getBoundsInScreen)
            "${page.hashCode()}[${bounds.top},${bounds.bottom}]v=${page.isVisibleToUser}"
        }
        if (line != lastPages) {
            lastPages = line
            Log.i(TAG, "PAGINE $line")
        }
    }

    /** Nodi con un id o visibili: posizione e stato. Dei testi scrive solo due si'/no. */
    private fun logSnapshot() {
        val root = rootInActiveWindow
        Log.i(TAG, "FOTO inizio ${root?.packageName}")
        windows.forEach { window ->
            Log.i(
                TAG,
                "VISTA tipo=${window.type} attiva=${window.isActive} fuoco=${window.isFocused} app=${window.root?.packageName}",
            )
        }
        Log.i(TAG, "EVENTI browser $browserEvents")
        val browser = windows.mapNotNull { it.root }.firstOrNull { it.packageName == BlockerConfig.chrome.packageName }
        if (browser != null) { logAddressBar(browser); logWebPage(browser) } else root?.takeIf { BlockerConfig.forPackage(it.packageName) != null }?.let { logNode(it, 0) }
        Log.i(TAG, "FOTO fine")
    }

    /** Della barra scrive solo dei si'/no: mai l'indirizzo o le parole cercate. */
    private fun logAddressBar(root: AccessibilityNodeInfo) {
        val bars = root.findAccessibilityNodeInfosByViewId(BlockerConfig.chrome.fullAddressBarId)
        Log.i(TAG, "BARRA trovate=${bars.size}")
        bars.forEach { bar ->
            val text = bar.text?.toString().orEmpty()
            val address = WebAddress.parse(text)
            Log.i(
                TAG,
                "BARRA vis=${bar.isVisibleToUser} scrivendo=${bar.isFocused} lunghezza=${text.length} " +
                    "https=${text.startsWith("https://")} indirizzo=${address.host != null} percorso=${address.path.size} " +
                    "video=${address.videoTarget()?.settingsKey} ricerca=${address.search != null} " +
                    "prova=${address.searchesFor("meteo roma")} consenso=${address.host?.startsWith("consent.")} " +
                    "pos=${Rect().also(bar::getBoundsInScreen).toShortString()}",
            )
        }
    }

    /** Della pagina scrive se il titolo contiene le parole di prova e i nomi tecnici: mai i testi. */
    private fun logWebPage(root: AccessibilityNodeInfo) {
        val queue = ArrayDeque(listOf(root))
        val ids = sortedSetOf<String>()
        var nodes = 0
        var shortLinks = 0
        while (queue.isNotEmpty() && nodes < MAX_WEB_NODES) {
            val node = queue.removeFirst()
            nodes++
            if (node.className == "android.webkit.WebView") {
                val title = "${node.text ?: ""} ${node.contentDescription ?: ""}".trim()
                Log.i(
                    TAG,
                    "PAGINA titolo=${title.length} prova=${title.contains("meteo roma", ignoreCase = true)} " +
                        "youtube=${title.contains("YouTube")} shorts=${title.contains("shorts", ignoreCase = true)} " +
                        "figli=${node.childCount} extra=${node.extras.keySet()}",
                )
            }
            val link = node.extras.getCharSequence("AccessibilityNodeInfo.targetUrl")
            if (link?.contains("/shorts/") == true) shortLinks++
            node.viewIdResourceName?.takeIf(WEB_VIDEO::containsMatchIn)?.let(ids::add)
            for (i in 0 until node.childCount) node.getChild(i)?.let(queue::add)
        }
        Log.i(TAG, "PAGINA nodi=$nodes linkShorts=$shortLinks nomi=${ids.take(20)}")
    }

    private fun logNode(node: AccessibilityNodeInfo, depth: Int) {
        if (depth > MAX_DEPTH) return
        val name = node.viewIdResourceName ?: "(senza-id)".takeIf { node.isVisibleToUser }
        name?.let { id ->
            val b = Rect().also(node::getBoundsInScreen)
            val text = "${node.text ?: ""} ${node.contentDescription ?: ""}"
            Log.i(
                TAG,
                "NODO $depth ${id.substringAfterLast('/')} ${node.className?.toString()?.substringAfterLast('.')} " +
                    "[${b.left},${b.top}][${b.right},${b.bottom}] vis=${node.isVisibleToUser} " +
                    "sel=${node.isSelected} tocco=${node.isClickable} testo=${text.trim().length} reel=${REEL.containsMatchIn(text)} nonletto=${UNREAD.containsMatchIn(text)}",
            )
        }
        for (i in 0 until node.childCount) {
            node.getChild(i)?.let { logNode(it, depth + 1) }
        }
    }

    private fun scanScreen() {
        logPages()
        val root = rootInActiveWindow ?: return
        val target = BlockerConfig.forPackage(root.packageName) ?: return

        if (target.packageName != lastPackage) {
            lastPackage = target.packageName
            lastIds = emptySet()
            lastMarkers = null
            Log.i(TAG, "APP ${target.packageName}")
        }

        val ids = sortedSetOf<String>()
        collectIds(root, ids, 0)
        (ids - lastIds).forEach { Log.d(TAG, "+ $it") }
        (lastIds - ids).forEach { Log.d(TAG, "- $it") }
        lastIds = ids

        val markers = target.fullMarkerIds.joinToString(" ") { id ->
            val node = root.findAccessibilityNodeInfosByViewId(id).firstOrNull()
            "${id.substringAfterLast('/')}=${describe(node)}"
        }
        if (markers.isNotEmpty() && markers != lastMarkers) {
            lastMarkers = markers
            Log.i(TAG, "MARCATORI $markers")
        }
    }

    /** "importante" dice se il nodo si vede anche senza flagIncludeNotImportantViews. */
    private fun describe(node: AccessibilityNodeInfo?): String = when {
        node == null -> "NO"
        else -> "SI(visibile=${node.isVisibleToUser},importante=${node.isImportantForAccessibility})"
    }

    private fun collectIds(node: AccessibilityNodeInfo, out: MutableSet<String>, depth: Int) {
        if (depth > MAX_DEPTH) return
        node.viewIdResourceName?.let(out::add)
        for (i in 0 until node.childCount) {
            node.getChild(i)?.let { collectIds(it, out, depth + 1) }
        }
    }

    private companion object {
        const val TAG = "DetoxzProbe"
        const val SCAN_INTERVAL_MS = 250L
        const val MAX_DEPTH = 80
        const val MAX_WEB_NODES = 1500
        const val ACTION_SNAPSHOT = "dev.detoxz.app.FOTO"
        val WEB_VIDEO = Regex("short|reel|player", RegexOption.IGNORE_CASE)
        val REEL = Regex("\\breels?\\b", RegexOption.IGNORE_CASE)
        val UNREAD = Regex("non lett|unread|nuovi messaggi|new message", RegexOption.IGNORE_CASE)
    }
}
