package com.anan.pet

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import com.anan.pet.emotion.HeatEngine
import com.anan.pet.emotion.TriggerWords
import com.anan.pet.perception.NotifyListener

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = (16 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }
        root.addView(TextView(this).apply {
            text = "安安桌宠 AnAn-Pet"
        })
        val btn = Button(this).apply { text = "让安安出现" }
        btn.setOnClickListener {
            try {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                } else {
                    startForegroundService(Intent(this@MainActivity, com.anan.pet.pet.OverlayService::class.java))
                    Toast.makeText(this@MainActivity, "安安来了", Toast.LENGTH_SHORT).show()
                }
            } catch (t: Throwable) {
                Toast.makeText(this@MainActivity, "出错了: " + t.message, Toast.LENGTH_LONG).show()
            }
        }
        root.addView(btn)

        // 通知使用权
        val notifyBtn = Button(this).apply {
            text = if (NotifyListener.isEnabled(this@MainActivity)) "安安在听（已开启）" else "让安安听见（开启通知使用权）"
        }
        notifyBtn.setOnClickListener {
            try {
                startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))
            } catch (t: Throwable) {
                startActivity(Intent(Settings.ACTION_SETTINGS))
            }
        }
        root.addView(notifyBtn)

        // 打字区和安安说话
        val input = EditText(this).apply { hint = "说点什么给安安听，比如“笨蛋”" }
        root.addView(input)
        val send = Button(this).apply { text = "说给安安听" }
        send.setOnClickListener {
            val txt = input.text?.toString()?.trim() ?: ""
            if (txt.isEmpty()) return@setOnClickListener
            val hit = TriggerWords.match(txt)
            if (hit == null) {
                Toast.makeText(this@MainActivity, "它没听懂这句……", Toast.LENGTH_SHORT).show()
            } else {
                val heat = HeatEngine.get()
                if (heat != null) { try { heat.add(hit.heat) } catch (_: Throwable) {} }
                val level = if (heat != null) TriggerWords.levelOf(heat.current()) else 1
                val reply = TriggerWords.shout(level, hit.text)
                Toast.makeText(this@MainActivity, reply, Toast.LENGTH_LONG).show()
            }
            input.setText("")
        }
        root.addView(send)
        setContentView(root)
    }
}
