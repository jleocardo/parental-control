package com.parentalcontrol.core.usage

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context

/**
 * Acompanha incrementalmente o app em primeiro plano lendo só os eventos novos
 * desde a última consulta (barato o suficiente para rodar a cada segundo).
 */
class ForegroundTracker(context: Context) {
    private val usm = context.applicationContext.getSystemService(UsageStatsManager::class.java)
    private val reader = UsageStatsReader(context)
    private var lastQuery = 0L
    var current: String? = null
        private set

    fun poll(now: Long = System.currentTimeMillis()): String? {
        if (lastQuery == 0L) {
            current = reader.currentForeground(now)
            lastQuery = now
            return current
        }
        val events = usm.queryEvents(lastQuery - 2_000, now) ?: return current
        val e = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(e)
            if (e.timeStamp < lastQuery - 2_000) continue
            when (e.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> current = e.packageName
                UsageEvents.Event.ACTIVITY_PAUSED,
                UsageEvents.Event.ACTIVITY_STOPPED -> if (e.packageName == current) current = null
                UsageEvents.Event.SCREEN_NON_INTERACTIVE -> current = null
            }
        }
        lastQuery = now
        return current
    }
}
