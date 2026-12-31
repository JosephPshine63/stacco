package dev.detoxz.app.probe

import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import dev.detoxz.app.BlockerConfig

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

    private val scan = Runnable {
        scanPending = false
        scanScreen()
    }

    override fun onServiceConnected() {
        serviceInfo = serviceInfo.apply {
            packageNames = BlockerConfig.targets.map { it.packageName }.toTypedArray()
        }
        Log.i(TAG, "SONDA attiva su ${BlockerConfig.targets.map { it.packageName }}")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        logSignals(event)
        if (scanPending) return
        scanPending = true
        handler.postDelayed(scan, SCAN_INTERVAL_MS)
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        handler.removeCallbacks(scan)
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
    }
}
