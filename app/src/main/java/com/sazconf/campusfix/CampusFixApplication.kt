package com.sazconf.campusfix

import android.app.Application
import com.sazconf.campusfix.core.di.AppContainer

class CampusFixApplication : Application() {
    lateinit var appContainer: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        appContainer = AppContainer(this)
    }
}
