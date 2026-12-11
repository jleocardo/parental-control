package com.parentalcontrol.core.usage

import android.content.Context
import org.json.JSONObject
import java.time.LocalDate

/**
 * Tempo registrado pelo próprio serviço (independente das estatísticas do sistema).
 * Guarda só totais diários por pacote — nada de conteúdo, títulos ou URLs.
 * Mantém os últimos 7 dias.
 */
class RecordedUsageStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("pc_recorded_usage", Context.MODE_PRIVATE)
    private val pending = HashMap<String, Long>()
    private var lastFlush = 0L

    @Synchronized
    fun add(packageName: String, ms: Long) {
        if (ms <= 0) return
        pending[packageName] = (pending[packageName] ?: 0L) + ms
        val now = System.currentTimeMillis()
        if (now - lastFlush > 15_000) flush(now)
    }

    @Synchronized
    fun flush(now: Long = System.currentTimeMillis()) {
        lastFlush = now
        if (pending.isEmpty()) return
        val key = LocalDate.now().toString()
        val day = JSONObject(prefs.getString(key, null) ?: "{}")
        pending.forEach { (pkg, ms) -> day.put(pkg, day.optLong(pkg, 0L) + ms) }
        pending.clear()
        val editor = prefs.edit().putString(key, day.toString())
        val cutoff = LocalDate.now().minusDays(7).toString()
        prefs.all.keys.filter { it < cutoff }.forEach { editor.remove(it) }
        editor.apply()
    }

    @Synchronized
    fun today(): Map<String, Long> {
        flush()
        val day = JSONObject(prefs.getString(LocalDate.now().toString(), null) ?: "{}")
        return day.keys().asSequence().associateWith { day.getLong(it) }
    }
}
