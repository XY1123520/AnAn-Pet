package com.anan.pet.perception

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log

/**
 * 监听所有通知的文字，把“有人在说安安/亦安”的话送出来。
 * 需要在系统设置里允许“通知使用权”。
 */
class NotifyListener : NotificationListenerService() {

    companion object {
        interface OnText { fun onNotify(pkg: String, text: String) }
        // 只记最近处理过的（去重用）
        private val seen = java.util.Collections.synchronizedSet(HashSet<String>())
        @Volatile var onText: OnText? = null

        /** 系统设置里是否已开启。 */
        fun isEnabled(c: android.content.Context): Boolean {
            val flat = android.provider.Settings.Secure.getString(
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
            val title = extras.getCharSequence("android.title")?.toString() ?: ""
            val text = extras.getCharSequence("android.text")?.toString() ?: ""
            val big = extras.getCharSequence("android.bigText")?.toString() ?: ""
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
