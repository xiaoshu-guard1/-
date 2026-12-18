package com.xiaoshu.guard.data

import android.content.Context
import android.content.SharedPreferences

/**
 * 全部配置本地存储。Service 与 UI 同进程，直接读写 SharedPreferences 即可，
 * v0.1 不引入 DataStore / DI，保持简单。
 */
object Settings {
    private lateinit var sp: SharedPreferences

    fun init(context: Context) {
        if (!::sp.isInitialized) {
            sp = context.applicationContext.getSharedPreferences("xiaoshu_guard", Context.MODE_PRIVATE)
        }
    }

    private val prefs: SharedPreferences
        get() {
            if (!::sp.isInitialized) throw IllegalStateException("请先调用 Settings.init(context)")
            return sp
        }

    // ---------- 模式 ----------
    var focus: Boolean
        get() = prefs.getBoolean("focus", false)
        set(value) = prefs.edit().putBoolean("focus", value).apply()

    // 本次专注开始时间；关闭专注时把时长累加进 focusTotal
    var focusStart: Long
        get() = prefs.getLong("focus_start", 0L)
        set(value) = prefs.edit().putLong("focus_start", value).apply()

    var focusTotal: Long
        get() = prefs.getLong("focus_total", 0L)
        set(value) = prefs.edit().putLong("focus_total", value).apply()

    var focusDay: String
        get() = prefs.getString("focus_day", "") ?: ""
        set(value) = prefs.edit().putString("focus_day", value).apply()

    var focusTodayMs: Long
        get() = prefs.getLong("focus_today_ms", 0L)
        set(value) = prefs.edit().putLong("focus_today_ms", value).apply()

    // ---------- 白名单 ----------
    fun persons(): Set<String> = prefs.getStringSet("persons", emptySet())?.toSet() ?: emptySet()

    fun setPersons(value: Set<String>) =
        prefs.edit().putStringSet("persons", value.toSet()).apply()

    fun groups(): Set<String> = prefs.getStringSet("groups", emptySet())?.toSet() ?: emptySet()

    fun setGroups(value: Set<String>) =
        prefs.edit().putStringSet("groups", value.toSet()).apply()

    fun packages(): Set<String> = prefs.getStringSet("packages", emptySet())?.toSet() ?: emptySet()

    fun setPackages(value: Set<String>) =
        prefs.edit().putStringSet("packages", value.toSet()).apply()

    // ---------- 统计 ----------
    var spamIgnored: Int
        get() = prefs.getInt("spam_ignored", 0)
        set(value) = prefs.edit().putInt("spam_ignored", value).apply()

    fun addSpamIgnored() {
        spamIgnored = spamIgnored + 1
    }
}

/** 模式切换 + 专注时长记账，UI 和 Service 共用同一份状态。 */
object ModeController {
    fun setFocus(on: Boolean) {
        val now = System.currentTimeMillis()
        val today = TimeUtil.todayKey(now)

        // 跨天自动把“今日专注”归零，累计总时长不清零
        if (Settings.focusDay != today) {
            Settings.focusDay = today
            Settings.focusTodayMs = 0L
        }

        if (on && !Settings.focus) {
            Settings.focusStart = now
        } else if (!on && Settings.focus) {
            val start = Settings.focusStart
            if (start > 0L) {
                val elapsed = (now - start).coerceAtLeast(0L)
                Settings.focusTotal += elapsed
                Settings.focusTodayMs += elapsed
            }
            Settings.focusStart = 0L
        }
        Settings.focus = on
    }

    fun focusDurationMs(now: Long = System.currentTimeMillis()): Long {
        val current = if (Settings.focus) now - Settings.focusStart else 0L
        return Settings.focusTotal + current.coerceAtLeast(0L)
    }

    fun focusDurationToday(now: Long = System.currentTimeMillis()): Long {
        val current = if (Settings.focus && Settings.focusStart > 0L) now - Settings.focusStart else 0L
        return Settings.focusTodayMs + current.coerceAtLeast(0L)
    }
}

object TimeUtil {
    private val dayFormat = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.getDefault())

    @Synchronized
    fun todayKey(now: Long = System.currentTimeMillis()): String = dayFormat.format(java.util.Date(now))

    fun startOfToday(now: Long = System.currentTimeMillis()): Long {
        val c = java.util.Calendar.getInstance()
        c.timeInMillis = now
        c.set(java.util.Calendar.HOUR_OF_DAY, 0)
        c.set(java.util.Calendar.MINUTE, 0)
        c.set(java.util.Calendar.SECOND, 0)
        c.set(java.util.Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    fun formatDuration(ms: Long): String {
        val totalMin = ms / 60_000
        val h = totalMin / 60
        val m = totalMin % 60
        return if (h > 0) "${h}小时${m}分" else "${m}分钟"
    }

    fun formatTime(ms: Long): String {
        val c = java.util.Calendar.getInstance()
        c.timeInMillis = ms
        return String.format(
            "%02d/%02d %02d:%02d",
            c.get(java.util.Calendar.MONTH) + 1,
            c.get(java.util.Calendar.DAY_OF_MONTH),
            c.get(java.util.Calendar.HOUR_OF_DAY),
            c.get(java.util.Calendar.MINUTE)
        )
    }
}
