package com.viluong.trolyai

import android.app.Application
import com.viluong.trolyai.data.AssistantPreferences

class AssistantApplication : Application() {
    lateinit var preferences: AssistantPreferences
        private set

    override fun onCreate() {
        super.onCreate()
        preferences = AssistantPreferences(applicationContext)
    }
}
