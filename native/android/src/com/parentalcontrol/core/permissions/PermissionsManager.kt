package com.parentalcontrol.core.permissions

import android.Manifest
import android.app.Activity
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import com.parentalcontrol.core.restrictions.Restrictor

/** Verificação e solicitação das permissões especiais exigidas pelo controle. */
object PermissionsManager {
    fun hasUsageAccess(ctx: Context): Boolean {
        val ops = ctx.getSystemService(AppOpsManager::class.java)
        val mode = if (Build.VERSION.SDK_INT >= 29) {
            ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName)
        } else {
            @Suppress("DEPRECATION")
            ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName)
        }
        return if (mode == AppOpsManager.MODE_DEFAULT) {
            ctx.checkSelfPermission(Manifest.permission.PACKAGE_USAGE_STATS) == PackageManager.PERMISSION_GRANTED
        } else mode == AppOpsManager.MODE_ALLOWED
    }

    fun hasOverlay(ctx: Context) = Settings.canDrawOverlays(ctx)

    fun hasNotifications(ctx: Context) = Build.VERSION.SDK_INT < 33 ||
        ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun ignoresBatteryOptimizations(ctx: Context) =
        ctx.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(ctx.packageName)

    fun status(ctx: Context): Map<String, Any> = mapOf(
        "usageAccess" to hasUsageAccess(ctx),
        "overlay" to hasOverlay(ctx),
        "notifications" to hasNotifications(ctx),
        "batteryOptimizationIgnored" to ignoresBatteryOptimizations(ctx),
        "deviceOwner" to Restrictor.isDeviceOwner(ctx),
        "sdkInt" to Build.VERSION.SDK_INT,
        "manufacturer" to Build.MANUFACTURER,
        "model" to Build.MODEL,
    )

    fun openUsageAccess(a: Activity) = a.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))

    /**
     * Android 13+: apps instalados fora da loja têm "configurações restritas".
     * O usuário precisa liberar em Informações do app > ⋮ > Permitir configurações restritas.
     */
    fun openAppDetails(a: Activity) = a.startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${a.packageName}"))
    )

    fun openOverlay(a: Activity) = a.startActivity(
        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${a.packageName}"))
    )

    fun requestNotifications(a: Activity) {
        if (Build.VERSION.SDK_INT >= 33) a.requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 4201)
    }

    /** Política da Play Store: permitido para apps cuja função central exige execução contínua; justificar na revisão. */
    fun requestIgnoreBattery(a: Activity) = a.startActivity(
        Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${a.packageName}"))
    )
}
