package com.xiaoshu.guard.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xiaoshu.guard.data.AppDatabase
import com.xiaoshu.guard.data.ModeController
import com.xiaoshu.guard.data.Settings
import com.xiaoshu.guard.data.TimeUtil
import kotlinx.coroutines.delay

@Composable
fun LedgerScreen(db: AppDatabase, padding: PaddingValues) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            now = System.currentTimeMillis()
        }
    }

    val important by db.dao().importantCountSince(TimeUtil.startOfToday(now)).collectAsState(initial = 0)
    val inboxCount by db.dao().normalCount().collectAsState(initial = 0)
    val spam = Settings.spamIgnored
    val focusText = TimeUtil.formatDuration(ModeController.focusDurationToday(now))

    Column(
        modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("今日账本", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text(
            "统计范围：今天 00:00 起 · 数据仅保存在本机",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        StatCard("专注时长", focusText, "专注模式下持续计时，关闭时结算")
        StatCard("重要数量", "$important 条", "白名单 / 关键词命中，已发★提醒")
        StatCard("信箱暂存", "$inboxCount 条", "普通通知静默留存，可在信箱删除")
        StatCard("忽略垃圾", "$spam 条", "营销推送，不提醒、不保存正文")

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(
                "累计专注：${TimeUtil.formatDuration(ModeController.focusDurationMs(now))}",
                modifier = Modifier.padding(16.dp),
                fontSize = 14.sp
            )
        }
    }
}

@Composable
private fun StatCard(title: String, value: String, hint: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Text(hint, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
