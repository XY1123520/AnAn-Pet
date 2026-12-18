package com.anan.pet.perception

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager

/**
 * 时段感知 + 电池事件。
 */
object TimeAwareness {

    fun register(context: Context, onSay: (String) -> Unit) {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, i: Intent?) {
                when (i?.action) {
                    Intent.ACTION_POWER_CONNECTED -> onSay("充电了。安安看着你插电，心里很安稳。")
                    Intent.ACTION_POWER_DISCONNECTED -> onSay("又拔电了？")
                }
            }
        }
        try {
            context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        } catch (t: Throwable) {
            context.registerReceiver(receiver, filter)
        }
    }

    fun greeting(context: Context): String {
        val h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        return when {
            h < 6 -> "都几点了，快去睡觉。安安不陪你了……才怪。"
            h < 11 -> "早。今天也要好好吃饭。"
            h < 14 -> "午安。记得垫点东西，别空着肚子上学。"
            h < 19 -> "下午好。做题累了就摸摸我。"
            else -> "晚上好。早点回宿舍，安安等你。"
        }
    }

    fun batteryLevel(context: Context): Int {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        return bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    }
}
