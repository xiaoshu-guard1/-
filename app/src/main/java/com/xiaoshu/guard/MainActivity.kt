package com.xiaoshu.guard

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.xiaoshu.guard.data.AppDatabase
import com.xiaoshu.guard.data.Settings
import com.xiaoshu.guard.ui.AppNav
import com.xiaoshu.guard.ui.XiaoShuTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Settings.init(this)
        val db = AppDatabase.get(this)

        setContent {
            XiaoShuTheme {
                AppNav(db = db)
            }
        }
    }
}
