package dev.detoxz.app

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/** App scelte per il Focus, durata e sessione in corso, salvate solo sul telefono. */
class FocusSettings(context: Context) {

    private val prefs = context.getSharedPreferences("focus", Context.MODE_PRIVATE)

    var apps: Set<String>
        get() = prefs.getStringSet(APPS, null)?.toSet().orEmpty()
        set(value) = prefs.edit { putStringSet(APPS, value) }

    /** Durata in quarti d'ora. */
    var steps: Int
        get() = prefs.getInt(STEPS, DEFAULT_STEPS)
        set(value) = prefs.edit { putInt(STEPS, value.coerceIn(FocusSession.STEPS)) }

    val session: FocusSession get() = FocusSession(apps, prefs.getLong(ENDS_AT, 0))

    fun start(now: Long) =
        prefs.edit { putLong(ENDS_AT, now + steps * FocusSession.STEP_MINUTES * FocusSession.MINUTE_MS) }

    fun stop() = prefs.edit { remove(ENDS_AT) }

    /** Android tiene solo un riferimento debole: chi ascolta deve conservare [listener]. */
    fun observe(listener: SharedPreferences.OnSharedPreferenceChangeListener) =
        prefs.registerOnSharedPreferenceChangeListener(listener)

    fun stopObserving(listener: SharedPreferences.OnSharedPreferenceChangeListener) =
        prefs.unregisterOnSharedPreferenceChangeListener(listener)

    private companion object {
        const val APPS = "apps"
        const val STEPS = "steps"
        const val ENDS_AT = "ends_at"
        const val DEFAULT_STEPS = 2
    }
}
