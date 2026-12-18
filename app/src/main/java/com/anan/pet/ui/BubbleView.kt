package com.anan.pet.ui

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.WindowManager
import android.widget.TextView

/**
 * 气泡：多种样式（普通/心动粉/耳语灰/吼叫红/嫉妒绿）。
 * 位置跟随安安：showAt(x, y) 把气泡放在安安正上方。
 */
class BubbleView(context: Context) : TextView(context) {
    private val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val main = android.os.Handler(android.os.Looper.getMainLooper())
    private val dismiss = Runnable { visibility = GONE }

    init {
        setPadding(28, 20, 28, 20)
        textSize = 14f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(Color.parseColor("#333333"))
        background = BubbleDrawable()
        visibility = GONE
        gravity = Gravity.CENTER
    }

    var lastX = 100
    var lastY = 200

    fun show(text: String, style: Style = Style.NORMAL) {
        main.removeCallbacks(dismiss)
        this.text = text
        setTextColor(Color.parseColor(style.color))
        visibility = VISIBLE
        post {
            val lp = layoutParams as? WindowManager.LayoutParams ?: return@post
            lp.x = (lastX - width / 2 + 60).coerceAtLeast(0)
            lp.y = (lastY - height - 10).coerceAtLeast(0)
            try { wm.updateViewLayout(this, lp) } catch (_: Throwable) {}
        }
        main.postDelayed(dismiss, 4000)
    }

    fun moveTo(petX: Int, petY: Int) {
        lastX = petX
        lastY = petY
        if (visibility != VISIBLE) return
        try {
            val lp = layoutParams as? WindowManager.LayoutParams ?: return
            lp.x = (petX - width / 2 + 60).coerceAtLeast(0)
            lp.y = (petY - height - 10).coerceAtLeast(0)
            wm.updateViewLayout(this, lp)
        } catch (_: Throwable) {}
    }

    enum class Style(val color: String) {
        NORMAL("#3a3a3a"),
        HEART("#e8607a"),
        WHISPER("#8a8a8a"),
        SHOUT("#d63031"),
        JEALOUS("#27ae60")
    }

    private class BubbleDrawable : android.graphics.drawable.GradientDrawable() {
        init {
            setColor(Color.parseColor("#FFFFFF"))
            cornerRadius = 40f
            setStroke(3, Color.parseColor("#FFD9E8"))
        }
    }
}
