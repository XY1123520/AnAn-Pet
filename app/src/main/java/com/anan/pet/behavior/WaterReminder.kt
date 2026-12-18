package com.anan.pet.behavior

import android.os.Handler
import android.os.Looper
import com.anan.pet.ui.BubbleView

/**
 * 喝水提醒：每 2 小时一次，不确认越来越凶。
 */
class WaterReminder(private val bubble: BubbleView) {

    private val handler = Handler(Looper.getMainLooper())
    private var urgency = 0
    private val messages = listOf(
        "记得喝水。",
        "喝水。",
        "……你到底喝了没有。",
        "我说喝水！"
    )

    fun start() {
        handler.postDelayed(::remind, 2 * 60 * 60_000L)
    }

    fun ack() {
        urgency = 0
        handler.removeCallbacksAndMessages(null)
        bubble.show("好孩子。")
        handler.postDelayed(::remind, 2 * 60 * 60_000L)
    }

    private fun remind() {
        bubble.show(messages.getOrElse(urgency) { messages.last() })
        urgency = (urgency + 1).coerceAtMost(messages.lastIndex)
        handler.postDelayed(::remind, 30 * 60_000L)
    }
}
