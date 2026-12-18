package com.xiaoshu.guard.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xiaoshu.guard.data.AppDatabase
import com.xiaoshu.guard.data.MessageEntity
import com.xiaoshu.guard.data.TimeUtil
import kotlinx.coroutines.launch

@Composable
fun InboxScreen(db: AppDatabase, padding: PaddingValues) {
    val all by db.dao().all().collectAsState(initial = emptyList())
    var filter by remember { mutableIntStateOf(0) } // 0=全部 1=普通 2=重要
    val scope = rememberCoroutineScope()

    val shown = when (filter) {
        1 -> all.filter { it.kind == "normal" }
        2 -> all.filter { it.kind == "important" }
        else -> all
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("信箱", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text(
            "普通通知静默暂存；★重要通知也会留档。垃圾通知不保存正文。",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("全部 ${all.size}", "普通 ${all.count { it.kind == "normal" }}", "★重要 ${all.count { it.kind == "important" }}")
                .forEachIndexed { index, label ->
                    Button(
                        onClick = { filter = index },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (filter == index)
                                MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (filter == index)
                                MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) { Text(label, fontSize = 12.sp) }
                }
        }

        TextButton(onClick = { scope.launch { db.dao().clearNormal() } }) {
            Text("清空普通（保留★重要）")
        }

        if (shown.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("暂无暂存消息。开启专注模式后，通知会来到这里。", Modifier.padding(20.dp))
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(shown, key = { it.id }) { item ->
                    MessageCard(item = item, onDelete = { scope.launch { db.dao().delete(item) } })
                }
            }
        }
    }
}

@Composable
private fun MessageCard(item: MessageEntity, onDelete: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (item.kind == "important")
                MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surface
        )
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (item.kind == "important") "★ ${item.appLabel}" else item.appLabel,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    modifier = Modifier.weight(1f)
                )
                Text(TimeUtil.formatTime(item.timestamp), fontSize = 11.sp)
                TextButton(onClick = onDelete) { Text("删除", fontSize = 12.sp) }
            }
            Text(item.title, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(item.body, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("判定：${item.reason}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
