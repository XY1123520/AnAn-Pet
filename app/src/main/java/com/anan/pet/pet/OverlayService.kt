package com.anan.pet.pet

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.webkit.WebView
import android.webkit.WebViewClient
import com.anan.pet.ui.BubbleView
import com.anan.pet.behavior.GestureDetector
import com.anan.pet.perception.AppMonitor
import com.anan.pet.perception.TimeAwareness
import com.anan.pet.emotion.HeatEngine

/**
 * 前台服务：承载悬浮窗（透明 WebView 渲染 SVG 桌宠）。
 */
class OverlayService : Service() {

    private lateinit var wm: WindowManager
    private var petView: WebView? = null
    private var bubble: BubbleView? = null
    private lateinit var gestures: GestureDetector
    private lateinit var heat: HeatEngine
    private val main = Handler(Looper.getMainLooper())

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        heat = HeatEngine(this)
        startForegroundWithNotification()
        addPet()
        startPerception()
    }

    private fun startForegroundWithNotification() {
        val id = "anan_pet"
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(id, "安安桌宠", NotificationManager.IMPORTANCE_LOW)
        )
        val n: Notification = Notification.Builder(this, id)
            .setContentTitle("安安在屏幕上")
            .setContentText("我在这里呢。")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setOngoing(true)
            .build()
        startForeground(1, n)
    }

    @SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
    private fun addPet() {
        val web = WebView(this)
        web.setBackgroundColor(0x00000000)
        web.settings.javaScriptEnabled = true
        web.settings.mediaPlaybackRequiresUserGesture = false
        web.webViewClient = WebViewClient()
        web.loadUrl("file:///android_asset/pet/pet.html")

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 0
            y = 400
        }
        wm.addView(web, params)
        petView = web

        bubble = BubbleView(this).also { wm.addView(it, bubbleParams(web)) }

        gestures = GestureDetector(web, object : GestureDetector.Callback {
            override fun onTap() { PetScript.call(web, "react", "tap") }
            override fun onDoubleTap() { PetScript.call(web, "react", "double") }
            override fun onLongPress() { PetScript.call(web, "hideFace") }
            override fun onFling() {
                PetScript.call(web, "react", "fling")
                main.postDelayed({ PetScript.call(web, "react", "crawlBack") }, 3000)
            }
            override fun onCombo(count: Int) { PetScript.call(web, "react", "combo${if (count >= 8) 8 else if (count >= 5) 5 else 3}") }
        })
    }

    private fun bubbleParams(anchor: View): WindowManager.LayoutParams {
        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = anchor.layoutParams?.let { 100 } ?: 100
            y = 200
        }
    }

    private fun startPerception() {
        AppMonitor.start(this) { pkg ->
            main.post {
                PetScript.call(petView ?: return@post, "appEvent", pkg)
            }
        }
        TimeAwareness.register(this) { text ->
            bubble?.show(text)
        }
        HeatEngine.install(this)
    }

    override fun onDestroy() {
        AppMonitor.stop()
        petView?.let { wm.removeView(it) }
        bubble?.let { wm.removeView(it) }
        super.onDestroy()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        stopSelf()
    }
}
