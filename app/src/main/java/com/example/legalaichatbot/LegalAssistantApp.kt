package com.legal.aichatbot

import android.app.Application
import com.legal.aichatbot.di.AppContainer

class LegalAssistantApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
