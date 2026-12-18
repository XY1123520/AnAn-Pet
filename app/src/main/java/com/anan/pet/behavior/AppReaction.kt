package com.anan.pet.behavior

import com.anan.pet.emotion.HeatEngine

/**
 * App 包名 → 安安的反应。
 */
object AppReaction {

    private val reactions = mapOf(
        "com.ss.android.ugc.aweme" to Reaction(text = "你又在刷抖音。", heat = 10, anim = "jealous"),
        "com.taobao.taobao" to Reaction(text = "买什么呢？先让我看看。", heat = 5, anim = "approve"),
        "cn.com.langedu" to Reaction(text = "上课了，好好听。", heat = 0, anim = "cheer"),
        "com.tencent.mobileqq" to Reaction(text = "在跟谁聊？", heat = 8, anim = "peek"),
        "__juggle__" to Reaction(text = "你在干什么？60秒换了三个App。", heat = 0, anim = "confused")
    )

    data class Reaction(val text: String, val heat: Int, val anim: String)

    fun get(pkg: String): Reaction? = reactions[pkg]
}
