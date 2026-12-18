package com.anan.pet.behavior

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.anan.pet.ui.BubbleView

/**
 * 孤独递进：5→10→15→20→30 分钟依次偷看→吹泡泡→搬东西→打瞌睡→睡着。
 * 每次桌宠被触摸就重置计时。
 */
class LonelinessSystem(private val bubble: BubbleView) {

    private val handler = Handler(Looper.getMainLooper())
    private var level = 0
    private val stages = listOf(
        5L * 60_000 to "（偷偷看了你一眼）",
        10L * 60_000 to "（吹了个泡泡）",
        15L * 60_000 to "（把东西搬来搬去）",
        20L * 60_000 to "（开始打瞌睡）",
        30L * 60_000 to "……Zzz"
    )

    fun reset() {
        handler.removeCallbacksAndMessages(null)
        level = 0
        schedule()
    }

    private fun schedule() {
        if (level >= stages.size) return
        val (delay, text) = stages[level]
        handler.postDelayed({
            bubble.show(text)
            level++
            schedule()
        }, delay)
    }
}
