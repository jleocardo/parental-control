package com.parentalcontrol.core.background

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.PowerManager
import com.parentalcontrol.core.permissions.PermissionsManager
import com.parentalcontrol.core.restrictions.BlockOverlay
import com.parentalcontrol.core.restrictions.Mechanism
import com.parentalcontrol.core.restrictions.PolicyStore
import com.parentalcontrol.core.restrictions.Restrictor
import com.parentalcontrol.core.restrictions.RuleEvaluator
import com.parentalcontrol.core.synchronization.EnforcementStatusStore
import com.parentalcontrol.core.usage.ForegroundTracker
import com.parentalcontrol.core.usage.InstalledApps
import com.parentalcontrol.core.usage.RecordedUsageStore
import com.parentalcontrol.core.usage.UsageStatsReader

/**
 * Serviço em primeiro plano: a cada segundo identifica o app ativo, registra o
 * tempo e aplica as regras com o mecanismo disponível no aparelho.
 */
class EnforcementService : Service() {
    private lateinit var worker: HandlerThread
    private lateinit var handler: Handler
    private lateinit var tracker: ForegroundTracker
    private lateinit var reader: UsageStatsReader
    private lateinit var recorded: RecordedUsageStore
    private lateinit var policies: PolicyStore
    private lateinit var status: EnforcementStatusStore
    private lateinit var overlay: BlockOverlay

    private var lastTick = 0L
    private var lastPkg: String? = null
    private var usageCache: Map<String, Long> = emptyMap()
    private var usageCacheAt = 0L
    private var suspended: Set<String> = emptySet()
    private var lastBlockedPkg: String? = null
    private var lastBlockedAt = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        tracker = ForegroundTracker(this)
        reader = UsageStatsReader(this)
        recorded = RecordedUsageStore(this)
        policies = PolicyStore(this)
        status = EnforcementStatusStore(this)
        overlay = BlockOverlay(this)
        worker = HandlerThread("pc-enforcement").also { it.start() }
        handler = Handler(worker.looper)
        setRunning(true)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        goForeground()
        when (intent?.action) {
            ACTION_REFRESH -> { usageCacheAt = 0L; handler.post(tick) }
            else -> {
                status.markServiceStarted(intent?.getStringExtra(EXTRA_ORIGIN) ?: "system-restart")
                handler.removeCallbacks(tick)
                handler.post(tick)
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        setRunning(false)
        handler.removeCallbacksAndMessages(null)
        recorded.flush()
        overlay.hide()
        worker.quitSafely()
        super.onDestroy()
    }

    private val tick = object : Runnable {
        override fun run() {
            try {
                step()
            } catch (e: Exception) {
                status.recordError("${e.javaClass.simpleName}: ${e.message}")
            }
            handler.postDelayed(this, TICK_MS)
        }
    }

    private fun step() {
        val now = System.currentTimeMillis()
        val mechanism = Restrictor.mechanism(this)
        status.heartbeat(mechanism.name, policies.version)

        if (!PermissionsManager.hasUsageAccess(this)) {
            status.recordError("Sem acesso ao uso: não é possível identificar o app ativo")
            lastTick = now
            return
        }

        val interactive = getSystemService(PowerManager::class.java).isInteractive
        val pkg = if (interactive) tracker.poll(now) else null

        // Registro de tempo próprio.
        if (lastTick > 0 && lastPkg != null && lastPkg == pkg) {
            recorded.add(pkg, (now - lastTick).coerceAtMost(5_000))
        }
        lastTick = now
        lastPkg = pkg

        // Estatísticas do sistema (atualizadas a cada 30s, ou quando há regra relevante).
        if (now - usageCacheAt > 30_000) {
            usageCache = reader.todayUsageMs(now)
            usageCacheAt = now
        }

        val rules = policies.rules()

        if (mechanism == Mechanism.DEVICE_OWNER_SUSPEND) {
            val shouldSuspend = rules.filter {
                RuleEvaluator.evaluate(it, usageCache[it.packageName] ?: 0L).blocked
            }.map { it.packageName }.toSet()
            val toSuspend = (shouldSuspend - suspended).toList()
            val toRelease = (suspended - shouldSuspend).toList()
            val failed = Restrictor.setSuspended(this, toSuspend, true)
            Restrictor.setSuspended(this, toRelease, false)
            toSuspend.filter { it !in failed }.forEach {
                status.recordBlock(it, "Suspenso pelo sistema", mechanism.name)
            }
            suspended = shouldSuspend - failed.toSet()
            return
        }

        if (pkg == null || pkg == packageName || isLauncher(pkg)) return
        val rule = rules.firstOrNull { it.packageName == pkg } ?: return
        // Uso em tempo real: estatística do sistema + tempo desde a última leitura.
        val used = (usageCache[pkg] ?: 0L) + (now - usageCacheAt).coerceAtLeast(0)
        val decision = RuleEvaluator.evaluate(rule, used)
        if (!decision.blocked) return

        if (mechanism == Mechanism.OVERLAY_INTERCEPT) {
            // Evita reabrir a tela várias vezes por segundo para o mesmo app.
            if (pkg == lastBlockedPkg && now - lastBlockedAt < 1_500) return
            lastBlockedPkg = pkg
            lastBlockedAt = now
            val label = InstalledApps.label(this, pkg)
            val reason = decision.reason ?: "Bloqueado"
            mainHandler.post {
                if (overlay.show(label, reason)) status.recordBlock(pkg, reason, mechanism.name)
                else status.recordError("Falha ao exibir bloqueio para $pkg")
            }
            usageCacheAt = 0L
        } else {
            status.recordError("Regra violada em $pkg, mas nenhum mecanismo de restrição disponível")
        }
    }

    private val mainHandler by lazy { Handler(mainLooper) }

    private var launchers: Set<String>? = null
    private fun isLauncher(pkg: String): Boolean {
        val set = launchers ?: packageManager.queryIntentActivities(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0
        ).map { it.activityInfo.packageName }.toSet().also { launchers = it }
        return pkg in set || pkg == "com.android.systemui"
    }

    private fun goForeground() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Controle parental ativo", NotificationManager.IMPORTANCE_LOW)
        )
        val open = packageManager.getLaunchIntentForPackage(packageName)?.let {
            PendingIntent.getActivity(this, 0, it, PendingIntent.FLAG_IMMUTABLE)
        }
        val n: Notification = Notification.Builder(this, CHANNEL)
            .setContentTitle("Controle parental ativo")
            .setContentText("Aplicando limites e horários neste aparelho")
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setOngoing(true)
            .setContentIntent(open)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, n)
        }
    }

    companion object {
        private const val CHANNEL = "enforcement"
        private const val NOTIF_ID = 4200
        private const val TICK_MS = 1_000L
        private const val ACTION_REFRESH = "com.parentalcontrol.REFRESH"
        private const val EXTRA_ORIGIN = "origin"

        @Volatile
        var running = false
            private set

        fun start(ctx: Context, origin: String) {
            EnforcementStatusStore(ctx).enabled = true
            val i = Intent(ctx, EnforcementService::class.java).putExtra(EXTRA_ORIGIN, origin)
            ctx.startForegroundService(i)
        }

        fun stop(ctx: Context) {
            EnforcementStatusStore(ctx).enabled = false
            ctx.stopService(Intent(ctx, EnforcementService::class.java))
        }

        /** Reavalia as regras imediatamente (após mudança de política). */
        fun refresh(ctx: Context) {
            if (!running) return
            ctx.startService(Intent(ctx, EnforcementService::class.java).setAction(ACTION_REFRESH))
        }

        internal fun setRunning(v: Boolean) { running = v }
    }
}
