package com.parentalcontrol.core.usage

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import java.time.LocalDate
import java.time.ZoneId

/**
 * Lê estatísticas do sistema via UsageStatsManager (exige "Acesso ao uso").
 * Calcula o tempo em primeiro plano a partir dos eventos, que é mais preciso
 * que os buckets agregados de queryUsageStats.
 */
class UsageStatsReader(context: Context) {
    private val usm = context.applicationContext.getSystemService(UsageStatsManager::class.java)

    fun startOfToday(): Long =
        LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    /** Tempo em primeiro plano hoje, por pacote (ms). */
    fun todayUsageMs(now: Long = System.currentTimeMillis()): Map<String, Long> {
        val totals = HashMap<String, Long>()
        val events = usm.queryEvents(startOfToday(), now) ?: return totals
        val e = UsageEvents.Event()
        var current: String? = null
        var since = 0L
        fun close(at: Long) {
            val pkg = current ?: return
            if (at > since) totals[pkg] = (totals[pkg] ?: 0L) + (at - since)
            current = null
        }
        while (events.hasNextEvent()) {
            events.getNextEvent(e)
            when (e.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> {
                    if (current != e.packageName) {
                        close(e.timeStamp)
                        current = e.packageName
                        since = e.timeStamp
                    }
                }
                UsageEvents.Event.ACTIVITY_PAUSED,
                UsageEvents.Event.ACTIVITY_STOPPED -> if (e.packageName == current) close(e.timeStamp)
                UsageEvents.Event.SCREEN_NON_INTERACTIVE,
                UsageEvents.Event.DEVICE_SHUTDOWN -> close(e.timeStamp)
            }
        }
        close(now)
        return totals
    }

    /**
     * App em primeiro plano agora, com base no último evento RESUMED/PAUSED
     * dos últimos [lookbackMs]. Retorna null se nenhum app estiver ativo.
     */
    fun currentForeground(now: Long = System.currentTimeMillis(), lookbackMs: Long = 6 * 3_600_000L): String? {
        val events = usm.queryEvents(now - lookbackMs, now) ?: return null
        val e = UsageEvents.Event()
        var current: String? = null
        while (events.hasNextEvent()) {
            events.getNextEvent(e)
            when (e.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> current = e.packageName
                UsageEvents.Event.ACTIVITY_PAUSED,
                UsageEvents.Event.ACTIVITY_STOPPED -> if (e.packageName == current) current = null
                UsageEvents.Event.SCREEN_NON_INTERACTIVE -> current = null
            }
        }
        return current
    }
}
