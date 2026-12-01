package com.ezanvakti.app.util

import android.content.Context
import android.content.Intent
import android.os.Build
import com.ezanvakti.app.service.PrayerNotificationService
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppServiceCoordinator @Inject constructor(
    @ApplicationContext private val context: Context
) {

    fun startNotificationService() {
        val intent = Intent(context, PrayerNotificationService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent)
        } else {
            context.startService(intent)
        }
    }

    fun stopNotificationService() {
        val intent = Intent(context, PrayerNotificationService::class.java)
        context.stopService(intent)
    }
}
