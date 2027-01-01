package dev.detoxz.app

import android.accessibilityservice.AccessibilityService
import android.content.SharedPreferences
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.ImageButton

/** Applica le scelte dell'utente quando a schermo c'è uno dei marcatori di [BlockerConfig]. */
class BlockerService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var checkPending = false
    private lateinit var watches: Map<String, Watch>
    private lateinit var focus: FocusSettings
    private var observed: Set<String> = emptySet()

    /** Il Focus può partire o finire mentre il servizio è già attivo. */
    private val focusChanged = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        observePackages()
        scheduleCheck(BlockerConfig.CHECK_DELAY_MS)
    }

    private val check = Runnable {
        checkPending = false
        val root = rootInActiveWindow
        // Senza una finestra leggibile non si sa dove siamo: meglio non cambiare nulla.
        val name = root?.packageName?.toString()
        when {
            root == null || name == null -> Unit
            focus.session.blocks(name, System.currentTimeMillis()) -> coverApp(name)
            else -> watchFor(name)?.checkScreen(root)
        }
    }

    override fun onCreate() {
        super.onCreate()
        watches = BlockerConfig.blockedTargets.associate { it.packageName to Watch(it) }
        focus = FocusSettings(this)
    }

    override fun onServiceConnected() {
        observed = emptySet()
        observePackages()
        focus.observe(focusChanged)
        Log.i(TAG, "BLOCCO attivo su ${watches.keys}")
        scheduleCheck(BlockerConfig.CHECK_DELAY_MS)
    }

    /** Le app del Focus si osservano solo mentre è in corso. */
    private fun observePackages() {
        val session = focus.session
        val wanted = if (session.isActive(System.currentTimeMillis())) watches.keys + session.apps else watches.keys
        if (wanted == observed) return
        serviceInfo = (serviceInfo ?: return).apply { packageNames = wanted.toTypedArray() }
        observed = wanted
    }

    private fun coverApp(packageName: String) {
        Log.i(TAG, "FOCUS app coperta")
        FocusActivity.show(this, packageName)
        scheduleCheck(BlockerConfig.FOCUS_RETRY_MS)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        observePackages()
        if (event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED) {
            watchFor(event.packageName)?.onScrolled(event)
        } else if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            watchFor(event.packageName)?.onWindowChanged()
        }
        scheduleCheck(BlockerConfig.CHECK_DELAY_MS)
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        focus.stopObserving(focusChanged)
        super.onDestroy()
    }

    private fun watchFor(packageName: CharSequence?): Watch? = watches[packageName?.toString()]

    /** Un solo controllo in attesa alla volta: durante il debounce gli eventi non ne aggiungono altri. */
    private fun scheduleCheck(delayMs: Long) {
        if (checkPending) return
        checkPending = true
        handler.postDelayed(check, delayMs)
    }

    private fun goBack(reason: String) {
        val done = performGlobalAction(GLOBAL_ACTION_BACK)
        Log.i(TAG, "INDIETRO motivo=$reason eseguito=$done")
        // Ricontrolla dopo la pausa: il primo "Indietro" può aver chiuso solo i commenti.
        scheduleCheck(BlockerConfig.BACK_DEBOUNCE_MS)
    }

    /** "Indietro" agisce sulla finestra davanti: si aspetta che sia di nuovo quella dell'app. */
    private fun goBackIn(packageName: String, tries: Int = BlockerConfig.PAUSE_RETURN_TRIES) {
        // Nel frattempo nessun controllo, o la pausa ricomparirebbe.
        handler.removeCallbacks(check)
        checkPending = true
        handler.postDelayed({
            val ready = rootInActiveWindow?.packageName?.toString() == packageName
            if (!ready && tries > 1) {
                goBackIn(packageName, tries - 1)
            } else {
                checkPending = false
                if (ready) goBack("riflessione")
            }
        }, BlockerConfig.PAUSE_RETURN_MS)
    }

    /** Da dove si è arrivati agli Shorts o ai Reels. */
    private enum class Entry { TAB, LINK, OTHER }

    /** Una schermata Shorts o Reels, riconosciuta dal nodo del marcatore, e il suo ingresso. */
    private data class Screen(val id: Int, val entry: Entry)

    /** Segue una sola app: scelte, conteggio e schermata aperta sono separati dalle altre. */
    private inner class Watch(private val target: BlockerConfig.Target) {

        private val settings = BlockerSettings(this@BlockerService, target)
        private val policy = ShortsPolicy(settings)
        private val pauseGate = PauseGate()
        private var newEntry = false
        private var returned = false

        /** Pausa decisa ma non ancora mostrata: true se riguarda un nuovo ingresso. */
        private var pendingPause: Boolean? = null
        private val pageTracker = PageTracker()
        private val pagerTracker = PagerTracker()
        private var candidate: Screen? = null
        private var candidateSince = 0L
        private var confirmed: Screen? = null

        /** Ultima schermata lasciata: aprire commenti o profili e tornare non è un nuovo ingresso. */
        private var left: Screen? = null

        fun onScrolled(event: AccessibilityEvent) {
            if (target.fullPagerId != null) {
                val source = event.source ?: return
                if (source.viewIdResourceName == target.fullPagerId) {
                    pagerTracker.onScrolled(source.hashCode(), event.fromIndex)
                }
                return
            }
            rootInActiveWindow?.takeIf { it.packageName == target.packageName }?.let(::countPages)
        }

        /** Anche riaprire l'app direttamente sui video passa da qui. */
        fun onWindowChanged() {
            returned = true
            pauseGate.onWindowChanged(SystemClock.elapsedRealtime())
        }

        fun checkScreen(root: AccessibilityNodeInfo) {
            val marker = findMarker(root)
            if (marker == null) {
                returned = false
                leave()
                return
            }
            if (!confirmScreen(marker.hashCode(), entryOf(root))) return

            if (confirmed?.entry == Entry.TAB && policy.closesSection) {
                leave()
                goBack("sezione")
                return
            }
            countPages(root)
            val entering = newEntry
            val now = SystemClock.elapsedRealtime()
            val pause = pauseGate.shouldPause(now, entering, returned)
            newEntry = false
            returned = false
            if (policy.shouldClose()) {
                pendingPause = null
                goBack("scelta")
                return
            }
            if (pause && settings.pause) {
                pendingPause = entering
                pauseGate.onRequested(now, fromLink = entering && confirmed?.entry == Entry.LINK)
            }
            showPendingPause()
        }

        /** Mostra la pausa richiesta, appena l'app ha finito di aprirsi. */
        private fun showPendingPause() {
            val entering = pendingPause ?: return
            val wait = pauseGate.waitBeforeShow(SystemClock.elapsedRealtime())
            if (wait > 0) {
                scheduleCheck(wait)
                return
            }
            pendingPause = null
            askWhy(entering, settings.pauseSeconds * 1000L)
        }

        private fun askWhy(entering: Boolean, leftMs: Long) {
            val shownAt = SystemClock.elapsedRealtime()
            pauseGate.onShown(shownAt)
            Log.i(TAG, "PAUSA mostrata")
            PauseActivity.show(this@BlockerService, target.packageName, leftMs) { result ->
                val now = SystemClock.elapsedRealtime()
                Log.i(TAG, "PAUSA $result")
                when {
                    result == PauseResult.CONTINUE -> pauseGate.onContinued(now)
                    result == PauseResult.LEFT && pauseGate.canResume(now) ->
                        resumeIfCovered(entering, leftMs - (now - shownAt))
                    else -> {
                        abandon(entering)
                        if (result == PauseResult.EXIT) goBackIn(target.packageName)
                    }
                }
            }
        }

        /** Se davanti c'è ancora il video, l'utente non è uscito: la pausa riprende da dov'era. */
        private fun resumeIfCovered(entering: Boolean, leftMs: Long) {
            // Nel frattempo nessun controllo, o la stessa schermata sembrerebbe un nuovo ingresso.
            handler.removeCallbacks(check)
            checkPending = true
            handler.postDelayed({
                checkPending = false
                val root = rootInActiveWindow
                if (root?.packageName?.toString() == target.packageName && findMarker(root) != null) {
                    Log.i(TAG, "PAUSA ripresa")
                    pauseGate.onResumed()
                    askWhy(entering, leftMs)
                } else {
                    abandon(entering)
                    scheduleCheck(BlockerConfig.CHECK_DELAY_MS)
                }
            }, BlockerConfig.PAUSE_RETURN_MS)
        }

        /** Il video non è stato guardato: la prossima volta è un nuovo ingresso. */
        private fun abandon(entering: Boolean) {
            if (entering) policy.onEntryCancelled() else policy.onShortsLeft()
            pageTracker.reset()
            candidate = null
            confirmed = null
            left = null
        }

        private fun findMarker(root: AccessibilityNodeInfo): AccessibilityNodeInfo? =
            target.fullMarkerIds.firstNotNullOfOrNull { id ->
                root.findAccessibilityNodeInfosByViewId(id).firstOrNull {
                    it.isVisibleToUser && (target.fullPagerId == null || fillsWidth(it, root))
                }
            }

        /** Passando da una scheda all'altra la lista vicina si vede in parte: non è ancora aperta. */
        private fun fillsWidth(node: AccessibilityNodeInfo, root: AccessibilityNodeInfo): Boolean {
            val area = Rect().also(node::getBoundsInScreen)
            val screen = Rect().also(root::getBoundsInScreen)
            return area.left <= screen.left && area.right >= screen.right
        }

        private fun countPages(root: AccessibilityNodeInfo) {
            // Prima che l'ingresso sia deciso non si conta: potrebbe essere un altro link.
            val screen = confirmed ?: return
            if (target.fullPagerId != null) {
                policy.onPage(pagerTracker.sinceStart)
                return
            }
            val pageId = target.fullPageId ?: return
            if (findMarker(root)?.hashCode() != screen.id) return
            val pages = root.findAccessibilityNodeInfosByViewId(pageId)
                .filter { it.isVisibleToUser }
                .map { PageTracker.Page(it.hashCode(), Rect().also(it::getBoundsInScreen).top) }
            val index = pageTracker.onVisiblePages(pages) ?: return
            Log.i(TAG, "PAGINA $index")
            policy.onPage(index)
        }

        /** Restituisce true quando l'ingresso è certo. Un link lo è subito, il resto se resta uguale per un po'. */
        private fun confirmScreen(id: Int, entry: Entry?): Boolean {
            val now = confirmed
            // Commenti e pannelli possono coprire le barre: sulla stessa schermata l'ingresso resta quello.
            if (now != null && now.id == id && (entry == null || entry == now.entry)) {
                candidate = null
                return true
            }
            val before = left?.takeIf { it.id == id && (entry == null || entry == it.entry) }
            if (now == null && before != null && policy.canResume) {
                candidate = null
                confirmed = before
                returned = true
                Log.i(TAG, "RIPRESA ${before.entry} schermata=$id")
                return true
            }
            val screen = Screen(id, entry ?: before?.entry ?: Entry.OTHER)
            val time = SystemClock.elapsedRealtime()
            if (screen != candidate) {
                candidate?.let { Log.i(TAG, "CAMBIO ${it.entry}->${screen.entry} dopo ${time - candidateSince} ms") }
                candidate = screen
                candidateSince = time
            }
            val wait = when (screen.entry) {
                Entry.LINK -> 0L
                Entry.TAB -> BlockerConfig.ENTRY_CONFIRM_MS
                Entry.OTHER -> BlockerConfig.OTHER_CONFIRM_MS
            }
            if (time - candidateSince < wait) {
                scheduleCheck(BlockerConfig.CHECK_DELAY_MS)
                return false
            }
            candidate = null
            confirmed = screen
            newEntry = true
            Log.i(TAG, "INGRESSO ${screen.entry} schermata=${screen.id}")
            pageTracker.reset()
            pagerTracker.start(id)
            if (screen.entry == Entry.TAB && policy.closesSection) {
                policy.onShortsLeft()
            } else {
                policy.onShortsEntered(fromLink = screen.entry == Entry.LINK)
            }
            return true
        }

        private fun leave() {
            candidate = null
            // Uscito prima che la pausa comparisse: come aver rinunciato.
            if (pendingPause == true) policy.onEntryCancelled()
            pendingPause = null
            if (target.fullPagerId != null) {
                // La lista mantiene posizione e identità: la sessione si può riprendere.
                confirmed?.let { left = it }
            } else {
                policy.onShortsLeft()
                pageTracker.reset()
            }
            confirmed = null
        }

        /** Null se non si capisce da dove si arriva. */
        private fun entryOf(root: AccessibilityNodeInfo): Entry? {
            val sectionTabId = target.fullSectionTabId ?: return entryFromBars(root)
            val linkMarkerId = target.fullLinkMarkerId
            if (linkMarkerId != null && visible(root, linkMarkerId).isNotEmpty()) return Entry.LINK
            val tabs = visible(root, sectionTabId)
            return when {
                tabs.isEmpty() -> null
                tabs.any { it.isSelected } -> Entry.TAB
                else -> Entry.OTHER
            }
        }

        /** YouTube: anche un link apre la scheda Shorts, ma con la freccia "indietro" in alto. */
        private fun entryFromBars(root: AccessibilityNodeInfo): Entry? {
            val barId = target.fullTabBarId ?: return null
            val tab = target.sectionTab ?: return null
            val toolbarId = target.fullToolbarId ?: return null
            val bars = visible(root, barId)
            val toolbars = visible(root, toolbarId)
            return when {
                bars.isEmpty() || toolbars.isEmpty() -> null
                bars.none { hasSelectedTab(it, tab, 0) } -> Entry.OTHER
                toolbars.any(::hasBackArrow) -> Entry.LINK
                else -> Entry.TAB
            }
        }

        private fun visible(root: AccessibilityNodeInfo, id: String): List<AccessibilityNodeInfo> =
            root.findAccessibilityNodeInfosByViewId(id).filter { it.isVisibleToUser }
    }

    private fun hasBackArrow(toolbar: AccessibilityNodeInfo): Boolean =
        hasImageButton(toolbar) || (toolbar.refresh() && hasImageButton(toolbar))

    private fun hasImageButton(toolbar: AccessibilityNodeInfo): Boolean =
        (0 until toolbar.childCount).any { toolbar.getChild(it)?.className == ImageButton::class.java.name }

    private fun hasSelectedTab(node: AccessibilityNodeInfo, tab: String, depth: Int): Boolean {
        if (depth > MAX_TAB_DEPTH) return false
        if (node.contentDescription?.toString() == tab) {
            if (node.isSelected) return true
            // Android può restituire una copia vecchia della scheda: prima di dire di no si rilegge.
            if (node.refresh() && node.isSelected) {
                Log.i(TAG, "SCHEDA riletta: era una copia vecchia")
                return true
            }
        }
        return (0 until node.childCount).any { i ->
            node.getChild(i)?.let { hasSelectedTab(it, tab, depth + 1) } == true
        }
    }

    private companion object {
        const val TAG = "DetoxzBlocker"

        /** Le schede stanno a pochi livelli dalla barra: oltre, la struttura è cambiata. */
        const val MAX_TAB_DEPTH = 10
    }
}
