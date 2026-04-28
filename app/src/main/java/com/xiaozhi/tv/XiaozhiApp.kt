package com.xiaozhi.tv

import android.app.Application

class XiaozhiApp : Application() {

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    companion object {
        lateinit var instance: XiaozhiApp
            private set
    }
}
