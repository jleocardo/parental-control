package com.parentalcontrol.core.background

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.parentalcontrol.core.synchronization.EnforcementStatusStore

/** Reinicia o serviço de aplicação após reboot ou atualização do app. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val status = EnforcementStatusStore(context)
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) status.markBoot()
        if (status.enabled) {
            val origin = if (intent.action == Intent.ACTION_BOOT_COMPLETED) "boot" else "update"
            EnforcementService.start(context, origin)
        }
    }
}
