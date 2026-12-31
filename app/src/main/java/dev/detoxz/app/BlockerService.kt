package dev.detoxz.app

import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.ImageButton

/** Applica le scelte dell'utente quando a schermo c'è uno dei marcatori di [BlockerConfig]. */
class BlockerService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var checkPending = false
    private lateinit var policy: ShortsPolicy
    private val pageTracker = PageTracker()
    private var sectionSeen = false

    private val check = Runnable {
        checkPending = false
        checkScreen()
    }

    override fun onCreate() {
        super.onCreate()
        policy = ShortsPolicy(BlockerSettings(this))
    }

    override fun onServiceConnected() {
        serviceInfo = serviceInfo.apply {
            packageNames = BlockerConfig.blockedTargets.map { it.packageName }.toTypedArray()
        }
        Log.i(TAG, "BLOCCO attivo su ${BlockerConfig.blockedTargets.map { it.packageName }}")
        scheduleCheck(BlockerConfig.CHECK_DELAY_MS)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED) {
            rootInActiveWindow?.let(::countPages)
        }
        scheduleCheck(BlockerConfig.CHECK_DELAY_MS)
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        handler.removeCallbacks(check)
        super.onDestroy()
    }

    /** Un solo controllo in attesa alla volta: durante il debounce gli eventi non ne aggiungono altri. */
    private fun scheduleCheck(delayMs: Long) {
        if (checkPending) return
        checkPending = true
        handler.postDelayed(check, delayMs)
    }

    private fun countPages(root: AccessibilityNodeInfo) {
        val target = BlockerConfig.forPackage(root.packageName) ?: return
        val pageId = target.fullPageId ?: return
        if (isBlockedSection(root, target)) return
        val pages = root.findAccessibilityNodeInfosByViewId(pageId)
            .filter { it.isVisibleToUser }
            .map { PageTracker.Page(it.hashCode(), Rect().also(it::getBoundsInScreen).top) }
        val index = pageTracker.onVisiblePages(pages) ?: return
        Log.i(TAG, "PAGINA $index")
        policy.onPage(index)
    }

    private fun checkScreen() {
        // Senza una finestra leggibile non si sa dove siamo: meglio non cambiare nulla.
        val root = rootInActiveWindow ?: return
        val target = BlockerConfig.blockedTargets
            .firstOrNull { it.packageName == root.packageName?.toString() } ?: return
        val marker = target.fullMarkerIds.firstOrNull { id ->
            root.findAccessibilityNodeInfosByViewId(id).any { it.isVisibleToUser }
        }
        if (marker == null) {
            sectionSeen = false
            leaveShorts()
            return
        }
        if (isBlockedSection(root, target)) {
            leaveShorts()
            if (sectionSeen) {
                sectionSeen = false
                goBack("sezione")
            } else {
                sectionSeen = true
                scheduleCheck(BlockerConfig.SECTION_CONFIRM_MS)
            }
            return
        }
        sectionSeen = false
        countPages(root)
        if (policy.onShortsVisible()) goBack(marker.substringAfterLast('/'))
    }

    private fun leaveShorts() {
        policy.onShortsLeft()
        pageTracker.reset()
    }

    /** Anche un link apre la scheda Shorts, ma con la freccia "indietro" in alto: quello non si chiude. */
    private fun isBlockedSection(root: AccessibilityNodeInfo, target: BlockerConfig.Target): Boolean {
        if (!policy.closesSection) return false
        val barId = target.fullTabBarId ?: return false
        val tab = target.sectionTab ?: return false
        val toolbarId = target.fullToolbarId ?: return false
        if (root.findAccessibilityNodeInfosByViewId(barId).none { hasSelectedTab(it, tab, 0) }) return false
        val toolbars = root.findAccessibilityNodeInfosByViewId(toolbarId).filter { it.isVisibleToUser }
        return toolbars.isNotEmpty() && toolbars.none(::hasBackArrow)
    }

    private fun hasBackArrow(toolbar: AccessibilityNodeInfo): Boolean =
        (0 until toolbar.childCount).any { toolbar.getChild(it)?.className == ImageButton::class.java.name }

    private fun hasSelectedTab(node: AccessibilityNodeInfo, tab: String, depth: Int): Boolean {
        if (depth > MAX_TAB_DEPTH) return false
        if (node.isSelected && node.contentDescription?.toString() == tab) return true
        return (0 until node.childCount).any { i ->
            node.getChild(i)?.let { hasSelectedTab(it, tab, depth + 1) } == true
        }
    }

    private fun goBack(reason: String) {
        val done = performGlobalAction(GLOBAL_ACTION_BACK)
        Log.i(TAG, "INDIETRO motivo=$reason eseguito=$done")
        // Ricontrolla dopo la pausa: il primo "Indietro" può aver chiuso solo i commenti.
        scheduleCheck(BlockerConfig.BACK_DEBOUNCE_MS)
    }

    private companion object {
        const val TAG = "DetoxzBlocker"

        /** Le schede stanno a pochi livelli dalla barra: oltre, la struttura è cambiata. */
        const val MAX_TAB_DEPTH = 10
    }
}
