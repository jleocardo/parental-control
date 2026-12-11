package com.parentalcontrol.core.synchronization

import android.content.Context
import com.parentalcontrol.core.background.EnforcementService
import com.parentalcontrol.core.restrictions.AppRule
import com.parentalcontrol.core.restrictions.PolicyStore

/**
 * Ponto de entrada da sincronização com o backend (ainda não definido).
 * Recebe uma política completa versionada; aplicar a mesma versão duas vezes
 * não tem efeito (idempotente). O resultado deve ser reportado ao backend.
 */
object PolicySync {
    fun applyPolicy(ctx: Context, version: Long, rules: List<AppRule>): Map<String, Any?> {
        val store = PolicyStore(ctx)
        val applied = store.replaceAll(rules, version)
        if (applied) EnforcementService.refresh(ctx)
        return mapOf(
            "applied" to applied,
            "currentVersion" to store.version,
            "appliedAt" to System.currentTimeMillis(),
        )
    }
}
