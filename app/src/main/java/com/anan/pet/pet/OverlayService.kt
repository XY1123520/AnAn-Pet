package com.anan.pet.pet

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager
import android.webkit.WebView
import android.webkit.WebViewClient
import com.anan.pet.behavior.AppReaction
import com.anan.pet.behavior.BehaviorScheduler
import com.anan.pet.behavior.GestureDetector
import com.anan.pet.behavior.LonelinessSystem
import com.anan.pet.behavior.WaterReminder
import com.anan.pet.emotion.HeatEngine
import com.anan.pet.perception.AppMonitor
import com.anan.pet.perception.TimeAwareness
import com.anan.pet.ui.BubbleView

/**
 * 前台服务：承载悬浮窗（透明 WebView 渲染 SVG 桌宠）。
 */
class OverlayService : Service() {

    private lateinit var wm: WindowManager
    private var petView: WebView? = null
    private var bubble: BubbleView? = null
    private lateinit var gestures: GestureDetector
    private lateinit var loneliness: LonelinessSystem
    private lateinit var water: WaterReminder
    private lateinit var scheduler: BehaviorScheduler
    private val main = Handler(Looper.getMainLooper())

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        startForegroundWithNotification()
        try {
            addPet()
            startPerception()
        } catch (t: Throwable) {
            android.util.Log.e("AnAnPet", "init failed", t)
        }
    }

    private fun startForegroundWithNotification() {
        val id = "anan_pet"
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(
                NotificationChannel(id, "安安桌宠", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val n: Notification = Notification.Builder(this, id)
            .setContentTitle("安安在屏幕上")
            .setContentText("我在这里呢。")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(1, n)
        }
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

        bubble = BubbleView(this).also { wm.addView(it, bubbleParams()) }
        loneliness = LonelinessSystem(bubble!!)
        water = WaterReminder(bubble!!)
        scheduler = BehaviorScheduler(bubble!!)

        gestures = GestureDetector(web, object : GestureDetector.Callback {
            override fun onTap() {
                PetScript.call(web, "react", "tap")
                loneliness.reset()
            }
            override fun onDoubleTap() { PetScript.call(web, "react", "double") }
            override fun onLongPress() { PetScript.call(web, "hideFace") }
            override fun onFling() {
                PetScript.call(web, "react", "fling")
                main.postDelayed({ PetScript.call(web, "react", "crawlBack") }, 3000)
            }
            override fun onCombo(count: Int) {
                PetScript.call(web, "react", "combo${if (count >= 8) 8 else if (count >= 5) 5 else 3}")
                // 连击也是 "安抚"，重置孤独计时
                loneliness.reset()
            }
        })

        loneliness.reset()
    }

    private fun bubbleParams(): WindowManager.LayoutParams {
        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 100
            y = 200
        }
    }

    private fun startPerception() {
        // 1) App 切换 → AppReaction 反应
        try {
            AppMonitor.start(this) { pkg ->
                main.post { handleAppSwitch(pkg) }
            }
        } catch (t: Throwable) {
            android.util.Log.e("AnAnPet", "AppMonitor failed", t)
        }

        // 2) 电池事件问候
        try {
            TimeAwareness.register(this) { text ->
                bubble?.show(text)
            }
        } catch (t: Throwable) {
            android.util.Log.e("AnAnPet", "TimeAwareness failed", t)
        }

        // 3) Heat：初始化 + 启动 30 秒衰减
        try {
            val heat = HeatEngine.install(this)
            heat.startDecay()
        } catch (t: Throwable) {
            android.util.Log.e("AnAnPet", "HeatEngine failed", t)
        }

        // 4) 喝水提醒
        try {
            water.start()
        } catch (t: Throwable) {
            android.util.Log.e("AnAnPet", "WaterReminder failed", t)
        }

        // 5) 20 分钟唤醒 + 概率碎碎念
        try {
            scheduler.start()
        } catch (t: Throwable) {
            android.util.Log.e("AnAnPet", "Scheduler failed", t)
        }
    }

    /** App 切换后的反应：查 AppReaction → 气泡 + heat + 动画。 */
    private fun handleAppSwitch(pkg: String) {
        val web = petView ?: return
        val r = AppReaction.get(pkg) ?: return
        bubble?.show(r.text)
        if (r.heat > 0) {
            try { HeatEngine.get()?.add(r.heat) } catch (_: Throwable) {}
        }
        PetScript.call(web, "react", r.anim)
    }

    override fun onDestroy() {
        AppMonitor.stop()
        try { scheduler.stop() } catch (_: Throwable) {}
        petView?.let { wm.removeView(it) }
        bubble?.let { wm.removeView(it) }
        super.onDestroy()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        stopSelf()
    }
}
