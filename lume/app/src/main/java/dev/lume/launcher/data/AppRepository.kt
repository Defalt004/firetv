package dev.lume.launcher.data

import android.content.Context
import android.content.Intent
import dev.lume.launcher.model.AppEntry

/** Lista os apps que podem ser abertos (TV primeiro, depois launcher comum), sem duplicar pacote. */
class AppRepository(private val context: Context) {

    fun load(): List<AppEntry> {
        val pm = context.packageManager
        val seen = LinkedHashMap<String, AppEntry>()
        for (category in listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)) {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(category)
            for (info in pm.queryIntentActivities(intent, 0)) {
                val pkg = info.activityInfo.packageName
                if (pkg !in seen) seen[pkg] = AppEntry(pkg, info.loadLabel(pm).toString())
            }
        }
        return seen.values.toList()
    }

    fun launchIntent(pkg: String): Intent? {
        val pm = context.packageManager
        return (pm.getLeanbackLaunchIntentForPackage(pkg) ?: pm.getLaunchIntentForPackage(pkg))
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
