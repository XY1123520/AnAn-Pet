package com.anan.pet.behavior

import android.os.Handler
import android.os.Looper
import com.anan.pet.ui.BubbleView
import kotlin.random.Random

/**
 * 行为逻辑：唤醒 + 碎碎念 + 小动作。
 *
 * - 每 8 分钟唤醒一次，70% 概率说一句
 * - 每 2 分钟掷一次骰子，35% 概率自言自语一句
 * - 每次自言自语还会触发一个随机动画
 */
class BehaviorScheduler(
    private val bubble: BubbleView,
    private val onAnim: (String) -> Unit = {}
) {

    private val handler = Handler(Looper.getMainLooper())

    private val wakeLines = listOf(
        "（伸了个懒腰）你在忙什么呢……",
        "我在这儿呢。",
        "你有没有想我啊。",
        "（偷偷看了眼时钟）",
        "记得眨眨眼睛。",
        "我还趴在这儿哦。",
        "喝水了没？",
        "别一直盯着屏幕，眼睛会累。",
        "（尾巴摇了一下）",
        "安安一直都在。"
    )

    private val idleLines = listOf(
        "（打了个哈欠）",
        "……嗯？",
        "（发呆）",
        "（尾巴晃了两下）",
        "（偷偷看了一眼你的屏幕）",
        "（歪头）",
        "（爪子扒了扒屏幕）",
        "（看着你）",
        "（往你那边挪了挪）",
        "（眨巴眨巴眼睛）",
        "（蹲着）",
        "（晃了晃耳朵）"
    )

    private val anims = listOf("tap", "cheer", "peek", "jealous")

    private val wakeTick = object : Runnable {
        override fun run() {
            if (Random.nextFloat() < 0.7f) {
                bubble.show(wakeLines.random())
                onAnim(anims.random())
            }
            handler.postDelayed(this, 8 * 60_000L)
        }
    }

    private val idleTick = object : Runnable {
        override fun run() {
            if (Random.nextFloat() < 0.35f) {
                bubble.show(idleLines.random(), BubbleView.Style.WHISPER)
                if (Random.nextFloat() < 0.5f) onAnim(anims.random())
            }
            handler.postDelayed(this, 2 * 60_000L)
        }
    }

    fun start() {
        handler.postDelayed(wakeTick, 8 * 60_000L)
        handler.postDelayed(idleTick, 120_000L)
    }

    fun stop() {
        handler.removeCallbacks(wakeTick)
        handler.removeCallbacks(idleTick)
    }
}
