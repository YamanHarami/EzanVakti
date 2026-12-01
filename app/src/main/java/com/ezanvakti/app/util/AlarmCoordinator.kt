package com.ezanvakti.app.util

import android.content.Context
import com.ezanvakti.app.data.local.entity.PrayerTimeEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlarmCoordinator @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesManager: PreferencesManager
) {
    private val scheduler = AlarmScheduler(context)

    fun scheduleAlarms(
        allTimes: List<PrayerTimeEntity>,
        notificationSettings: Map<String, Boolean>,
        reminderMinutes: Int
    ) {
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
                val showOnTime = notificationSettings[name] ?: false
                val showReminder = notificationSettings["${name}${AppConstants.PrayerNames.REMINDER_SUFFIX}"] ?: false
                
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
