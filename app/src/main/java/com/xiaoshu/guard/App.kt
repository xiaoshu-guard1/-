package com.xiaoshu.guard

import android.app.Application
import com.xiaoshu.guard.data.Settings

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Settings.init(this)
    }
}
