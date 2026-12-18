package com.xiaoshu.guard.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavController
import androidx.compose.runtime.collectAsState
import com.xiaoshu.guard.data.AppDatabase
import com.xiaoshu.guard.data.ModeController
import com.xiaoshu.guard.data.Settings
import com.xiaoshu.guard.data.TimeUtil
import com.xiaoshu.guard.util.Perms

@Composable
fun HomeScreen(db: AppDatabase, nav: NavController, padding: PaddingValues) {
    val ctx = LocalContext.current
    var focus by remember { mutableStateOf(Settings.focus) }
    var listenerOk by remember { mutableStateOf(Perms.hasListener(ctx)) }
    var postOk by remember { mutableStateOf(Perms.hasPostNotifications(ctx)) }
    var batteryOk by remember { mutableStateOf(Perms.hasBatteryIgnore(ctx)) }

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            listenerOk = Perms.hasListener(ctx)
            postOk = Perms.hasPostNotifications(ctx)
            batteryOk = Perms.hasBatteryIgnore(ctx)
        }
    }

    val postLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { postOk = Perms.hasPostNotifications(ctx) }

    val importantToday by db.dao().importantCountSince(TimeUtil.startOfToday())
        .collectAsState(initial = 0)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(padding)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("小树守门", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text(
            if (focus) "当前：专注模式 · 通知正在分拣" else "当前：放松模式 · 不监听、不记录",
            color = if (focus) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium
        )

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ModeButton(
                title = "☀ 放松",
                desc = "完全不打扰",
                selected = !focus,
                selectedColor = Color(0xFFB8793C),
                modifier = Modifier.weight(1f)
            ) {
                ModeController.setFocus(false)
                focus = false
            }
            ModeButton(
                title = "⌛ 专注",
                desc = "通知本地分拣",
                selected = focus,
                selectedColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            ) {
                ModeController.setFocus(true)
                focus = true
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("今日重要", fontWeight = FontWeight.Bold)
                Text("$importantToday 条 · 点击右侧查看", fontSize = 13.sp)
                TextButton(onClick = { nav.navigate("inbox") }) { Text("打开信箱 →") }
            }
        }

        Text("必要权限", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                StatusRow(
                    title = "通知使用权（分拣的前提）",
                    ok = listenerOk,
                    action = "去开启"
                ) { Perms.openNotificationAccess(ctx) }
                HorizontalDivider()
                StatusRow(
                    title = "通知权限（发★提醒）",
                    ok = postOk,
                    action = "允许"
                ) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        postLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
                HorizontalDivider()
                StatusRow(
                    title = "忽略电池优化（ColorOS 保活）",
                    ok = batteryOk,
                    action = "设置"
                ) { Perms.requestBatteryIgnore(ctx) }
            }
        }

        Text(
            "提示：OPPO 手机还需在「设置 > 应用管理 > 小树守门 > 耗电管理」中允许自启动和后台运行。",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Start
        )
    }
}

@Composable
private fun ModeButton(
    title: String,
    desc: String,
    selected: Boolean,
    selectedColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(108.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) selectedColor else MaterialTheme.colorScheme.surfaceVariant,
            contentColor = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
        )
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(desc, fontSize = 12.sp)
            if (selected) Text("✓ 当前", fontSize = 12.sp)
        }
    }
}

@Composable
private fun StatusRow(title: String, ok: Boolean, action: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            if (ok) "● " else "○ ",
            color = if (ok) MaterialTheme.colorScheme.primary else Color(0xFFB8793C),
            fontWeight = FontWeight.Bold
        )
        Text(title, modifier = Modifier.weight(1f), fontSize = 14.sp)
        if (!ok) TextButton(onClick = onClick) { Text(action) }
        else Text("已开启", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
