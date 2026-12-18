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
import com.anan.pet.emotion.TriggerWords
import com.anan.pet.perception.AppMonitor
import com.anan.pet.perception.NotifyListener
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
        scheduler = BehaviorScheduler(bubble!!) { anim ->
            PetScript.call(web, "react", anim)
        }

        gestures = GestureDetector(web, object : GestureDetector.Callback {
            override fun onTap() {
                // 碰一下 = 害羞 + 冒爱心 + 说话
                PetScript.call(web, "react", "shy")
                bubble?.show("别、别碰我……", BubbleView.Style.HEART)
                loneliness.reset()
            }
            override fun onDoubleTap() {
                // 连点两下 = 打它 → 生气
                PetScript.call(web, "react", "jealous")
                bubble?.show("你还打上了。", BubbleView.Style.SHOUT)
                try { HeatEngine.get()?.add(15) } catch (_: Throwable) {}
                loneliness.reset()
            }
            override fun onLongPress() { PetScript.call(web, "hideFace") }
            override fun onFling() {
                PetScript.call(web, "react", "fling")
                main.postDelayed({ PetScript.call(web, "react", "crawlBack") }, 3000)
            }
            override fun onCombo(count: Int) {
                PetScript.call(web, "react", "combo${if (count >= 8) 8 else if (count >= 5) 5 else 3}")
                bubble?.show("够了够了。", BubbleView.Style.WHISPER)
                loneliness.reset()
            }
        })

        loneliness.reset()

        // 通知监听接到这里（如果已授权）
        NotifyListener.onText = object : NotifyListener.OnText {
            override fun onNotify(pkg: String, text: String) {
                main.post { handleHeard(text) }
            }
        }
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
        try {
            AppMonitor.start(this) { pkg ->
                main.post { handleAppSwitch(pkg) }
            }
        } catch (t: Throwable) {
            android.util.Log.e("AnAnPet", "AppMonitor failed", t)
        }

        try {
            TimeAwareness.register(this) { text ->
                bubble?.show(text)
            }
        } catch (t: Throwable) {
            android.util.Log.e("AnAnPet", "TimeAwareness failed", t)
        }

        try {
            val heat = HeatEngine.install(this)
            heat.startDecay()
        } catch (t: Throwable) {
            android.util.Log.e("AnAnPet", "HeatEngine failed", t)
        }

        try {
            water.start()
        } catch (t: Throwable) {
            android.util.Log.e("AnAnPet", "WaterReminder failed", t)
        }

        try {
            scheduler.start()
        } catch (t: Throwable) {
            android.util.Log.e("AnAnPet", "Scheduler failed", t)
        }

        // 启动问候（按当前时段）
        try {
            val g = TimeAwareness.greeting(this)
            main.postDelayed({ bubble?.show(g) }, 1500L)
        } catch (t: Throwable) {
            android.util.Log.e("AnAnPet", "greeting failed", t)
        }
    }

    private fun handleAppSwitch(pkg: String) {
        val web = petView ?: return
        val r = AppReaction.get(pkg) ?: return
        bubble?.show(r.text)
        if (r.heat > 0) {
            try { HeatEngine.get()?.add(r.heat) } catch (_: Throwable) {}
        }
        PetScript.call(web, "react", r.anim)
    }

    /** 听到一句话（来自通知监听），命中触发词就回应。 */
    private fun handleHeard(text: String) {
        val web = petView ?: return
        val hit = TriggerWords.match(text) ?: return
        val heat = HeatEngine.get()
        var level = 1
        if (heat != null) {
            try { heat.add(hit.heat) } catch (_: Throwable) {}
            level = TriggerWords.levelOf(heat.current())
        }
        val reply = TriggerWords.shout(level, hit.text)
        val style = when (level) {
            3 -> BubbleView.Style.SHOUT
            2 -> BubbleView.Style.HEART
            else -> BubbleView.Style.NORMAL
        }
        bubble?.show(reply, style)
        PetScript.call(web, "react", hit.anim)
        if (level >= 2) {
            try { HeatOverlay.render(this, heat?.current() ?: 0) } catch (_: Throwable) {}
        }
    }

    override fun onDestroy() {
        AppMonitor.stop()
        try { scheduler.stop() } catch (_: Throwable) {}
        try { NotifyListener.onText = null } catch (_: Throwable) {}
        petView?.let { wm.removeView(it) }
        bubble?.let { wm.removeView(it) }
        super.onDestroy()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        stopSelf()
    }
}
