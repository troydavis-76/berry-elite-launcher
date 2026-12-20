package com.example.bb10launcher.data

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Process

/** Applis récemment utilisées, d'après « Accès aux données d'utilisation » d'Android. */
object RecentAppsRepository {

    fun hasUsageAccess(context: Context): Boolean {
        val ops = context.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = ops.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    /** Paquets triés du plus récent au plus ancien, limités aux applis lançables. */
    fun loadRecent(
        context: Context,
        launchable: Set<String>,
        limit: Int = 12
    ): List<Pair<String, Long>> {
        val usm = context.getSystemService(UsageStatsManager::class.java) ?: return emptyList()
        val now = System.currentTimeMillis()
        val lastUsed = HashMap<String, Long>()
        try {
            val events = usm.queryEvents(now - 3L * 24 * 60 * 60 * 1000, now)
            val e = UsageEvents.Event()
            while (events.hasNextEvent()) {
                events.getNextEvent(e)
                if (e.eventType == UsageEvents.Event.ACTIVITY_RESUMED) {
                    lastUsed[e.packageName] = e.timeStamp
                }
            }
        } catch (_: Exception) {
            return emptyList()
        }
        return lastUsed.entries
            .filter { it.key in launchable && it.key != context.packageName }
            .sortedByDescending { it.value }
            .take(limit)
            .map { it.key to it.value }
    }
}
