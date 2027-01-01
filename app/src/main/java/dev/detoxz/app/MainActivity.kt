package dev.detoxz.app

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class MainActivity : ComponentActivity() {

    private lateinit var allSettings: Map<AppChoice, BlockerSettings>
    private var app = AppChoice.YOUTUBE
    private val settings: BlockerSettings get() = allSettings.getValue(app)
    private var state by mutableStateOf(HomeState())
    private lateinit var focus: FocusSettings
    private var focusState by mutableStateOf(FocusState())
    private var focusOpen by mutableStateOf(false)
    private val handler = Handler(Looper.getMainLooper())

    /** Il servizio può collegarsi e il conteggio può cambiare mentre la schermata è aperta. */
    private val refreshLoop = object : Runnable {
        override fun run() {
            refresh()
            handler.postDelayed(this, REFRESH_MS)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        allSettings = AppChoice.entries.associateWith { BlockerSettings(this, it.target) }
        focus = FocusSettings(this)
        focusOpen = savedInstanceState?.getBoolean(FOCUS) == true
        refresh()
        savedInstanceState?.getString(APP)?.let { app = AppChoice.valueOf(it) }
        setContent {
            DetoxzTheme {
                val openAccessibility = { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                if (focusOpen) {
                    FocusScreen(
                        state = focusState,
                        onBack = { focusOpen = false },
                        onOpenAccessibility = openAccessibility,
                        onAppChange = { name, on ->
                            focus.apps = if (on) focus.apps + name else focus.apps - name
                            refresh()
                        },
                        onStepsChange = { focus.steps = it; refresh() },
                        onStart = { focus.start(System.currentTimeMillis()); refresh() },
                        onStop = { focus.stop(); refresh() },
                    )
                    return@DetoxzTheme
                }
                HomeScreen(
                    state = state,
                    focus = focusState,
                    onOpenFocus = { focusOpen = true },
                    onOpenAccessibility = openAccessibility,
                    onAppChange = { app = it; refresh() },
                    onModeChange = { settings.mode = it; refresh() },
                    onLimitChange = { settings.limit = it; refresh() },
                    onSectionChange = { settings.blockSection = it; refresh() },
                    onLinksChange = { settings.allowLinks = it; refresh() },
                    onLinkExtraChange = { settings.linkExtra = it; refresh() },
                    onPauseChange = { settings.pause = it; refresh() },
                    onPauseSecondsChange = { settings.pauseSeconds = it; refresh() },
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(APP, app.name)
        outState.putBoolean(FOCUS, focusOpen)
    }

    override fun onResume() {
        super.onResume()
        refreshLoop.run()
    }

    override fun onPause() {
        handler.removeCallbacks(refreshLoop)
        super.onPause()
    }

    private fun refresh() {
        val serviceOn = isBlockerEnabled()
        val session = focus.session
        focusState = FocusState(
            serviceOn = serviceOn,
            apps = session.apps,
            steps = focus.steps,
            until = if (session.isActive(System.currentTimeMillis())) clockTime(this, session.endsAt) else null,
        )
        state = HomeState(
            app = app,
            serviceOn = serviceOn,
            mode = settings.mode,
            limit = settings.limit,
            seenToday = settings.seenToday,
            blockSection = settings.blockSection,
            allowLinks = settings.allowLinks,
            linkExtra = settings.linkExtra,
            pause = settings.pause,
            pauseSeconds = settings.pauseSeconds,
        )
    }

    private fun isBlockerEnabled(): Boolean =
        getSystemService(AccessibilityManager::class.java)
            .getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any {
                val service = it.resolveInfo.serviceInfo
                service.packageName == packageName && service.name == BlockerService::class.java.name
            }

    private companion object {
        const val REFRESH_MS = 1000L
        const val APP = "app"
        const val FOCUS = "focus"
    }
}
