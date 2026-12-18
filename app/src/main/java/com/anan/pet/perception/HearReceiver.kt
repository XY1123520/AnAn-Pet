package com.anan.pet.perception

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * 外部文字入口：
 *   am broadcast -a com.anan.pet.HEARD --es text "安安，你很笨很傻"
 * 收到后转发给 OverlayService 处理触发词。
 */
class HearReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        try {
            if (intent?.action != ACTION) return
            val text = intent.getStringExtra("text") ?: return
            if (text.isBlank()) return
            OverlayBridge.onHeard?.invoke(text)
        } catch (t: Throwable) {
            android.util.Log.e("AnAnPet", "hear failed", t)
        }
    }

    companion object {
        const val ACTION = "com.anan.pet.HEARD"
    }
}

/** OverlayService 注册进来的回调，方便广播把话送进去。 */
object OverlayBridge {
    @Volatile var onHeard: ((String) -> Unit)? = null
}
