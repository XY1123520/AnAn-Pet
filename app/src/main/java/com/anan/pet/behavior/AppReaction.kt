package com.anan.pet.behavior

/**
 * App 包名 → 安安的反应。
 * 每个包可以有多条文案，随机挑一句。
 */
object AppReaction {

    data class Reaction(val texts: List<String>, val heat: Int, val anim: String) {
        val text: String get() = texts.random()
    }

    private val reactions = mapOf(
        "com.ss.android.ugc.aweme" to Reaction(
            listOf(
                "你又在刷抖音。",
                "视频看够了没？",
                "一刷就停不下来了是吧。",
                "（盯着你刷抖音）"
            ), heat = 10, anim = "jealous"
        ),
        "com.tencent.mm" to Reaction(
            listOf(
                "在跟谁聊呢？",
                "微信响了……是找你的？",
                "（探头看了一下）",
                "聊得这么开心。"
            ), heat = 6, anim = "peek"
        ),
        "com.tencent.mobileqq" to Reaction(
            listOf(
                "在跟谁聊？",
                "QQ啊。",
                "（悄悄看了一下）"
            ), heat = 8, anim = "peek"
        ),
        "tv.danmaku.bili" to Reaction(
            listOf(
                "看B站啊，看什么好玩的？",
                "视频停不下来是吧。",
                "（凑过来一起看）"
            ), heat = 5, anim = "cheer"
        ),
        "com.taobao.taobao" to Reaction(
            listOf(
                "买什么呢？先让我看看。",
                "这个月还够花吗。",
                "（看了一眼购物车）"
            ), heat = 5, anim = "approve"
        ),
        "com.netease.cloudmusic" to Reaction(
            listOf(
                "在听歌啊。",
                "什么歌，放给我听听。",
                "（跟着节奏晃了晃）"
            ), heat = 2, anim = "cheer"
        ),
        "cn.com.langedu" to Reaction(
            listOf(
                "上课了，好好听。",
                "别走神哦。",
                "老师讲到哪了？"
            ), heat = 0, anim = "cheer"
        ),
        "__juggle__" to Reaction(
            listOf(
                "你在干什么？60秒换了三个App。",
                "切来切去的，在找什么？",
                "（看得眼花）"
            ), heat = 0, anim = "confused"
        )
    )

    fun get(pkg: String): Reaction? = reactions[pkg]
}
