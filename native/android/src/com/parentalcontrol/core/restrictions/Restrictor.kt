package com.parentalcontrol.core.restrictions

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.provider.Settings

/** Mecanismo de restrição efetivamente disponível neste aparelho. */
enum class Mechanism { DEVICE_OWNER_SUSPEND, OVERLAY_INTERCEPT, NONE }

object Restrictor {
    fun mechanism(context: Context): Mechanism = when {
        isDeviceOwner(context) -> Mechanism.DEVICE_OWNER_SUSPEND
        Settings.canDrawOverlays(context) -> Mechanism.OVERLAY_INTERCEPT
        else -> Mechanism.NONE
    }

    fun isDeviceOwner(context: Context): Boolean {
        val dpm = context.getSystemService(DevicePolicyManager::class.java) ?: return false
        return dpm.isDeviceOwnerApp(context.packageName)
    }

    /**
     * Modo Device Owner: suspende o pacote no sistema (bloqueio real em nível de SO).
     * Retorna a lista de pacotes que o sistema NÃO conseguiu suspender.
     */
    fun setSuspended(context: Context, packages: List<String>, suspended: Boolean): List<String> {
        if (packages.isEmpty()) return emptyList()
        val dpm = context.getSystemService(DevicePolicyManager::class.java) ?: return packages
        val admin = ComponentName(context, ParentalAdminReceiver::class.java)
        return try {
            dpm.setPackagesSuspended(admin, packages.toTypedArray(), suspended).toList()
        } catch (e: SecurityException) {
            packages
        }
    }
}
