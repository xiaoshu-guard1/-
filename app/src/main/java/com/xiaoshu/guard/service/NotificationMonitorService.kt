package com.xiaoshu.guard.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.xiaoshu.guard.R
import com.xiaoshu.guard.core.Classifier
import com.xiaoshu.guard.core.Level
import com.xiaoshu.guard.data.AppDatabase
import com.xiaoshu.guard.data.MessageEntity
import com.xiaoshu.guard.data.Settings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 通知分拣核心。用户授予“通知使用权”后系统自动绑定本服务。
 * 放松模式下直接 return：不监听、不处理、不记录。
 */
class NotificationMonitorService : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val dao by lazy { AppDatabase.get(this).dao() }

    override fun onListenerConnected() {
        super.onListenerConnected()
        ensureChannel()
        Log.i(TAG, "通知监听已连接，focus=${Settings.focus}")
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        Log.i(TAG, "通知监听已断开")
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return

        // 放松模式：完全跳过，不产生任何记录
        if (!Settings.focus) return
        // 忽略自己发出的 ★ 通知，避免自我循环
        if (sbn.packageName == packageName) return

        val extras = sbn.notification.extras ?: return
        val title = (extras.getCharSequence(Notification.EXTRA_TITLE_BIG)
            ?: extras.getCharSequence(Notification.EXTRA_TITLE)).toString().ifBlank {
            extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString().orEmpty()
        }
        val body = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_TEXT)).toString().ifBlank {
            (extras.get(Notification.EXTRA_TEXT_LINES) as? Array<*>)
                ?.joinToString(" ") { it.toString() }.orEmpty()
        }
        if (title.isBlank() && body.isBlank()) return

        val pkg = sbn.packageName
        val verdict = Classifier.classify(pkg, title, body)
        val summary = Classifier.summary(title, body)
        val appLabel = appLabelOf(pkg)
        val now = System.currentTimeMillis()

        when (verdict.level) {
            Level.IMPORTANT -> {
                // 先取原通知的点击意图；取消原通知后 PendingIntent 依然可用。
                val openIntent = originalIntentOf(sbn)
                scope.launch {
                    dao.insert(
                        MessageEntity(
                            kind = "important",
                            packageName = pkg,
                            appLabel = appLabel,
                            title = title.ifBlank { summary },
                            body = summary,
                            timestamp = now,
                            reason = verdict.reason
                        )
                    )
                    withContext(Dispatchers.Main) {
                        cancelOriginal(sbn, "important")
                        postImportantNotification(appLabel, title, summary, openIntent)
                    }
                }
            }

            Level.NORMAL -> {
                // 静默入库，不发系统通知；尽量取消原通知。
                // 注意：ColorOS 对常驻通知、系统级推送可能不允许第三方取消，
                // 取消失败不影响本地入库，属系统限制，已用日志降级处理。
                cancelOriginal(sbn, "normal")
                scope.launch {
                    dao.insert(
                        MessageEntity(
                            kind = "normal",
                            packageName = pkg,
                            appLabel = appLabel,
                            title = title.ifBlank { summary },
                            body = summary,
                            timestamp = now,
                            reason = verdict.reason
                        )
                    )
                }
            }

            Level.SPAM -> {
                // 不提醒、不保存正文，只累计忽略数量。
                // 同样尽量取消原通知；部分营销推送由系统/厂商通道发出，可能无法取消。
                cancelOriginal(sbn, "spam")
                Settings.addSpamIgnored()
                Log.d(TAG, "忽略垃圾通知：${verdict.reason}")
            }
        }
    }

    /** 优先复用原通知的 contentIntent，点击★通知即可回到原 App / 原通知目标。 */
    private fun originalIntentOf(sbn: StatusBarNotification): PendingIntent? =
        sbn.notification.contentIntent ?: packageManager.getLaunchIntentForPackage(sbn.packageName)?.let {
            PendingIntent.getActivity(
                this, 0, it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

    /**
     * 尝试取消原通知。通知使用权允许调用 cancelNotification，
     * 但 Android 10+ 对前台服务通知、系统通知厂商有额外限制，失败时仅记日志。
     */
    private fun cancelOriginal(sbn: StatusBarNotification, level: String) {
        runCatching { cancelNotification(sbn.key) }
            .onFailure { Log.d(TAG, "取消原通知失败($level)：${it.message}；ColorOS 可能限制，属正常现象") }
    }

    private fun postImportantNotification(
        appLabel: String,
        title: String,
        summary: String,
        originalIntent: PendingIntent?
    ) {
        ensureChannel()
        val openIntent = originalIntent ?: packageManager.getLaunchIntentForPackage(packageName)?.let {
            PendingIntent.getActivity(
                this, 0, it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat)
            .setContentTitle("★ $appLabel · ${title.take(18)}")
            .setContentText(summary)
            .setStyle(NotificationCompat.BigTextStyle().bigText(summary))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)

        if (openIntent != null) builder.setContentIntent(openIntent)

        runCatching {
            NotificationManagerCompat.from(this).notify(notifyId++, builder.build())
        }.onFailure { Log.w(TAG, "发送★通知失败：${it.message}") }
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            "重要通知（★）",
            NotificationManager.IMPORTANCE_HIGH
        ).apply { description = "专注模式下被判为重要的通知" }
        nm.createNotificationChannel(channel)
    }

    private fun appLabelOf(pkg: String): String = runCatching {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
    }.getOrDefault(pkg)

    companion object {
        private const val TAG = "XiaoShuListener"
        private const val CHANNEL_ID = "xiaoshu_important"
        private var notifyId = 20000
    }
}
