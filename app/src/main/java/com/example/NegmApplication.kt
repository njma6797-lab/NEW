package com.example

import android.app.Application
import com.example.worker.NewsSyncScheduler

class NegmApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        NewsSyncScheduler.schedulePeriodicSync(this)
    }
}
