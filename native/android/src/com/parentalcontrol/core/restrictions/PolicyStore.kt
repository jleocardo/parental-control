package com.parentalcontrol.core.restrictions

import android.content.Context
import org.json.JSONObject

/**
 * Regra configurada para um app. Separada de estatísticas de uso e do estado
 * efetivo de aplicação (ver EnforcementStatusStore).
 *
 * @param dailyLimitMinutes limite diário; null = sem limite.
 * @param blockStart/blockEnd janela de bloqueio "HH:mm" (pode cruzar meia-noite); null = sem janela.
 * @param alwaysBlocked bloqueio total.
 */
data class AppRule(
    val packageName: String,
    val dailyLimitMinutes: Int?,
    val blockStart: String?,
    val blockEnd: String?,
    val alwaysBlocked: Boolean,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("packageName", packageName)
        put("dailyLimitMinutes", dailyLimitMinutes ?: JSONObject.NULL)
        put("blockStart", blockStart ?: JSONObject.NULL)
        put("blockEnd", blockEnd ?: JSONObject.NULL)
        put("alwaysBlocked", alwaysBlocked)
    }

    fun toMap(): Map<String, Any?> = mapOf(
        "packageName" to packageName,
        "dailyLimitMinutes" to dailyLimitMinutes,
        "blockStart" to blockStart,
        "blockEnd" to blockEnd,
        "alwaysBlocked" to alwaysBlocked,
    )

    companion object {
        fun fromJson(o: JSONObject) = AppRule(
            packageName = o.getString("packageName"),
            dailyLimitMinutes = if (o.isNull("dailyLimitMinutes")) null else o.getInt("dailyLimitMinutes"),
            blockStart = if (o.isNull("blockStart")) null else o.getString("blockStart"),
            blockEnd = if (o.isNull("blockEnd")) null else o.getString("blockEnd"),
            alwaysBlocked = o.optBoolean("alwaysBlocked", false),
        )

        fun fromMap(m: Map<*, *>) = AppRule(
            packageName = m["packageName"] as String,
            dailyLimitMinutes = (m["dailyLimitMinutes"] as? Number)?.toInt(),
            blockStart = (m["blockStart"] as? String)?.takeIf { it.isNotBlank() },
            blockEnd = (m["blockEnd"] as? String)?.takeIf { it.isNotBlank() },
            alwaysBlocked = m["alwaysBlocked"] as? Boolean ?: false,
        )
    }
}

/**
 * Cache local das regras (funciona offline). Cada alteração incrementa a versão
 * da política; a sincronização só aceita versões mais novas (idempotente).
 */
class PolicyStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("pc_policy", Context.MODE_PRIVATE)

    val version: Long get() = prefs.getLong(KEY_VERSION, 0L)

    fun rules(): List<AppRule> {
        val raw = prefs.getString(KEY_RULES, null) ?: return emptyList()
        val obj = JSONObject(raw)
        return obj.keys().asSequence().map { AppRule.fromJson(obj.getJSONObject(it)) }.toList()
    }

    fun rule(packageName: String): AppRule? = rules().firstOrNull { it.packageName == packageName }

    @Synchronized
    fun upsert(rule: AppRule): Long {
        val obj = JSONObject(prefs.getString(KEY_RULES, null) ?: "{}")
        obj.put(rule.packageName, rule.toJson())
        return save(obj, version + 1)
    }

    @Synchronized
    fun remove(packageName: String): Long {
        val obj = JSONObject(prefs.getString(KEY_RULES, null) ?: "{}")
        obj.remove(packageName)
        return save(obj, version + 1)
    }

    /** Substitui todas as regras se [newVersion] for maior que a atual. Retorna true se aplicou. */
    @Synchronized
    fun replaceAll(rules: List<AppRule>, newVersion: Long): Boolean {
        if (newVersion <= version) return false
        val obj = JSONObject()
        rules.forEach { obj.put(it.packageName, it.toJson()) }
        save(obj, newVersion)
        return true
    }

    private fun save(obj: JSONObject, newVersion: Long): Long {
        prefs.edit().putString(KEY_RULES, obj.toString()).putLong(KEY_VERSION, newVersion).apply()
        return newVersion
    }

    private companion object {
        const val KEY_RULES = "rules"
        const val KEY_VERSION = "version"
    }
}
