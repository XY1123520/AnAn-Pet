package com.anan.pet.behavior

import android.os.Handler
import android.os.Looper
import com.anan.pet.ui.BubbleView
import kotlin.random.Random

/**
 * 行为逻辑：20 分钟唤醒 + 概率碎碎念。
 *
 * - 每 20 分钟唤醒一次，按 60% 概率说一句
 * - 每 7 分钟掷一次骰子，按 25% 概率自言自语一句
 */
class BehaviorScheduler(private val bubble: BubbleView) {

    private val handler = Handler(Looper.getMainLooper())
    private val wakeLines = listOf(
        "（伸了个懒腰）你在忙什么呢……",
        "我在这儿呢。",
        "你有没有想我啊。",
        "（偷偷看了眼时钟）",
        "记得眨眨眼睛。"
    )
    private val idleLines = listOf(
        "（打了个哈欠）",
        "……嗯？",
        "（发呆）",
        "（尾巴晃了两下）",
        "（偷偷看了一眼你的屏幕）"
    )

    private val wakeTick = object : Runnable {
        override fun run() {
            if (Random.nextFloat() < 0.6f) {
                bubble.show(wakeLines.random())
            }
            handler.postDelayed(this, 20 * 60_000L)
        }
    }

    private val idleTick = object : Runnable {
        override fun run() {
            if (Random.nextFloat() < 0.25f) {
                bubble.show(idleLines.random(), BubbleView.Style.WHISPER)
            }
            handler.postDelayed(this, 7 * 60_000L)
        }
    }

    fun start() {
        handler.postDelayed(wakeTick, 20 * 60_000L)
        handler.postDelayed(idleTick, 7 * 60_000L)
    }

    fun stop() {
        handler.removeCallbacks(wakeTick)
        handler.removeCallbacks(idleTick)
    }
}
