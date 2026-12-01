package com.ezanvakti.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ezanvakti.app.domain.repository.PrayerRepository
import com.ezanvakti.app.util.NotificationHelper
import com.ezanvakti.app.util.PreferencesManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import com.ezanvakti.app.util.AlarmScheduler
import com.ezanvakti.app.util.AppConstants
import javax.inject.Inject

@AndroidEntryPoint
class PrayerAlarmReceiver : BroadcastReceiver() {

    @Inject
    lateinit var preferencesManager: PreferencesManager

    @Inject
    lateinit var repository: PrayerRepository

    override fun onReceive(context: Context, intent: Intent?) {
        val prayerName = intent?.getStringExtra(AppConstants.Extras.PRAYER_NAME) ?: return
        val isReminder = intent.getBooleanExtra(AppConstants.Extras.IS_REMINDER, false)
        val notificationHelper = NotificationHelper(context)

        val pendingResult = goAsync()

        CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.IO).launch {
            try {
            val settings = preferencesManager.notificationSettings.first()
            val reminderMinutes = preferencesManager.reminderMinutes.first()
            val selectedSound = preferencesManager.selectedAlarmSound.first()
            val appLang = preferencesManager.appLanguage.first()
            
            // Notification & Audio Logic
            val audioIntent = Intent(context, com.ezanvakti.app.service.PrayerAudioService::class.java).apply {
                action = AppConstants.Actions.PRAYER_AUDIO_START
                putExtra(AppConstants.Extras.PRAYER_NAME, prayerName)
                putExtra(AppConstants.Extras.SOUND_TYPE, selectedSound)
                putExtra(AppConstants.Extras.IS_REMINDER, isReminder)
                putExtra("extra_app_lang", appLang)
            }

            if (isReminder) {
                if (settings["${prayerName}${AppConstants.PrayerNames.REMINDER_SUFFIX}"] == true) {
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                        context.startForegroundService(audioIntent)
                    } else {
                        context.startService(audioIntent)
                    }
                }
            } else {
                if (settings[prayerName] == true) {
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                        context.startForegroundService(audioIntent)
                    } else {
                        context.startService(audioIntent)
                    }
                }
            }
            
            // Otomatik Yenileme (Reschedule for the day after the alarm's target date)
            val alarmDateStr = intent.getStringExtra("extra_alarm_date")
            val baseDate = try {
                if (!alarmDateStr.isNullOrEmpty()) LocalDate.parse(alarmDateStr) else LocalDate.now()
            } catch (_: Exception) {
                LocalDate.now()
            }
            val nextDayStr = baseDate.plusDays(1).format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
            val allTimes = repository.getPrayerTimes().first()
            val tomorrowTimes = allTimes.find { it.date == nextDayStr }
            
            tomorrowTimes?.let { times ->
                val scheduler = AlarmScheduler(context)
                val timeStr = when(prayerName) {
                    AppConstants.PrayerNames.IMSAK -> times.imsak
                    AppConstants.PrayerNames.GUNES -> times.gunes
                    AppConstants.PrayerNames.OGLE -> times.ogle
                    AppConstants.PrayerNames.IKINDI -> times.ikindi
                    AppConstants.PrayerNames.AKSAM -> times.aksam
                    AppConstants.PrayerNames.YATSI -> times.yatsi
                    else -> null
                }
                
                timeStr?.let {
                    scheduler.schedulePrayerAlarms(
                        prayerName = prayerName,
                        timeString = it,
                        dateString = nextDayStr,
                        showOnTime = settings[prayerName] ?: false,
                        showReminder = settings["${prayerName}${AppConstants.PrayerNames.REMINDER_SUFFIX}"] ?: false,
                        reminderMinutes = reminderMinutes
                    )
                }
            }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
    }
}
