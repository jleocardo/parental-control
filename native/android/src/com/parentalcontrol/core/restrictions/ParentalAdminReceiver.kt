package com.parentalcontrol.core.restrictions

import android.app.admin.DeviceAdminReceiver

/**
 * Necessário apenas para o modo Device Owner (provisionamento dedicado).
 * Um app comum NÃO tem acesso a DevicePolicyManager; ver documentation/permissions.
 */
class ParentalAdminReceiver : DeviceAdminReceiver()
