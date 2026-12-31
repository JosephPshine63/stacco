package dev.detoxz.app

import android.content.Context
import androidx.core.content.edit
import java.time.LocalDate

/** Scelte dell'utente, salvate solo sul telefono. */
class BlockerSettings(context: Context) : ShortsStore {

    private val prefs = context.getSharedPreferences("blocker", Context.MODE_PRIVATE)

    override var mode: ShortsMode
        get() = ShortsMode.entries.firstOrNull { it.name == prefs.getString(MODE, null) }
            ?: ShortsMode.BLOCK
        set(value) = prefs.edit { putString(MODE, value.name) }

    override var limit: Int
        get() = prefs.getInt(LIMIT, DEFAULT_LIMIT)
        set(value) = prefs.edit { putInt(LIMIT, value.coerceIn(LIMIT_RANGE)) }

    override var blockSection: Boolean
        get() = prefs.getBoolean(SECTION, false)
        set(value) = prefs.edit { putBoolean(SECTION, value) }

    override var allowLinks: Boolean
        get() = prefs.getBoolean(LINKS, true)
        set(value) = prefs.edit { putBoolean(LINKS, value) }

    override var linkExtra: Int
        get() = prefs.getInt(LINK_EXTRA, DEFAULT_LINK_EXTRA)
        set(value) = prefs.edit { putInt(LINK_EXTRA, value.coerceIn(LINK_EXTRA_RANGE)) }

    /** Riparte da zero ogni giorno. */
    override var seenToday: Int
        get() = if (prefs.getString(DAY, null) == today()) prefs.getInt(SEEN, 0) else 0
        set(value) = prefs.edit {
            putString(DAY, today())
            putInt(SEEN, value)
        }

    private fun today() = LocalDate.now().toString()

    companion object {
        val LIMIT_RANGE = 1..50
        val LINK_EXTRA_RANGE = 0..10
        private const val DEFAULT_LIMIT = 3
        private const val DEFAULT_LINK_EXTRA = 2
        private const val LINKS = "shorts_allow_links"
        private const val LINK_EXTRA = "shorts_link_extra"
        private const val MODE = "shorts_mode"
        private const val LIMIT = "shorts_limit"
        private const val SECTION = "shorts_block_section"
        private const val DAY = "shorts_day"
        private const val SEEN = "shorts_seen"
    }
}
