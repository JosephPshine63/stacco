package dev.detoxz.app

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.telecom.TelecomManager
import java.text.Collator

data class InstalledApp(val packageName: String, val name: String)

/** App apribili dal launcher, tranne quelle che servono sempre: telefono, impostazioni, launcher. */
fun installedApps(context: Context): List<InstalledApp> {
    val packages = context.packageManager
    val home = packages.resolveActivity(
        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
        PackageManager.MATCH_DEFAULT_ONLY,
    )?.activityInfo?.packageName
    val dialer = context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage
    val excluded = BlockerConfig.neverInFocus + setOfNotNull(context.packageName, home, dialer)
    return packages.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
        .map { it.activityInfo }
        .filter { it.packageName !in excluded }
        .distinctBy { it.packageName }
        .map { InstalledApp(it.packageName, it.applicationInfo.loadLabel(packages).toString()) }
        .sortedWith(compareBy(Collator.getInstance()) { it.name })
}

/** Nome mostrato all'utente, o null se l'app non c'è più. */
fun appName(context: Context, packageName: String): String? = runCatching {
    val packages = context.packageManager
    packages.getApplicationInfo(packageName, 0).loadLabel(packages).toString()
}.getOrNull()
