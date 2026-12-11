package com.parentalcontrol.core.restrictions

import java.time.LocalTime

data class Decision(val blocked: Boolean, val reason: String?, val remainingMs: Long?)

/** Avalia uma regra contra o uso do dia e o horário atual. Puro, sem efeitos colaterais. */
object RuleEvaluator {
    fun evaluate(rule: AppRule?, usedTodayMs: Long, now: LocalTime = LocalTime.now()): Decision {
        if (rule == null) return Decision(false, null, null)
        if (rule.alwaysBlocked) return Decision(true, "Bloqueado pelo responsável", 0)

        val start = parse(rule.blockStart)
        val end = parse(rule.blockEnd)
        if (start != null && end != null && inWindow(now, start, end)) {
            return Decision(true, "Fora do horário permitido (${rule.blockStart}–${rule.blockEnd})", 0)
        }

        val limit = rule.dailyLimitMinutes ?: return Decision(false, null, null)
        val remaining = limit * 60_000L - usedTodayMs
        return if (remaining <= 0) Decision(true, "Limite diário de $limit min atingido", 0)
        else Decision(false, null, remaining)
    }

    fun inWindow(now: LocalTime, start: LocalTime, end: LocalTime): Boolean =
        if (start <= end) now >= start && now < end
        else now >= start || now < end // janela que cruza a meia-noite

    private fun parse(s: String?): LocalTime? = try {
        s?.let { LocalTime.parse(it) }
    } catch (_: Exception) {
        null
    }
}
