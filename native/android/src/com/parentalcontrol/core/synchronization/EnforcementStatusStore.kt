package com.parentalcontrol.core.synchronization

import android.content.Context

/**
 * Estado EFETIVO de aplicação no aparelho — separado das regras e das estatísticas.
 * É isso que deve ser reportado ao responsável: uma regra só conta como ativa
 * se o serviço confirmou que está rodando com um mecanismo disponível.
 */
class EnforcementStatusStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("pc_status", Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = prefs.getBoolean("enabled", false)
        set(v) { prefs.edit().putBoolean("enabled", v).apply() }

    fun heartbeat(mechanism: String, appliedVersion: Long) {
        prefs.edit()
            .putLong("lastHeartbeat", System.currentTimeMillis())
            .putString("mechanism", mechanism)
            .putLong("appliedPolicyVersion", appliedVersion)
            .apply()
    }

    fun markServiceStarted(origin: String) {
        prefs.edit()
            .putLong("serviceStartedAt", System.currentTimeMillis())
            .putString("serviceStartOrigin", origin)
            .apply()
    }

    fun markBoot() {
        prefs.edit().putLong("lastBootReceivedAt", System.currentTimeMillis()).apply()
    }

    fun recordBlock(pkg: String, reason: String, mechanism: String) {
        prefs.edit()
            .putString("lastBlockPackage", pkg)
            .putString("lastBlockReason", reason)
            .putString("lastBlockMechanism", mechanism)
            .putLong("lastBlockAt", System.currentTimeMillis())
            .putInt("blockCount", prefs.getInt("blockCount", 0) + 1)
            .apply()
    }

    fun recordError(msg: String) {
        prefs.edit().putString("lastError", msg).putLong("lastErrorAt", System.currentTimeMillis()).apply()
    }

    fun snapshot(): Map<String, Any?> = prefs.all.toMap()
}
