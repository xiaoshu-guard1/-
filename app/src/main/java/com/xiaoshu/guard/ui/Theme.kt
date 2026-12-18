package com.xiaoshu.guard.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Green = Color(0xFF2E7D52)
private val Mint = Color(0xFFE8F3EB)
private val Sand = Color(0xFFB8793C)
private val Page = Color(0xFFF7F8F5)

@Composable
fun XiaoShuTheme(content: @Composable () -> Unit) {
    // v0.1 固定浅色，符合当前使用场景；不跟随系统深色
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Green,
            onPrimary = Color.White,
            primaryContainer = Mint,
            onPrimaryContainer = Green,
            secondary = Sand,
            onSecondary = Color.White,
            background = Page,
            onBackground = Color(0xFF1B2620),
            surface = Color.White,
            onSurface = Color(0xFF1B2620),
            surfaceVariant = Color(0xFFEEF1EC),
            onSurfaceVariant = Color(0xFF56645B)
        ),
        content = content
    )
}
