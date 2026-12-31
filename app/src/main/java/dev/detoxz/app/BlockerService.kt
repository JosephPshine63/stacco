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
    private var candidate: Screen? = null
    private var confirmed: Screen? = null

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

    /** Da dove si è arrivati agli Shorts. */
    private enum class Entry { TAB, LINK, OTHER }

    /** Una schermata Shorts, riconosciuta dal nodo del marcatore, e il suo ingresso. */
    private data class Screen(val id: Int, val entry: Entry)

    private fun findMarker(root: AccessibilityNodeInfo, target: BlockerConfig.Target): AccessibilityNodeInfo? =
        target.fullMarkerIds.firstNotNullOfOrNull { id ->
            root.findAccessibilityNodeInfosByViewId(id).firstOrNull { it.isVisibleToUser }
        }

    private fun countPages(root: AccessibilityNodeInfo) {
        val target = BlockerConfig.forPackage(root.packageName) ?: return
        val pageId = target.fullPageId ?: return
        // Prima che l'ingresso sia deciso non si conta: potrebbe essere un altro link.
        val screen = confirmed ?: return
        if (findMarker(root, target)?.hashCode() != screen.id) return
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
        val marker = findMarker(root, target)
        if (marker == null) {
            leaveShorts()
            return
        }
        if (!confirmScreen(marker.hashCode(), entryOf(root, target))) return

        if (confirmed?.entry == Entry.TAB && policy.closesSection) {
            leaveShorts()
            goBack("sezione")
            return
        }
        countPages(root)
        if (policy.shouldClose()) goBack("scelta")
    }

    /** Restituisce true quando l'ingresso è certo. Un link lo è subito, il resto alla seconda lettura. */
    private fun confirmScreen(id: Int, entry: Entry?): Boolean {
        val now = confirmed
        // Commenti e pannelli possono coprire le barre: sulla stessa schermata l'ingresso resta quello.
        if (now != null && now.id == id && (entry == null || entry == now.entry)) {
            candidate = null
            return true
        }
        val screen = Screen(id, entry ?: Entry.OTHER)
        if (screen.entry != Entry.LINK && screen != candidate) {
            candidate = screen
            scheduleCheck(BlockerConfig.ENTRY_CONFIRM_MS)
            return false
        }
        candidate = null
        confirmed = screen
        Log.i(TAG, "INGRESSO ${screen.entry} schermata=${screen.id}")
        pageTracker.reset()
        if (screen.entry != Entry.TAB || !policy.closesSection) {
            policy.onShortsEntered(fromLink = screen.entry == Entry.LINK)
        }
        return true
    }

    private fun leaveShorts() {
        candidate = null
        confirmed = null
        policy.onShortsLeft()
        pageTracker.reset()
    }

    /** Anche un link apre la scheda Shorts, ma con la freccia "indietro" in alto. Null se non si capisce. */
    private fun entryOf(root: AccessibilityNodeInfo, target: BlockerConfig.Target): Entry? {
        val barId = target.fullTabBarId ?: return null
        val tab = target.sectionTab ?: return null
        val toolbarId = target.fullToolbarId ?: return null
        val bars = root.findAccessibilityNodeInfosByViewId(barId).filter { it.isVisibleToUser }
        val toolbars = root.findAccessibilityNodeInfosByViewId(toolbarId).filter { it.isVisibleToUser }
        return when {
            bars.isEmpty() || toolbars.isEmpty() -> null
            bars.none { hasSelectedTab(it, tab, 0) } -> Entry.OTHER
            toolbars.any(::hasBackArrow) -> Entry.LINK
            else -> Entry.TAB
        }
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
