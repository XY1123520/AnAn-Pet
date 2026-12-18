package com.anan.pet.emotion

/**
 * 触发词引擎：命中一句话 → 回话、heat 变化、动画。
 * 三级响应按 Heat 当前值划分：
 *   Lv1 0-30 温和 / Lv2 30-70 加重 / Lv3 70-100 红边吼叫
 */
object TriggerWords {

    data class Hit(val text: String, val heat: Int, val anim: String, val level: Int)

    data class Rule(
        val keys: List<String>,
        val reply: String,
        val heat: Int,
        val anim: String
    )

    // 提到名字就算在叫它
    private val nameWords = listOf("安安", "亦安", "小安", "安安宝")

    private val rules = listOf(
        Rule(listOf("笨蛋", "笨", "傻", "傻瓜", "蠢"), "……你说谁笨呢。", 18, "jealous"),
        Rule(listOf("讨厌", "不喜欢", "滚", "走开", "烦"), "那我先安静一会儿。", 22, "jealous"),
        Rule(listOf("喜欢你", "爱你", "喜欢安安", "喜欢亦安"), "（耳朵红了）知道了。", -10, "cheer"),
        Rule(listOf("亲亲", "亲一个", "抱抱", "抱一下", "摸摸"), "（凑过来）嗯。", -8, "cheer"),
        Rule(listOf("你好", "早安", "早上好", "晚安", "嗨", "哈喽"), "在呢。", -5, "peek"),
        Rule(listOf("想你", "想安安", "想亦安"), "我也在。", -8, "peek"),
        Rule(listOf("打", "揍", "踢", "掐"), "别打了别打了。", 25, "shake"),
        Rule(listOf("可爱", "好棒", "厉害", "最棒"), "……别一直夸我。", -6, "cheer"),
        Rule(listOf("谢谢", "辛苦了"), "嗯。", -3, "tap")
    )

    /** 只看文本里是否含触发词，不看名字。 */
    fun match(text: String): Hit? {
        if (text.isBlank()) return null
        // 先看有没有叫名字
        val callsName = nameWords.any { text.contains(it) }
        // 命中规则
        for (r in rules) {
            if (r.keys.any { text.contains(it) }) {
                // 如果只出现“喜欢”这种词但没叫名字，也认（有人在对它说话）
                return Hit(r.reply, r.heat, r.anim, 0)
            }
        }
        if (callsName) {
            return Hit("叫我呀？我在。", -2, "peek", 0)
        }
        return null
    }

    /** 按当前 heat 决定称号（三级响应）。 */
    fun levelOf(heat: Int): Int = when {
        heat >= 70 -> 3
        heat >= 30 -> 2
        else -> 1
    }

    /** Lv2/Lv3 时给的更强回应。 */
    fun shout(level: Int, fallback: String): String = when (level) {
        3 -> fallback + "……我生气了。"
        2 -> fallback + "（有点不服气）"
        else -> fallback
    }
}
