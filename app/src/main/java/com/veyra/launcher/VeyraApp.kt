package com.veyra.launcher

import android.app.Application
import com.veyra.launcher.core.AppContainer

class VeyraApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}