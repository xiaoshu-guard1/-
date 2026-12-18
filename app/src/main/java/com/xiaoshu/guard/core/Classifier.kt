package com.xiaoshu.guard.core

import com.xiaoshu.guard.data.Settings

enum class Level { IMPORTANT, NORMAL, SPAM }

data class Verdict(val level: Level, val reason: String)

/**
 * 纯本地规则分拣，不联网、不接第三方 AI。
 * 优先级：白名单 > 重要关键词 > 营销关键词 > 普通。
 */
object Classifier {
    private val importantWords = listOf(
        "验证码", "交表", "截止", "导员", "导师", "班级", "作业", "开会",
        "考试", "成绩", "报名", "面试", "录取", "签到", "请假", "重要通知"
    )

    private val spamWords = listOf(
        "广告", "促销", "优惠", "限时", "红包", "抽奖", "领券", "免费领",
        "点击领取", "特价", "秒杀", "抢购", "返现", "赚钱", "直播间",
        "福利活动", "满减", "包邮", "爆款", "双十一", "618"
    )

    fun classify(packageName: String, title: String, body: String): Verdict {
        val text = "$title $body"

        // 1) 白名单 App 包名（精确匹配，忽略大小写）
        if (Settings.packages().any { it.isNotBlank() && it.equals(packageName, ignoreCase = true) }) {
            return Verdict(Level.IMPORTANT, "白名单App")
        }
        // 2) 白名单人名 / 群名关键词
        Settings.persons().firstOrNull { it.isNotBlank() && text.contains(it) }
            ?.let { return Verdict(Level.IMPORTANT, "重要联系人：$it") }
        Settings.groups().firstOrNull { it.isNotBlank() && text.contains(it) }
            ?.let { return Verdict(Level.IMPORTANT, "重要群聊：$it") }

        // 3) 重要关键词
        importantWords.firstOrNull { text.contains(it) }
            ?.let { return Verdict(Level.IMPORTANT, "关键词：$it") }

        // 4) 营销 / 垃圾推送
        spamWords.firstOrNull { text.contains(it) }
            ?.let { return Verdict(Level.SPAM, "营销：$it") }

        return Verdict(Level.NORMAL, "普通")
    }

    /** 信箱里只存摘要，避免保存过长正文。 */
    fun summary(title: String, body: String, max: Int = 160): String {
        val raw = if (title.isBlank()) body else if (body.isBlank()) title else "$title：$body"
        return raw.replace(Regex("\\s+"), " ").take(max)
    }
}
