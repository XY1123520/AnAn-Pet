package com.anan.pet.perception

import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log

/**
 * 监听所有通知的文字，把“有人在说安安/亦安”的话送出来。
 */
interface NotifyTextListener {
    fun onNotify(pkg: String, text: String)
}

class NotifyListener : NotificationListenerService() {

    companion object {
        private val seen = java.util.Collections.synchronizedSet(HashSet<String>())
        @Volatile var onText: NotifyTextListener? = null

        /** 系统设置里是否已开启。 */
        fun isEnabled(c: Context): Boolean {
            val flat = Settings.Secure.getString(
                c.contentResolver, "enabled_notification_listeners"
            ) ?: return false
            return flat.contains(c.packageName)
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        try {
            if (sbn == null) return
            val pkg = sbn.packageName ?: return
            if (pkg == "com.anan.pet") return
            val n = sbn.notification ?: return
            val extras = n.extras ?: return
            val big = extras.getCharSequence("android.bigText")?.toString() ?: ""
            val text = extras.getCharSequence("android.text")?.toString() ?: ""
            val body = if (big.isNotBlank()) big else text
            if (body.isBlank()) return
            val key = pkg + "|" + body.take(200)
            if (!seen.add(key)) return
            if (seen.size > 200) seen.clear()
            onText?.onNotify(pkg, body)
        } catch (t: Throwable) {
            Log.e("AnAnPet", "notify failed", t)
        }
    }
}
