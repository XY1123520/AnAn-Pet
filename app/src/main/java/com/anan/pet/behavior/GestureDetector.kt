package com.anan.pet.behavior

import android.view.MotionEvent
import android.view.View
import android.os.Handler
import android.os.Looper

/**
 * 手势：单击/双击/长按/Fling 甩出爬回/2秒连击计数(3/5/8)。
 */
class GestureDetector(view: View, private val cb: Callback) {

    interface Callback {
        fun onTap()
        fun onDoubleTap()
        fun onLongPress()
        fun onFling()
        fun onCombo(count: Int)
    }

    private val main = Handler(Looper.getMainLooper())
    private var downX = 0f
    private var downY = 0f
    private var downTime = 0L
    private var lastTapTime = 0L
    private var tapCount = 0
    private var moved = false
    private val comboReset = Runnable {
        if (tapCount in 3..8) cb.onCombo(tapCount)
        tapCount = 0
    }

    init {
        view.setOnTouchListener { v, ev -> handle(v, ev) }
    }

    private fun handle(v: View, ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = ev.rawX; downY = ev.rawY; downTime = System.currentTimeMillis()
                moved = false
                v.performClick()
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = ev.rawX - downX
                val dy = ev.rawY - downY
                if (dx * dx + dy * dy > 100) moved = true
                moveView(v, dx, dy)
            }
            MotionEvent.ACTION_UP -> {
                val dur = System.currentTimeMillis() - downTime
                val dx = ev.rawX - downX
                val dy = ev.rawY - downY
                if (!moved) {
                    if (dur > 500) {
                        cb.onLongPress()
                    } else {
                        registerTap()
                    }
                } else if (dx * dx + dy * dy > 250f * 250f && dur < 250) {
                    cb.onFling()
                }
            }
        }
        return true
    }

    private fun registerTap() {
        val now = System.currentTimeMillis()
        if (now - lastTapTime < 2000) tapCount++ else tapCount = 1
        lastTapTime = now
        main.removeCallbacks(comboReset)
        main.postDelayed(comboReset, 2000)
        if (tapCount == 2) cb.onDoubleTap()
        if (tapCount == 1) cb.onTap()
    }

    private fun moveView(v: View, dx: Float, dy: Float) {
        val lp = v.layoutParams as? android.view.WindowManager.LayoutParams ?: return
        lp.x = lp.x + dx.toInt()
        lp.y = lp.y + dy.toInt()
        downX += dx; downY += dy
        ;(contextHack(v)).updateViewLayout(v, lp)
    }

    private fun contextHack(v: View): WindowManager {
        val field = View::class.java.methods
        return v.context.getSystemService(Context_WINDOW) as WindowManager
    }

    companion object {
        private const val Context_WINDOW = "window"
    }
}
