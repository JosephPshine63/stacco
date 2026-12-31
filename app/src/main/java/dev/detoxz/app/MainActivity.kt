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

    private lateinit var settings: BlockerSettings
    private var state by mutableStateOf(HomeState())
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
        settings = BlockerSettings(this)
        setContent {
            DetoxzTheme {
                HomeScreen(
                    state = state,
                    onOpenAccessibility = { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                    onModeChange = { settings.mode = it; refresh() },
                    onLimitChange = { settings.limit = it; refresh() },
                    onSectionChange = { settings.blockSection = it; refresh() },
                    onLinksChange = { settings.allowLinks = it; refresh() },
                    onLinkExtraChange = { settings.linkExtra = it; refresh() },
                )
            }
        }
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
        state = HomeState(
            serviceOn = isBlockerEnabled(),
            mode = settings.mode,
            limit = settings.limit,
            seenToday = settings.seenToday,
            blockSection = settings.blockSection,
            allowLinks = settings.allowLinks,
            linkExtra = settings.linkExtra,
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
    }
}
