package com.xiaoshu.guard.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xiaoshu.guard.data.ModeController
import com.xiaoshu.guard.data.Settings
import com.xiaoshu.guard.util.Perms

@Composable
fun SettingsScreen(padding: PaddingValues) {
    val ctx = LocalContext.current
    var focus by remember { mutableStateOf(Settings.focus) }

    val persons = remember { mutableStateListOf(*Settings.persons().toTypedArray()) }
    val groups = remember { mutableStateListOf(*Settings.groups().toTypedArray()) }
    val packages = remember { mutableStateListOf(*Settings.packages().toTypedArray()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(padding)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("设置", fontSize = 28.sp, fontWeight = FontWeight.Bold)

        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("专注模式", fontWeight = FontWeight.Bold)
                    Text("关闭后完全不监听通知", fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = focus,
                    onCheckedChange = {
                        ModeController.setFocus(it)
                        focus = it
                    }
                )
            }
        }

        TextButton(onClick = { Perms.openNotificationAccess(ctx) }) {
            Text("重新检查 / 开启通知使用权")
        }

        Text("白名单（命中即判为重要）", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        ListEditor(
            title = "重要联系人 / 人名",
            hint = "例如：张三、妈妈",
            items = persons,
            onAdd = { Settings.setPersons(persons.toSet()) },
            onRemove = { Settings.setPersons(persons.toSet()) }
        )
        ListEditor(
            title = "群名关键词",
            hint = "例如：考研群、家人群",
            items = groups,
            onAdd = { Settings.setGroups(groups.toSet()) },
            onRemove = { Settings.setGroups(groups.toSet()) }
        )
        ListEditor(
            title = "重要 App 包名",
            hint = "例如：com.tencent.mm",
            items = packages,
            onAdd = { Settings.setPackages(packages.toSet()) },
            onRemove = { Settings.setPackages(packages.toSet()) }
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("已忽略垃圾：${Settings.spamIgnored} 条", fontSize = 14.sp)
                TextButton(onClick = { Settings.spamIgnored = 0 }) { Text("清零计数") }
            }
        }
    }
}

@Composable
private fun ListEditor(
    title: String,
    hint: String,
    items: androidx.compose.runtime.snapshots.SnapshotStateList<String>,
    onAdd: () -> Unit,
    onRemove: () -> Unit
) {
    var text by remember { mutableStateOf("") }

    Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text(hint, fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val v = text.trim()
                        if (v.isNotEmpty() && v !in items) {
                            items.add(v)
                            onAdd()
                        }
                        text = ""
                    },
                    modifier = Modifier.padding(start = 8.dp)
                ) { Text("添加") }
            }
            if (items.isEmpty()) {
                Text("暂无条目", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Column {
                    items.forEach { item ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("· $item", modifier = Modifier.weight(1f), fontSize = 14.sp)
                            TextButton(onClick = {
                                items.remove(item)
                                onRemove()
                            }) { Text("删除", fontSize = 12.sp) }
                        }
                    }
                }
            }
        }
    }
}
