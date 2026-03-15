package com.wander.returnapp

import android.app.Application
import com.wander.returnapp.core.AppContainer

class ReturnApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
