package com.anan.pet.emotion

import android.content.Context
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager
import android.webkit.WebView

/**
 * Heat 热度 0-100，屏幕边缘红色渐变叠加层，30 秒衰减一格。
 */
class HeatEngine(private val context: Context) {

    private var heat = 0
    private var overlay: WebView? = null
    private val handler = Handler(Looper.getMainLooper())
    private val wm
        get() = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    companion object {
        private var singleton: HeatEngine? = null
        fun install(c: Context): HeatEngine {
            if (singleton == null) singleton = HeatEngine(c)
            return singleton!!
        }
        fun get(): HeatEngine? = singleton
    }

    fun current(): Int = heat

    /** 启动 30 秒衰减循环。 */
    fun startDecay() {
        handler.removeCallbacksAndMessages(null)
        val tick = object : Runnable {
            override fun run() {
                decayTick()
                handler.postDelayed(this, 30_000L)
            }
        }
        handler.postDelayed(tick, 30_000L)
    }

    fun add(amount: Int) {
        heat = (heat + amount).coerceAtLeast(0).coerceAtMost(100)
        render()
    }

    /** 摸/打一下后清空热度，红边立刻消失。 */
    fun reset() {
        heat = 0
        render()
    }

    fun decayTick() {
        if (heat > 0) {
            heat--
            render()
        }
    }

    private fun render() {
        val web = overlay
        if (web == null) {
            // 热度为 0 且还没创建过叠加层，就不用开叠加层
            if (heat <= 0) return
            overlay = createOverlay()
            overlay!!.evaluateJavascript("window.setHeat && window.setHeat($heat)", null)
            return
        }
        web.evaluateJavascript("window.setHeat && window.setHeat($heat)", null)
    }

    private fun createOverlay(): WebView {
        val web = WebView(context)
        web.setBackgroundColor(0x00000000)
        web.settings.javaScriptEnabled = true
        web.loadUrl("file:///android_asset/pet/heat.html")
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                    or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.CENTER }
        wm.addView(web, lp)
        return web
    }
}
