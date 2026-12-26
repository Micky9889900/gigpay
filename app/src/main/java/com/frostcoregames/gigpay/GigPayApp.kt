package com.frostcoregames.gigpay

import android.app.Application
import com.frostcoregames.gigpay.domain.GigNotificationScheduler

class GigPayApp : Application() {
    override fun onCreate() {
        super.onCreate()
        GigNotificationScheduler.ensureChannel(this)
    }
}
