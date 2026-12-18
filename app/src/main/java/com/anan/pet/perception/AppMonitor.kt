package com.anan.pet.perception

import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Handler
import android.os.Looper

/**
 * 每 3 秒轮询前台 App（UsageStatsManager，需要 PACKAGE_USAGE_STATS 特殊权限）。
 */
object AppMonitor {
    private var usm: UsageStatsManager? = null
    private var handler = Handler(Looper.getMainLooper())
    private var lastPkg = ""
    private var switchTimes = mutableListOf<Long>()
    private var cb: ((String) -> Unit)? = null
    private var running = false

    private val poll = object : Runnable {
        override fun run() {
            val pkg = currentApp()
            if (pkg != lastPkg) {
                onSwitch(pkg)
                lastPkg = pkg
            }
            if (running) handler.postDelayed(this, 3000)
        }
    }

    fun start(context: Context, callback: (String) -> Unit) {
        cb = callback
        usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        running = true
        handler.post(poll)
    }

    fun stop() {
        running = false
        handler.removeCallbacks(poll)
    }

    private fun currentApp(): String {
        val now = System.currentTimeMillis()
        val stats = usm?.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - 10000, now)
            ?: return lastPkg
        return stats.maxByOrNull { it.lastTimeUsed }?.packageName ?: lastPkg
    }

    private fun onSwitch(pkg: String) {
        val now = System.currentTimeMillis()
        switchTimes.add(now)
        switchTimes.removeAll { now - it > 60000 }
        if (switchTimes.size >= 3) {
            switchTimes.clear()
            cb?.invoke("__juggle__")
        }
        if (pkg != "__juggle__") cb?.invoke(pkg)
    }
}
