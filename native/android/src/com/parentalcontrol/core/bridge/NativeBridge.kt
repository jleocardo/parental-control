package com.parentalcontrol.core.bridge

import android.app.Activity
import android.os.Handler
import android.os.Looper
import com.parentalcontrol.core.background.EnforcementService
import com.parentalcontrol.core.permissions.PermissionsManager
import com.parentalcontrol.core.restrictions.AppRule
import com.parentalcontrol.core.restrictions.PolicyStore
import com.parentalcontrol.core.restrictions.Restrictor
import com.parentalcontrol.core.restrictions.RuleEvaluator
import com.parentalcontrol.core.synchronization.EnforcementStatusStore
import com.parentalcontrol.core.synchronization.PolicySync
import com.parentalcontrol.core.usage.InstalledApps
import com.parentalcontrol.core.usage.RecordedUsageStore
import com.parentalcontrol.core.usage.UsageStatsReader
import io.flutter.plugin.common.BinaryMessenger
import io.flutter.plugin.common.MethodChannel
import java.util.concurrent.Executors

/** Único canal entre Flutter e o módulo nativo Android. */
object NativeBridge {
    const val CHANNEL = "parental_control/native"
    private val io = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    fun register(activity: Activity, messenger: BinaryMessenger) {
        val ctx = activity.applicationContext
        MethodChannel(messenger, CHANNEL).setMethodCallHandler { call, result ->
            fun async(block: () -> Any?) = io.execute {
                try {
                    val v = block()
                    main.post { result.success(v) }
                } catch (e: Exception) {
                    main.post { result.error(e.javaClass.simpleName, e.message, null) }
                }
            }
            when (call.method) {
                "getPermissionStatus" -> result.success(PermissionsManager.status(ctx))
                "openUsageAccessSettings" -> { PermissionsManager.openUsageAccess(activity); result.success(null) }
                "openAppDetails" -> { PermissionsManager.openAppDetails(activity); result.success(null) }
                "openOverlaySettings" -> { PermissionsManager.openOverlay(activity); result.success(null) }
                "requestNotifications" -> { PermissionsManager.requestNotifications(activity); result.success(null) }
                "requestIgnoreBatteryOptimizations" -> { PermissionsManager.requestIgnoreBattery(activity); result.success(null) }

                "getInstalledApps" -> async { InstalledApps.list(ctx, call.argument<Boolean>("withIcons") ?: true) }
                "getTodayUsage" -> async {
                    if (!PermissionsManager.hasUsageAccess(ctx)) throw IllegalStateException("Sem acesso ao uso")
                    mapOf(
                        "system" to UsageStatsReader(ctx).todayUsageMs(),
                        "recorded" to RecordedUsageStore(ctx).today(),
                    )
                }

                "getPolicy" -> async {
                    val store = PolicyStore(ctx)
                    val usage = if (PermissionsManager.hasUsageAccess(ctx)) UsageStatsReader(ctx).todayUsageMs() else emptyMap()
                    mapOf(
                        "version" to store.version,
                        "rules" to store.rules().map { r ->
                            val d = RuleEvaluator.evaluate(r, usage[r.packageName] ?: 0L)
                            r.toMap() + mapOf(
                                "usedTodayMs" to (usage[r.packageName] ?: 0L),
                                "blockedNow" to d.blocked,
                                "reason" to d.reason,
                                "remainingMs" to d.remainingMs,
                            )
                        },
                    )
                }
                "setRule" -> async {
                    val v = PolicyStore(ctx).upsert(AppRule.fromMap(call.arguments as Map<*, *>))
                    EnforcementService.refresh(ctx); v
                }
                "removeRule" -> async {
                    val v = PolicyStore(ctx).remove(call.argument<String>("packageName")!!)
                    EnforcementService.refresh(ctx); v
                }
                "applyPolicy" -> async {
                    val args = call.arguments as Map<*, *>
                    val rules = (args["rules"] as List<*>).map { AppRule.fromMap(it as Map<*, *>) }
                    PolicySync.applyPolicy(ctx, (args["version"] as Number).toLong(), rules)
                }

                "startEnforcement" -> { EnforcementService.start(ctx, "user"); result.success(null) }
                "stopEnforcement" -> { EnforcementService.stop(ctx); result.success(null) }
                "getEnforcementStatus" -> result.success(
                    EnforcementStatusStore(ctx).snapshot() + mapOf(
                        "serviceRunning" to EnforcementService.running,
                        "mechanismAvailable" to Restrictor.mechanism(ctx).name,
                        "now" to System.currentTimeMillis(),
                    )
                )
                else -> result.notImplemented()
            }
        }
    }
}
