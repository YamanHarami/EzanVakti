package com.ezanvakti.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ezanvakti.app.domain.repository.PrayerRepository
import com.ezanvakti.app.util.AlarmScheduler
import com.ezanvakti.app.util.PreferencesManager
import com.ezanvakti.app.util.AppConstants
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject

@AndroidEntryPoint
class BootAlarmReceiver : BroadcastReceiver() {

    @Inject
    lateinit var preferencesManager: PreferencesManager

    @Inject
    lateinit var repository: PrayerRepository

    @Inject
    lateinit var serviceCoordinator: com.ezanvakti.app.util.AppServiceCoordinator

    override fun onReceive(context: Context, intent: Intent?) {
        val validActions = listOf(
            Intent.ACTION_BOOT_COMPLETED,
            "android.intent.action.LOCKED_BOOT_COMPLETED",
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED
        )
        
        if (intent?.action !in validActions) return

        // Avoid accessing Credential Encrypted DataStore before user unlocks device on Direct Boot
        val userManager = context.getSystemService(Context.USER_SERVICE) as? android.os.UserManager
        if (userManager != null && !userManager.isUserUnlocked) return

        val pendingResult = goAsync()

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                rescheduleAllAlarms(context)
                val settings = preferencesManager.notificationSettings.first()
                if (settings[AppConstants.PrefKeys.STICKY_NOTIFICATION] == true ||
                    settings[AppConstants.PrefKeys.AUTO_LOCATION] == true
                ) {
                    try {
                        serviceCoordinator.startNotificationService()
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun rescheduleAllAlarms(context: Context) {
        val settings = preferencesManager.notificationSettings.first()
        val reminderMinutes = preferencesManager.reminderMinutes.first()
        val allTimes = repository.getPrayerTimes().first()
        val scheduler = AlarmScheduler(context)

        val todayStr = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
        val tomorrowStr = LocalDate.now().plusDays(1).format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))

        val targetDays = listOfNotNull(
            allTimes.find { it.date == todayStr },
            allTimes.find { it.date == tomorrowStr }
        )

        targetDays.forEach { times ->
            val prayerList = listOf(
                AppConstants.PrayerNames.IMSAK to times.imsak,
                AppConstants.PrayerNames.GUNES to times.gunes,
                AppConstants.PrayerNames.OGLE to times.ogle,
                AppConstants.PrayerNames.IKINDI to times.ikindi,
                AppConstants.PrayerNames.AKSAM to times.aksam,
                AppConstants.PrayerNames.YATSI to times.yatsi
            )

            prayerList.forEach { (name, time) ->
                val showOnTime = settings[name] ?: false
                val showReminder = settings["${name}${AppConstants.PrayerNames.REMINDER_SUFFIX}"] ?: false
                
                scheduler.schedulePrayerAlarms(
                    prayerName = name,
                    timeString = time,
                    dateString = times.date,
                    showOnTime = showOnTime,
                    showReminder = showReminder,
                    reminderMinutes = reminderMinutes
                )
            }
        }
    }
}
