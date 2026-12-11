# Canal `parental_control/native`

| Método | Args | Retorno |
|---|---|---|
| getPermissionStatus | — | usageAccess, overlay, notifications, batteryOptimizationIgnored, deviceOwner, sdkInt, manufacturer, model |
| openUsageAccessSettings / openOverlaySettings / requestNotifications / requestIgnoreBatteryOptimizations | — | — |
| getInstalledApps | withIcons | [{packageName, label, icon(PNG)}] |
| getTodayUsage | — | {system: {pkg: ms}, recorded: {pkg: ms}} |
| getPolicy | — | {version, rules: [regra + usedTodayMs, blockedNow, reason, remainingMs]} |
| setRule | AppRule | nova versão |
| removeRule | packageName | nova versão |
| applyPolicy | {version, rules} | {applied, currentVersion, appliedAt} — ignora versão ≤ atual |
| startEnforcement / stopEnforcement | — | — |
| getEnforcementStatus | — | serviceRunning, lastHeartbeat, mechanismAvailable, appliedPolicyVersion, lastBootReceivedAt, serviceStartedAt, serviceStartOrigin, lastBlock*, blockCount, lastError |
