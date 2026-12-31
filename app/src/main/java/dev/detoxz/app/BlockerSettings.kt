package dev.detoxz.app

import android.content.Context
import androidx.core.content.edit
import java.time.LocalDate

/** Scelte dell'utente per una app, salvate solo sul telefono. */
class BlockerSettings(context: Context, target: BlockerConfig.Target) : ShortsStore {

    private val prefs = context.getSharedPreferences("blocker", Context.MODE_PRIVATE)
    private val key = target.settingsKey
    private val modeKey = "${key}_mode"
    private val limitKey = "${key}_limit"
    private val sectionKey = "${key}_block_section"
    private val linksKey = "${key}_allow_links"
    private val linkExtraKey = "${key}_link_extra"
    private val pauseKey = "${key}_pause"
    private val pauseSecondsKey = "${key}_pause_seconds"
    private val dayKey = "${key}_day"
    private val seenKey = "${key}_seen"

    override var mode: ShortsMode
        get() = ShortsMode.entries.firstOrNull { it.name == prefs.getString(modeKey, null) }
            ?: ShortsMode.BLOCK
        set(value) = prefs.edit { putString(modeKey, value.name) }

    override var limit: Int
        get() = prefs.getInt(limitKey, DEFAULT_LIMIT)
        set(value) = prefs.edit { putInt(limitKey, value.coerceIn(LIMIT_RANGE)) }

    override var blockSection: Boolean
        get() = prefs.getBoolean(sectionKey, false)
        set(value) = prefs.edit { putBoolean(sectionKey, value) }

    override var allowLinks: Boolean
        get() = prefs.getBoolean(linksKey, true)
        set(value) = prefs.edit { putBoolean(linksKey, value) }

    override var linkExtra: Int
        get() = prefs.getInt(linkExtraKey, DEFAULT_LINK_EXTRA)
        set(value) = prefs.edit { putInt(linkExtraKey, value.coerceIn(LINK_EXTRA_RANGE)) }

    /** Pagina che chiede perché si è aperto il video, prima di mostrarlo. */
    var pause: Boolean
        get() = prefs.getBoolean(pauseKey, true)
        set(value) = prefs.edit { putBoolean(pauseKey, value) }

    var pauseSeconds: Int
        get() = prefs.getInt(pauseSecondsKey, DEFAULT_PAUSE_SECONDS)
        set(value) = prefs.edit { putInt(pauseSecondsKey, value.coerceIn(PAUSE_RANGE)) }

    /** Riparte da zero ogni giorno. */
    override var seenToday: Int
        get() = if (prefs.getString(dayKey, null) == today()) prefs.getInt(seenKey, 0) else 0
        set(value) = prefs.edit {
            putString(dayKey, today())
            putInt(seenKey, value)
        }

    private fun today() = LocalDate.now().toString()

    companion object {
        val LIMIT_RANGE = 1..50
        val LINK_EXTRA_RANGE = 0..10
        val PAUSE_RANGE = 3..15
        private const val DEFAULT_LIMIT = 3
        private const val DEFAULT_PAUSE_SECONDS = 5
        private const val DEFAULT_LINK_EXTRA = 2
    }
}
