package com.anan.pet.pet

import android.webkit.WebView

/**
 * 向 WebView 里的 JS 发指令。
 */
object PetScript {
    fun call(web: WebView, fn: String, vararg args: String) {
        val argsStr = args.joinToString(",") { "'${it.replace("'", "\\'")}'"
        }
        web.post { web.evaluateJavascript("window.$fn && window.$fn($argsStr)", null) }
    }
}
