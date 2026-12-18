package com.anan.pet.pet

import android.content.Context
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.WindowManager
import android.webkit.WebView

/**
 * Heat 屏幕边缘红边叠加层（只读，不挡触摸）。
 * 用单例保证不会重复 addView。
 */
object HeatOverlay {
    private var web: WebView? = null

    fun ensure(c: Context): WebView {
        web?.let { return it }
        val w = WebView(c)
        w.setBackgroundColor(0x00000000)
        w.settings.javaScriptEnabled = true
        w.loadUrl("file:///android_asset/pet/heat.html")
        val wm = c.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                    or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.CENTER }
        try { wm.addView(w, lp) } catch (_: Throwable) {}
        web = w
        return w
    }

    fun render(c: Context, heat: Int) {
        try {
            ensure(c).evaluateJavascript("window.setHeat && window.setHeat($heat)", null)
        } catch (_: Throwable) {}
    }
}
