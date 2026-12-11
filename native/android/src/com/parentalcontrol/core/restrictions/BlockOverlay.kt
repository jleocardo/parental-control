package com.parentalcontrol.core.restrictions

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Interceptação por sobreposição: quando um app restrito vem para frente, o serviço
 * leva o usuário para a tela inicial e mostra esta tela explicando o motivo.
 * Não é um bloqueio em nível de sistema (ver documentação de riscos).
 */
class BlockOverlay(context: Context) {
    private val ctx = context.applicationContext
    private val wm = ctx.getSystemService(WindowManager::class.java)
    private val main = Handler(Looper.getMainLooper())
    private var view: View? = null
    private val autoHide = Runnable { hide() }

    val isShowing: Boolean get() = view != null

    fun show(appLabel: String, reason: String): Boolean {
        if (!Settings.canDrawOverlays(ctx)) return false
        main.removeCallbacks(autoHide)
        hide()
        val root = object : LinearLayout(ctx) {
            override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                if (event.keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                    goHomeAndHide(); return true
                }
                return super.dispatchKeyEvent(event)
            }
        }.apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#F21A237E"))
            setPadding(64, 64, 64, 64)
            isFocusableInTouchMode = true
        }
        root.addView(TextView(ctx).apply {
            text = "⏳ $appLabel está bloqueado"
            textSize = 24f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        })
        root.addView(TextView(ctx).apply {
            text = reason
            textSize = 16f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, 32, 0, 48)
        })
        root.addView(Button(ctx).apply {
            text = "Voltar à tela inicial"
            setOnClickListener { goHomeAndHide() }
        })

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        )
        return try {
            wm.addView(root, params)
            view = root
            root.requestFocus()
            // Com a janela visível, o app pode abrir a tela inicial em segundo plano.
            goHome()
            main.postDelayed(autoHide, 6_000)
            true
        } catch (e: Exception) {
            view = null
            false
        }
    }

    fun hide() {
        val v = view ?: return
        view = null
        try { wm.removeView(v) } catch (_: Exception) {}
    }

    private fun goHomeAndHide() { goHome(); hide() }

    private fun goHome() {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try { ctx.startActivity(home) } catch (_: Exception) {}
    }
}
