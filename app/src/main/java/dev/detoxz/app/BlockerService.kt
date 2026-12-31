package dev.detoxz.app

import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/** Applica le scelte dell'utente quando a schermo c'è uno dei marcatori di [BlockerConfig]. */
class BlockerService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var checkPending = false
    private lateinit var policy: ShortsPolicy
    private val pageTracker = PageTracker()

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
        val pageId = BlockerConfig.forPackage(root.packageName)?.fullPageId ?: return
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
            policy.onShortsLeft()
            pageTracker.reset()
            return
        }
        countPages(root)
        if (!policy.onShortsVisible()) return

        val done = performGlobalAction(GLOBAL_ACTION_BACK)
        Log.i(TAG, "INDIETRO marcatore=${marker.substringAfterLast('/')} eseguito=$done")
        // Ricontrolla dopo la pausa: il primo "Indietro" può aver chiuso solo i commenti.
        scheduleCheck(BlockerConfig.BACK_DEBOUNCE_MS)
    }

    private companion object {
        const val TAG = "DetoxzBlocker"
    }
}
